package com.retrade.trade.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 下单结果 VO。
 */
public class CreateOrderResultVO {

    private Long orderId;
    private String orderNo;
    private BigDecimal amount;
    private String paymentNo;
    private LocalDateTime expireAt;

    public CreateOrderResultVO() {
    }

    public CreateOrderResultVO(Long orderId, String orderNo, BigDecimal amount,
                               String paymentNo, LocalDateTime expireAt) {
        this.orderId = orderId;
        this.orderNo = orderNo;
        this.amount = amount;
        this.paymentNo = paymentNo;
        this.expireAt = expireAt;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public String getOrderNo() {
        return orderNo;
    }

    public void setOrderNo(String orderNo) {
        this.orderNo = orderNo;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getPaymentNo() {
        return paymentNo;
    }

    public void setPaymentNo(String paymentNo) {
        this.paymentNo = paymentNo;
    }

    public LocalDateTime getExpireAt() {
        return expireAt;
    }

    public void setExpireAt(LocalDateTime expireAt) {
        this.expireAt = expireAt;
    }
}
