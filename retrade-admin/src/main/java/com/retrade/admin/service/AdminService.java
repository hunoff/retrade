package com.retrade.admin.service;

import com.retrade.common.api.dto.AuditResultVO;

/**
 * 平台管理后台业务接口（M4 步骤5）。
 *
 * <p>所有方法由 {@code /api/v1/admin/**} 端点经 {@code @RequireAdmin} 切面鉴权后调用，
 * 并统一写入 {@code admin_operation_log}（BR6 留痕）。</p>
 */
public interface AdminService {

    /**
     * 商品审核 / 封禁（BR6）：委托 {@code ProductApi.audit} 变更状态并写 {@code product_audit_log}，
     * 本方法补充写 {@code admin_operation_log} 并发布 {@code ProductAuditEvent} 通知卖家。
     *
     * @return 审核结果（含新状态与卖家 id）
     */
    AuditResultVO auditProduct(Long adminId, Long productId, String action, String reason);

    /**
     * 封禁 / 解禁用户：委托 {@code UserApi.updateUserStatus} 改 member.status，
     * 本方法补充写 {@code admin_operation_log} 并向被操作用户发系统通知。
     *
     * @param status 0 禁用 / 1 正常
     */
    void banUser(Long adminId, Long userId, int status, String reason);
}
