package com.retrade.user.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 信用分流水视图（GET /api/v1/users/credit）。
 *
 * <p>P1 才会真实写入流水；M1 阶段 logs 固定返回空列表。</p>
 */
@Schema(description = "信用分流水视图（GET /api/v1/users/credit）")
public class CreditLogVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "id")
    private Long id;
    @Schema(description = "change")
    private Integer change;
    @Schema(description = "balance")
    private Integer balance;
    @Schema(description = "reason")
    private String reason;
    @Schema(description = "refType")
    private String refType;
    @Schema(description = "refId")
    private Long refId;
    @Schema(description = "createdAt")
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
