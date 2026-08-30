package com.retrade.admin.domain;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 管理员操作审计（BR6 留痕）。
 *
 * <p>对应数据库 {@code admin_operation_log} 表。所有 {@code /api/v1/admin/**} 写操作（封禁用户 /
 * 商品审核）都落一行，记录操作者、动作、目标与详情，满足全程可审计。</p>
 *
 * <p>{@code adminId} 存平台管理员 member.id（M4 role=2）。</p>
 */
public class AdminOpLog implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    /** 操作者：平台管理员 member.id */
    private Long adminId;
    /** ban_user / unban_user / audit_product / arbitrate_order ... */
    private String action;
    /** user / product / order */
    private String targetType;
    /** 目标业务 id */
    private Long targetId;
    /** 详情（如审核动作 + 原因） */
    private String detail;
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getAdminId() {
        return adminId;
    }

    public void setAdminId(Long adminId) {
        this.adminId = adminId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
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
