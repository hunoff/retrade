package com.retrade.product.domain;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 商品审核/封禁留痕。
 *
 * <p>对应数据库 {@code product_audit_log} 表（M0 Flyway V1.00）。
 * 每次管理员审核动作（approve/reject/ban/off_shelf）都会落一行，满足 BR6 全程可审计。</p>
 *
 * <p>{@code adminId} 文档约定指向 RuoYi 后台 {@code sys_user.id}（平台管理员）。
 * M1 阶段管理员接口暂挂 C2C 登录态，此处先记当前登录的 memberId；
 * M4 拆 {@code retrade-admin} 接入真实平台管理员角色后，改填 sys_user.id。</p>
 */
public class ProductAuditLog implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    /** 商品 product.id */
    private Long productId;
    /** 操作者：M1 暂为 member.id，M4 改为 sys_user.id */
    private Long adminId;
    /** approve / reject / ban / off_shelf */
    private String action;
    /** 违规原因（ban 必填，BR6 留痕） */
    private String reason;
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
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

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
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
