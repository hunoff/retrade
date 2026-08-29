package com.retrade.payment.service.impl;

import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.payment.domain.Payment;
import com.retrade.payment.mapper.PaymentMapper;
import com.retrade.payment.service.PaymentService;
import com.retrade.payment.util.PaymentNoGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付业务实现（步骤 3：被交易域下单时调用创建支付单）。
 *
 * <p>本期 {@code channel} 固定 {@code sandbox}（M2 设计 §4 支付沙箱），真实渠道在 M2 步骤 4 接入。
 * 支付单以 {@code paymentNo} 唯一键保证幂等（BR7）。</p>
 */
@Service
public class PaymentServiceImpl implements PaymentService {

    /** 支付单初始状态：0 待支付 */
    private static final int STATUS_PENDING = 0;

    private final PaymentMapper paymentMapper;

    public PaymentServiceImpl(PaymentMapper paymentMapper) {
        this.paymentMapper = paymentMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String createPayment(Long orderId, String orderNo, Long buyerId, BigDecimal amount) {
        if (orderId == null || orderNo == null || buyerId == null || amount == null
                || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.PAY_CREATE_FAIL, "支付单参数非法");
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
}
