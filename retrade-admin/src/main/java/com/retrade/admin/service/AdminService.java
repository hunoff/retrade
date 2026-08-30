package com.retrade.admin.service;

import com.retrade.admin.dto.AdminDashboardVO;
import com.retrade.admin.dto.AdminOrderDetailVO;
import com.retrade.admin.dto.ArbitrateResultVO;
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

    /**
     * 后台查看纠纷订单详情（仲裁前查看）：组合订单快照与订单状态。
     */
    AdminOrderDetailVO getOrderDetail(Long orderId);

    /**
     * 纠纷仲裁（M4 步骤6）：
     * <ul>
     *   <li>{@code buyer_wins}：调 {@code PaymentApi.refund} 退款买家 + 关单；</li>
     *   <li>{@code seller_wins}：调 {@code PaymentApi.rejectAfterSale} 关单（不退款）；</li>
     * </ul>
     * 均按请求对买卖双方做信用分调整（{@code CreditApi.changeCredit}），并向双方发系统通知，
     * 并写 {@code admin_operation_log} 留痕。仅 {@code REFUNDING(5)} 订单可仲裁。
     *
     * @return 仲裁结果（含 after_no 与是否退款）
     */
    ArbitrateResultVO arbitrateOrder(Long adminId, Long orderId, String decision,
                                      String reason, int buyerDelta, int sellerDelta);

    /**
     * 管理后台数据看板（M4 步骤7）：注册用户 / 成交 GMV / 订单 / 纠纷 四项聚合指标。
     * 结果以 Redis 缓存 5 分钟（key {@code retrade:admin:dashboard}），过期回源。
     */
    AdminDashboardVO getDashboard();

    /**
     * 管理员新建类目（M4 步骤7 类目配置）：委托 {@code ProductApi.createCategory} 执行领域校验与落库，
     * 本方法补充写 {@code admin_operation_log} 留痕。
     *
     * @return 新类目 id
     */
    long createCategory(Long adminId, String name, Long parentId, Integer level, Integer sort);

    /**
     * 管理员更新类目（M4 步骤7 类目配置）：委托 {@code ProductApi.updateCategory}，
     * 补充写 {@code admin_operation_log} 留痕。
     */
    void updateCategory(Long adminId, Long id, String name, Integer sort);

    /**
     * 管理员逻辑删除类目（M4 步骤7 类目配置）：委托 {@code ProductApi.deleteCategory}，
     * 补充写 {@code admin_operation_log} 留痕。
     */
    void deleteCategory(Long adminId, Long id);
}
