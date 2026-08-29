package com.retrade.payment.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付单。
 *
 * <p>对应数据库 {@code payment} 表（M0 Flyway V1.00）。{@code paymentNo} 为幂等键（BR7），
 * 支付渠道回调以它为去重依据。</p>
 *
 * <p>{@code status}：0 待支付 / 1 支付中 / 2 已支付 / 3 失败 / 4 已退款 / 5 已结算（担保打款完成）。</p>
 */
public class Payment implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    /** 支付流水号（幂等键） */
    private String paymentNo;
    private Long orderId;
    private String orderNo;
    /** 付款人(买家) member.id */
    private Long userId;
    /** sandbox / alipay / wechat / stripe(预留) */
    private String channel;
    /** 支付金额 */
    private BigDecimal amount;
    /** 0 待支付 1 支付中 2 已支付 3 失败 4 已退款 5 已结算 */
    private Integer status;
    private LocalDateTime paidAt;
    /** 渠道异步回调原文（幂等去重，BR7） */
    private String callbackBody;
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPaymentNo() {
        return paymentNo;
    }

    public void setPaymentNo(String paymentNo) {
        this.paymentNo = paymentNo;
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

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public String getCallbackBody() {
        return callbackBody;
    }

    public void setCallbackBody(String callbackBody) {
        this.callbackBody = callbackBody;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
