package com.retrade.user.domain;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 信用分变动流水（对应 {@code user_credit_log}，M0 Flyway V1.00）。
 *
 * <p>每次信用分调整（评价 BR5 / 仲裁 / 违规）都追加一条记录，{@code change} 为本次变动值，
 * {@code balance} 为变动后余额（下限 0）。</p>
 */
public class UserCreditLog implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    /** FK->member.id */
    private Long userId;
    /** 本次变动值（可负） */
    private Integer change;
    /** 变动后余额 */
    private Integer balance;
    /** 变更原因 */
    private String reason;
    /** 关联业务类型（review/arbitration/violation/...） */
    private String refType;
    /** 关联业务 id */
    private Long refId;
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

    public Integer getChange() {
        return change;
    }

    public void setChange(Integer change) {
        this.change = change;
    }

    public Integer getBalance() {
        return balance;
    }

    public void setBalance(Integer balance) {
        this.balance = balance;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getRefType() {
        return refType;
    }

    public void setRefType(String refType) {
        this.refType = refType;
    }

    public Long getRefId() {
        return refId;
    }

    public void setRefId(Long refId) {
        this.refId = refId;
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
