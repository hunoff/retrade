package com.retrade.payment.service.impl;

import com.retrade.common.api.OrderApi;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.payment.domain.Payment;
import com.retrade.payment.gateway.PaymentGateway;
import com.retrade.payment.mapper.PaymentMapper;
import com.retrade.payment.service.PaymentService;
import com.retrade.payment.util.PaymentNoGenerator;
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
 */
@Service
public class PaymentServiceImpl implements PaymentService {

    /** 支付单状态：0 待支付 / 2 已支付（1 支付中、3 失败、4 已退款） */
    private static final int STATUS_PENDING = 0;
    private static final int STATUS_PAID = 2;

    private final PaymentMapper paymentMapper;
    private final PaymentGateway paymentGateway;
    private final OrderApi orderApi;

    public PaymentServiceImpl(PaymentMapper paymentMapper, PaymentGateway paymentGateway, OrderApi orderApi) {
        this.paymentMapper = paymentMapper;
        this.paymentGateway = paymentGateway;
        this.orderApi = orderApi;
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

    /**
     * 担保托管结算：支付成功 → 订单 0→1。{@link OrderApi#confirmPaid} 内部已对订单后续状态幂等。
     */
    private void onPaid(Payment payment) {
        orderApi.confirmPaid(payment.getOrderId(), payment.getUserId());
    }
}
