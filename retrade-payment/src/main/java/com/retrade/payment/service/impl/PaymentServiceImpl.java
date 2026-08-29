package com.retrade.payment.service.impl;

import com.retrade.common.api.OrderApi;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.payment.domain.Payment;
import com.retrade.payment.domain.WalletTransactions;
import com.retrade.payment.gateway.PaymentGateway;
import com.retrade.payment.domain.AfterSale;
import com.retrade.payment.mapper.AfterSaleMapper;
import com.retrade.payment.mapper.PaymentMapper;
import com.retrade.payment.mapper.WalletTransactionsMapper;
import com.retrade.payment.service.PaymentService;
import com.retrade.payment.util.AfterSaleNoGenerator;
import com.retrade.payment.util.PaymentNoGenerator;
import com.retrade.payment.util.SettleNoGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 支付业务实现（步骤 3/4）。
 *
 * <p>步骤 3：被交易域下单时调用 {@link #createPayment} 创建支付单（channel=sandbox）。</p>
 * <p>步骤 4：支付沙箱 + 担保托管。{@link #pay(Long, String)} 由 C 端「去支付」触发，
 * 调 {@link PaymentGateway} 发起支付，成功后把支付单推进到「已支付(2)」并
 * {@link #onPaid(Payment)} 经 {@link OrderApi#confirmPaid} 把订单 0→1（担保托管）。
 * {@link #handleCallback(String, String)} 为渠道异步回调入口，用 payment_no 幂等去重（BR7）。</p>
 *
 * <p>幂等：支付单已是「已支付」态时，pay / handleCallback 均直接返回，不重复处理。</p>
 *
 * <p>步骤 5：确认收货后担保打款（BR1）。{@link #settle(Long, Long, BigDecimal)} 由交易域
 * 在买家确认收货（订单进入 COMPLETED）后调用，把托管资金结算给卖家：支付单推进到
 * 「已结算(5)」，并写 {@code wallet_transactions} 账本（direction=收入, refType=SETTLE）留痕。
 * 幂等：已是「已结算」态直接返回。</p>
 */
@Service
public class PaymentServiceImpl implements PaymentService {

    /** 支付单状态：0 待支付 / 2 已支付 / 5 已结算（1 支付中、3 失败、4 已退款） */
    private static final int STATUS_PENDING = 0;
    private static final int STATUS_PAID = 2;
    private static final int STATUS_SETTLED = 5;

    private final PaymentMapper paymentMapper;
    private final PaymentGateway paymentGateway;
    private final OrderApi orderApi;
    private final WalletTransactionsMapper walletTransactionsMapper;
    private final AfterSaleMapper afterSaleMapper;

    public PaymentServiceImpl(PaymentMapper paymentMapper, PaymentGateway paymentGateway,
                              OrderApi orderApi, WalletTransactionsMapper walletTransactionsMapper,
                              AfterSaleMapper afterSaleMapper) {
        this.paymentMapper = paymentMapper;
        this.paymentGateway = paymentGateway;
        this.orderApi = orderApi;
        this.walletTransactionsMapper = walletTransactionsMapper;
        this.afterSaleMapper = afterSaleMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String createPayment(Long orderId, String orderNo, Long buyerId, BigDecimal amount) {
        if (orderId == null || orderNo == null || buyerId == null || amount == null
                || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "支付单参数非法");
        }
        Payment payment = new Payment();
        payment.setPaymentNo(PaymentNoGenerator.next());
        payment.setOrderId(orderId);
        payment.setOrderNo(orderNo);
        payment.setUserId(buyerId);
        payment.setChannel("sandbox");
        payment.setAmount(amount);
        payment.setStatus(STATUS_PENDING);
        payment.setPaidAt(null);
        payment.setCallbackBody(null);
        payment.setDeleted(0);
        payment.setCreatedAt(LocalDateTime.now());
        payment.setUpdatedAt(LocalDateTime.now());

        int rows = paymentMapper.insert(payment);
        if (rows <= 0) {
            throw new BizException(ErrorCode.PAY_CREATE_FAIL);
        }
        return payment.getPaymentNo();
    }

    @Override
    public String getPaymentNo(Long orderId) {
        if (orderId == null) {
            return null;
        }
        return paymentMapper.selectPaymentNoByOrderId(orderId);
    }

    @Override
    public String pay(Long memberId, String paymentNo) {
        if (paymentNo == null || paymentNo.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "paymentNo 必填");
        }
        Payment payment = paymentMapper.selectByPaymentNo(paymentNo);
        if (payment == null) {
            throw new BizException(ErrorCode.PAY_CREATE_FAIL, "支付单不存在");
        }
        if (!Objects.equals(payment.getUserId(), memberId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "非本人支付单");
        }
        // 幂等：已是已支付态直接返回，不重复处理
        if (Objects.equals(payment.getStatus(), STATUS_PAID)) {
            return paymentNo;
        }
        if (!paymentGateway.pay(payment)) {
            throw new BizException(ErrorCode.PAY_FAILED);
        }
        int rows = paymentMapper.updatePaid(payment.getId(), STATUS_PAID, LocalDateTime.now());
        if (rows <= 0) {
            throw new BizException(ErrorCode.PAY_FAILED);
        }
        onPaid(payment);
        return paymentNo;
    }

    @Override
    public void handleCallback(String paymentNo, String callbackBody) {
        if (paymentNo == null || paymentNo.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "paymentNo 必填");
        }
        Payment payment = paymentMapper.selectByPaymentNo(paymentNo);
        if (payment == null) {
            throw new BizException(ErrorCode.PAY_CREATE_FAIL, "支付单不存在");
        }
        // BR7 幂等去重：已处理（已支付）直接返回
        if (Objects.equals(payment.getStatus(), STATUS_PAID)) {
            return;
        }
        paymentMapper.updateCallbackBody(payment.getId(), callbackBody);
        if (!paymentGateway.handleCallback(paymentNo, callbackBody)) {
            throw new BizException(ErrorCode.PAY_FAILED);
        }
        int rows = paymentMapper.updatePaid(payment.getId(), STATUS_PAID, LocalDateTime.now());
        if (rows <= 0) {
            throw new BizException(ErrorCode.PAY_FAILED);
        }
        onPaid(payment);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void settle(Long orderId, Long sellerId, BigDecimal amount) {
        if (orderId == null || sellerId == null || amount == null
                || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "结算参数非法");
        }
        Payment payment = paymentMapper.selectByOrderId(orderId);
        if (payment == null) {
            throw new BizException(ErrorCode.PAY_CREATE_FAIL, "支付单不存在");
        }
        // BR7 幂等：已结算直接返回，不重复打款
        if (Objects.equals(payment.getStatus(), STATUS_SETTLED)) {
            return;
        }
        int rows = paymentMapper.updateStatus(payment.getId(), STATUS_SETTLED);
        if (rows <= 0) {
            throw new BizException(ErrorCode.PAY_FAILED, "支付单结算失败");
        }
        // BR1 打款留痕：写虚拟账户流水账本（贷记卖家）
        WalletTransactions tx = new WalletTransactions();
        tx.setUserId(sellerId);
        tx.setOrderId(orderId);
        tx.setDirection(1); // 1 收入
        tx.setAmount(amount);
        tx.setBalanceAfter(null);
        tx.setRefNo(SettleNoGenerator.next());
        tx.setRefType("SETTLE");
        tx.setRemark("担保交易完成，打款给卖家");
        tx.setDeleted(0);
        tx.setCreatedAt(LocalDateTime.now());
        tx.setUpdatedAt(LocalDateTime.now());
        walletTransactionsMapper.insert(tx);
    }

    /**
     * 担保托管结算：支付成功 → 订单 0→1。{@link OrderApi#confirmPaid} 内部已对订单后续状态幂等。
     */
    private void onPaid(Payment payment) {
        orderApi.confirmPaid(payment.getOrderId(), payment.getUserId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String createAfterSale(Long orderId, Long buyerId, int type, String reason, BigDecimal amount) {
        if (orderId == null || buyerId == null || amount == null
                || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "售后申请参数非法");
        }
        if (type != 1 && type != 2) {
            throw new BizException(ErrorCode.PARAM_INVALID, "售后类型须为 1 仅退款 / 2 退货退款");
        }
        AfterSale afterSale = new AfterSale();
        afterSale.setAfterNo(AfterSaleNoGenerator.next());
        afterSale.setOrderId(orderId);
        afterSale.setUserId(buyerId);
        afterSale.setType(type);
        afterSale.setReason(reason);
        afterSale.setStatus(0); // 0 待处理
        afterSale.setRefundAmount(amount);
        afterSale.setDeleted(0);
        afterSale.setCreatedAt(LocalDateTime.now());
        afterSale.setUpdatedAt(LocalDateTime.now());
        int rows = afterSaleMapper.insert(afterSale);
        if (rows <= 0) {
            throw new BizException(ErrorCode.PAY_CREATE_FAIL, "售后单创建失败");
        }
        return afterSale.getAfterNo();
    }
}
