package com.retrade.payment.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 虚拟账户资金流水（账本）。
 *
 * <p>对应数据库 {@code wallet_transactions} 表（M2 新增，Flyway V1.03）。
 * 用于满足 BR1「确认收货担保打款给卖家」的资金留痕与可追溯，不强制维护余额快照。</p>
 *
 * <p>{@code direction}：1 收入 / 2 支出 / 3 冻结(预留)。
 * {@code refType}：PAY / REFUND / SETTLE，配合 {@code refNo}（payment_no / after_no / settle_no）定位来源。</p>
 */
public class WalletTransactions implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    /** 资金变动方 member.id */
    private Long userId;
    private Long orderId;
    /** 1 收入 2 支出 3 冻结(预留) */
    private Integer direction;
    /** 变动金额（始终为正） */
    private BigDecimal amount;
    /** 变动后余额（本期不强制，可空） */
    private BigDecimal balanceAfter;
    /** 关联单号 payment_no / after_no / settle_no */
    private String refNo;
    /** PAY / REFUND / SETTLE */
    private String refType;
    private String remark;
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Integer getDirection() {
        return direction;
    }

    public void setDirection(Integer direction) {
        this.direction = direction;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public BigDecimal getBalanceAfter() {
        return balanceAfter;
    }

    public void setBalanceAfter(BigDecimal balanceAfter) {
        this.balanceAfter = balanceAfter;
    }

    public String getRefNo() {
        return refNo;
    }

    public void setRefNo(String refNo) {
        this.refNo = refNo;
    }

    public String getRefType() {
        return refType;
    }

    public void setRefType(String refType) {
        this.refType = refType;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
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
