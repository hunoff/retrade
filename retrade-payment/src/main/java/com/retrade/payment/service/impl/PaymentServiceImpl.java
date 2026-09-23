package com.retrade.payment.service.impl;

import com.retrade.common.api.OrderApi;
import com.retrade.common.api.ProductApi;
import com.retrade.common.api.dto.OrderSnapshot;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.common.lock.DistributedLockManager;
import com.retrade.payment.domain.AfterSale;
import com.retrade.payment.domain.Payment;
import com.retrade.payment.domain.PaymentRefund;
import com.retrade.payment.domain.WalletTransactions;
import com.retrade.payment.gateway.PaymentGateway;
import com.retrade.payment.mapper.AfterSaleMapper;
import com.retrade.payment.mapper.PaymentMapper;
import com.retrade.payment.mapper.PaymentRefundMapper;
import com.retrade.payment.mapper.WalletTransactionsMapper;
import com.retrade.payment.service.PaymentService;
import com.retrade.payment.util.AfterSaleNoGenerator;
import com.retrade.payment.util.PaymentNoGenerator;
import com.retrade.payment.util.RefundNoGenerator;
import com.retrade.payment.util.SettleNoGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 支付业务实现（步骤 3/4/5 + 企业级第一关改造）。
 *
 * <p>步骤 3：被交易域下单时调用 {@link #createPayment} 创建支付单（channel=sandbox）。</p>
 * <p>步骤 4：支付沙箱 + 担保托管。{@link #pay(Long, String)} 由 C 端「去支付」触发，
 * 调 {@link PaymentGateway} 发起支付，成功后把支付单推进到「已支付(2)」并
 * {@link #onPaid(Payment)} 经 {@link OrderApi#confirmPaid} 把订单 0→1（担保托管）。
 * {@link #handleCallback(String, String)} 为渠道异步回调入口，用 payment_no 幂等去重（BR7）。</p>
 *
 * <p>步骤 5：确认收货后担保打款（BR1）。{@link #settle(Long, Long, BigDecimal)} 由交易域
 * 在买家确认收货（订单进入 COMPLETED）后调用，把托管资金结算给卖家：支付单推进到
 * 「已结算(5)」，并写 {@code wallet_transactions} 账本（direction=收入, refType=SETTLE）留痕。
 * 幂等：已是「已结算」态直接返回。</p>
 *
 * <p>退款执行（本期收尾）：{@link #refund(String, Long, int, String)} 由卖家同意或平台仲裁触发，
 * 落 {@code payment_refund} 退款单、把支付单推进到「已退款(4)」、写 {@code wallet_transactions}
 * 账本（direction=支出, refType=REFUND）逆向留痕，并把售后单推进到「已完成」、订单经
 * {@link com.retrade.common.api.OrderApi#refundDone} 关闭；{@link #rejectAfterSale(String, Long, String)}
 * 为平台仲裁驳回（无资金动作，纠纷关闭）。两者均幂等（BR7）。</p>
 *
 * <p><b>企业级第一关（分布式锁 / 分布式事务）</b>：pay / handleCallback / settle / refund 是资金关键路径，
 * 并发重复调用（用户连点 + 渠道回调重试、或多实例部署）会导致重复打款/重复通知。改造点：
 * <ul>
 *   <li>① 分布式锁：上述四方法均经 {@link DistributedLockManager#runWithLock} 在同一 Redis 上加互斥锁，
 *       跨实例串行执行（看门狗续期防租期过期）；</li>
 *   <li>② 幂等最终防线：{@code wallet_transactions} 按 (order_id, ref_type) 唯一（V1.08），
 *       即便两实例同时越过锁，钱包流水插入触发 {@code DuplicateKeyException} 亦视为已处理，绝不双写；
 *       {@code payment}/{@code payment_refund} 的 payment_no / refund_no 唯一键同理兜底。</li>
 * </ul>
 * 注：DB 条件 UPDATE + 唯一约束本就是最终防线，分布式锁是「减少无效并发/防御性」的显式保障。</p>
 */
@Service
public class PaymentServiceImpl implements PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentServiceImpl.class);

    /** 支付单状态：0 待支付 / 2 已支付 / 4 已退款 / 5 已结算（1 支付中、3 失败） */
    private static final int STATUS_PENDING = 0;
    private static final int STATUS_PAID = 2;
    private static final int STATUS_REFUNDED = 4;
    private static final int STATUS_SETTLED = 5;

    /** 售后单状态：0 待处理 / 1 卖家同意 / 2 平台仲裁中 / 3 已完成 / 4 已驳回 */
    private static final int AFTER_SALE_PENDING = 0;
    private static final int AFTER_SALE_DONE = 3;
    private static final int AFTER_SALE_REJECTED = 4;

    /** 钱包账本方向：1 收入 / 2 支出 */
    private static final int TX_INCOME = 1;
    private static final int TX_EXPENSE = 2;

    /** 退款操作方类型：1 卖家同意 / 2 平台仲裁判买家胜 */
    private static final int OP_SELLER = 1;
    private static final int OP_PLATFORM = 2;

    /** 分布式锁租期（秒）：资金操作应在租期内完成，否则看门狗续期 */
    private static final int LOCK_LEASE_SECONDS = 30;

    private final PaymentMapper paymentMapper;
    private final PaymentGateway paymentGateway;
    private final OrderApi orderApi;
    private final ProductApi productApi;
    private final WalletTransactionsMapper walletTransactionsMapper;
    private final AfterSaleMapper afterSaleMapper;
    private final PaymentRefundMapper paymentRefundMapper;
    private final DistributedLockManager distributedLockManager;

    public PaymentServiceImpl(PaymentMapper paymentMapper, PaymentGateway paymentGateway,
                              OrderApi orderApi, ProductApi productApi,
                              WalletTransactionsMapper walletTransactionsMapper,
                              AfterSaleMapper afterSaleMapper, PaymentRefundMapper paymentRefundMapper,
                              DistributedLockManager distributedLockManager) {
        this.paymentMapper = paymentMapper;
        this.paymentGateway = paymentGateway;
        this.orderApi = orderApi;
        this.productApi = productApi;
        this.walletTransactionsMapper = walletTransactionsMapper;
        this.afterSaleMapper = afterSaleMapper;
        this.paymentRefundMapper = paymentRefundMapper;
        this.distributedLockManager = distributedLockManager;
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
        // ① 分布式锁：同一支付单的 pay / handleCallback 串行，杜绝并发重复支付
        return distributedLockManager.runWithLock("pay:" + paymentNo, LOCK_LEASE_SECONDS,
                () -> doPay(memberId, paymentNo));
    }

    private String doPay(Long memberId, String paymentNo) {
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
        // ① 分布式锁：与 pay 共用 paymentNo 锁键，避免「用户点击 + 渠道回调」并发双处理
        distributedLockManager.runWithLock("pay:" + paymentNo, LOCK_LEASE_SECONDS,
                () -> doHandleCallback(paymentNo, callbackBody));
    }

    private void doHandleCallback(String paymentNo, String callbackBody) {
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
        // ① 分布式锁：同一订单的打款串行
        distributedLockManager.runWithLock("settle:" + orderId, LOCK_LEASE_SECONDS,
                () -> doSettle(orderId, sellerId, amount));
    }

    private void doSettle(Long orderId, Long sellerId, BigDecimal amount) {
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
        tx.setDirection(TX_INCOME); // 1 收入
        tx.setAmount(amount);
        tx.setBalanceAfter(null);
        tx.setRefNo(SettleNoGenerator.next());
        tx.setRefType("SETTLE");
        tx.setRemark("担保交易完成，打款给卖家");
        tx.setDeleted(0);
        tx.setCreatedAt(LocalDateTime.now());
        tx.setUpdatedAt(LocalDateTime.now());
        try {
            walletTransactionsMapper.insert(tx);
        } catch (DuplicateKeyException ex) {
            // ② 幂等最终防线：唯一键 (order_id, ref_type) 已存在 → 此前已打款，视为成功
            log.warn("settle 钱包流水已存在（幂等跳过），orderId={}", orderId);
        }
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refund(String afterNo, Long operatorId, int operatorType, String remark) {
        // ① 分布式锁：同一售后单的退款串行
        distributedLockManager.runWithLock("refund:" + afterNo, LOCK_LEASE_SECONDS,
                () -> doRefund(afterNo, operatorId, operatorType, remark));
    }

    private void doRefund(String afterNo, Long operatorId, int operatorType, String remark) {
        if (afterNo == null || afterNo.isBlank() || operatorId == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "退款参数非法");
        }
        if (operatorType != OP_SELLER && operatorType != OP_PLATFORM) {
            throw new BizException(ErrorCode.PARAM_INVALID, "operatorType 须为 1 卖家 / 2 平台");
        }
        AfterSale afterSale = afterSaleMapper.selectByAfterNo(afterNo);
        if (afterSale == null) {
            throw new BizException(ErrorCode.PAY_CREATE_FAIL, "售后单不存在");
        }
        // BR7 幂等：已完成(3) 直接返回，不重复退款
        if (Objects.equals(afterSale.getStatus(), AFTER_SALE_DONE)) {
            return;
        }
        if (Objects.equals(afterSale.getStatus(), AFTER_SALE_REJECTED)) {
            throw new BizException(ErrorCode.BIZ_REJECTED, "售后单已驳回，不可退款");
        }
        if (afterSale.getStatus() != AFTER_SALE_PENDING
                && afterSale.getStatus() != 1 && afterSale.getStatus() != 2) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, "售后单状态非法（不可执行退款）");
        }
        // 校验操作方：卖家必须是订单卖家
        OrderSnapshot snapshot = orderApi.getSnapshot(afterSale.getOrderId());
        if (snapshot == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND, "关联订单不存在");
        }
        if (operatorType == OP_SELLER && !Objects.equals(snapshot.getSellerId(), operatorId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "仅订单卖家可同意退款");
        }
        Payment payment = paymentMapper.selectByOrderId(afterSale.getOrderId());
        if (payment == null) {
            throw new BizException(ErrorCode.PAY_CREATE_FAIL, "支付单不存在");
        }
        // BR7 幂等：已退款(4) 直接返回
        if (Objects.equals(payment.getStatus(), STATUS_REFUNDED)) {
            return;
        }
        BigDecimal amount = afterSale.getRefundAmount();
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "退款金额非法");
        }
        if (amount.compareTo(payment.getAmount()) > 0) {
            throw new BizException(ErrorCode.BIZ_REJECTED, "退款金额超过实付金额");
        }
        // 落退款单（sandbox 恒成功 → status=1）
        PaymentRefund refund = new PaymentRefund();
        refund.setRefundNo(RefundNoGenerator.next());
        refund.setPaymentId(payment.getId());
        refund.setOrderId(payment.getOrderId());
        refund.setAmount(amount);
        refund.setStatus(1);
        refund.setDeleted(0);
        refund.setCreatedAt(LocalDateTime.now());
        refund.setUpdatedAt(LocalDateTime.now());
        paymentRefundMapper.insert(refund);
        // 支付单标记已退款
        int rows = paymentMapper.updateStatus(payment.getId(), STATUS_REFUNDED);
        if (rows <= 0) {
            throw new BizException(ErrorCode.PAY_FAILED, "支付单退款失败");
        }
        // 逆向账本：退款给买家（direction=2 支出，refType=REFUND）
        WalletTransactions tx = new WalletTransactions();
        tx.setUserId(afterSale.getUserId());
        tx.setOrderId(afterSale.getOrderId());
        tx.setDirection(TX_EXPENSE);
        tx.setAmount(amount);
        tx.setBalanceAfter(null);
        tx.setRefNo(refund.getRefundNo());
        tx.setRefType("REFUND");
        tx.setRemark(remark == null || remark.isBlank() ? "退款给买家" : remark);
        tx.setDeleted(0);
        tx.setCreatedAt(LocalDateTime.now());
        tx.setUpdatedAt(LocalDateTime.now());
        try {
            walletTransactionsMapper.insert(tx);
        } catch (DuplicateKeyException ex) {
            // ② 幂等最终防线：唯一键 (order_id, ref_type) 已存在 → 此前已退款，视为成功
            log.warn("refund 钱包流水已存在（幂等跳过），afterNo={}", afterNo);
        }
        // 售后单推进到已完成(3)
        afterSaleMapper.updateStatus(afterSale.getId(), AFTER_SALE_DONE);
        // 订单关闭：REFUNDING(5) --REFUND_DONE--> CLOSED(6)
        orderApi.refundDone(afterSale.getOrderId());
        // 退货退款(type=2)：归还库存（仅退款不归还）
        if (Objects.equals(afterSale.getType(), 2)
                && snapshot.getProductId() != null && snapshot.getQuantity() != null) {
            productApi.restoreStock(snapshot.getProductId(), snapshot.getQuantity());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectAfterSale(String afterNo, Long adminId, String remark) {
        if (afterNo == null || afterNo.isBlank() || adminId == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "驳回参数非法");
        }
        AfterSale afterSale = afterSaleMapper.selectByAfterNo(afterNo);
        if (afterSale == null) {
            throw new BizException(ErrorCode.PAY_CREATE_FAIL, "售后单不存在");
        }
        // 幂等：已驳回(4) 直接返回
        if (Objects.equals(afterSale.getStatus(), AFTER_SALE_REJECTED)) {
            return;
        }
        if (Objects.equals(afterSale.getStatus(), AFTER_SALE_DONE)) {
            throw new BizException(ErrorCode.BIZ_REJECTED, "售后单已完成，不可驳回");
        }
        if (afterSale.getStatus() != AFTER_SALE_PENDING
                && afterSale.getStatus() != 1 && afterSale.getStatus() != 2) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, "售后单状态非法（不可执行驳回）");
        }
        // 仲裁驳回：售后单置已驳回(4)，纠纷关闭 → 订单 CLOSED(6)（无资金动作）
        afterSaleMapper.updateStatus(afterSale.getId(), AFTER_SALE_REJECTED);
        orderApi.refundDone(afterSale.getOrderId());
    }

    @Override
    public String getActiveAfterNo(Long orderId) {
        if (orderId == null) {
            return null;
        }
        // 取该订单全部未删除的售后单（按 id 倒序，最新在前），返回首条在途(0/1/2)的 after_no
        List<AfterSale> list = afterSaleMapper.selectByOrderId(orderId);
        if (list == null || list.isEmpty()) {
            return null;
        }
        for (AfterSale as : list) {
            Integer st = as.getStatus();
            // 0 待处理 / 1 卖家同意 / 2 平台仲裁中 视为可仲裁（在途）
            if (st != null && st < AFTER_SALE_DONE) {
                return as.getAfterNo();
            }
        }
        return null;
    }
}
