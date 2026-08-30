package com.retrade.common.api.dto;

import java.time.LocalDateTime;

/**
 * 信用分变动日志视图（retrade-user 实现 CreditApi 后返回）。
 */
public class CreditLogVO {

    private Long id;
    private Long memberId;
    private int delta;
    private int balanceAfter;
    private String reason;
    private String refType;
    private Long refId;
    private LocalDateTime createdAt;

    public CreditLogVO() {
    }

    public CreditLogVO(Long id, Long memberId, int delta, int balanceAfter, String reason,
                       String refType, Long refId, LocalDateTime createdAt) {
        this.id = id;
        this.memberId = memberId;
        this.delta = delta;
        this.balanceAfter = balanceAfter;
        this.reason = reason;
        this.refType = refType;
        this.refId = refId;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public void setMemberId(Long memberId) {
        this.memberId = memberId;
    }

    public int getDelta() {
        return delta;
    }

    public void setDelta(int delta) {
        this.delta = delta;
    }

    public int getBalanceAfter() {
        return balanceAfter;
    }

    public void setBalanceAfter(int balanceAfter) {
        this.balanceAfter = balanceAfter;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
