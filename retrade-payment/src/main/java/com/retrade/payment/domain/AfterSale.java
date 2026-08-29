package com.retrade.payment.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 售后/退款申请。
 *
 * <p>对应数据库 {@code after_sale} 表（M0 Flyway V1.00）。{@code afterNo} 为售后单号。</p>
 *
 * <p>{@code type}：1 仅退款 / 2 退货退款。{@code status}：0 待处理 / 1 卖家同意 / 2 平台仲裁中 / 3 已完成 / 4 已驳回。</p>
 */
public class AfterSale implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    /** 售后单号 */
    private String afterNo;
    private Long orderId;
    /** 申请人(买家) member.id */
    private Long userId;
    /** 1 仅退款 2 退货退款 */
    private Integer type;
    /** 退款原因 */
    private String reason;
    /** 0 待处理 1 卖家同意 2 平台仲裁中 3 已完成 4 已驳回 */
    private Integer status;
    /** 退款金额 */
    private BigDecimal refundAmount;
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAfterNo() {
        return afterNo;
    }

    public void setAfterNo(String afterNo) {
        this.afterNo = afterNo;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Integer getType() {
        return type;
    }

    public void setType(Integer type) {
        this.type = type;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public BigDecimal getRefundAmount() {
        return refundAmount;
    }

    public void setRefundAmount(BigDecimal refundAmount) {
        this.refundAmount = refundAmount;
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
