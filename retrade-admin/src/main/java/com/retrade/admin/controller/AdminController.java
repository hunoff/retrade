package com.retrade.admin.controller;

import com.retrade.admin.dto.AdminOrderDetailVO;
import com.retrade.admin.dto.ArbitrateRequest;
import com.retrade.admin.dto.ArbitrateResultVO;
import com.retrade.admin.dto.AuditRequest;
import com.retrade.admin.dto.BanUserRequest;
import com.retrade.admin.service.AdminService;
import com.retrade.common.annotation.RequireAdmin;
import com.retrade.common.api.dto.AuditResultVO;
import com.retrade.common.core.domain.Result;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 平台管理后台接口（M4 步骤5，承载 {@code /api/v1/admin/**} 全部端点）。
 *
 * <p>所有端点均标注 {@link RequireAdmin}，由 retrade-common 的 {@code AdminAuthAspect}
 * 校验 {@code member.role == 2}（否则 {@code A0003}）；C2C 安全链已兜底为 {@code authenticated()}。</p>
 */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    /**
     * 商品审核 / 封禁（BR6）：approve 通过 / reject 驳回 / ban 违规封禁 / off_shelf 下架。
     * ban 必须带 reason。状态变更与 {@code product_audit_log} 由 retrade-product 完成，
     * 本端点补充写 {@code admin_operation_log} 并通知卖家。
     */
    @RequireAdmin
    @PostMapping("/products/{productId}/audit")
    public Result<AuditResultVO> audit(@AuthenticationPrincipal Long adminId,
                                       @PathVariable Long productId,
                                       @RequestBody AuditRequest request) {
        if (request == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        return Result.success(adminService.auditProduct(adminId, productId, request.getAction(), request.getReason()));
    }

    /**
     * 封禁 / 解禁用户：status 0 禁用 / 1 正常。写 {@code admin_operation_log} 并向用户发系统通知。
     */
    @RequireAdmin
    @PostMapping("/users/{userId}/ban")
    public Result<Void> ban(@AuthenticationPrincipal Long adminId,
                            @PathVariable Long userId,
                            @RequestBody BanUserRequest request) {
        if (request == null || request.getStatus() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "status 不能为空");
        }
        adminService.banUser(adminId, userId, request.getStatus(), request.getReason());
        return Result.success();
    }

    /**
     * 后台查看纠纷订单详情（仲裁前查看）。
     */
    @RequireAdmin
    @GetMapping("/orders/{orderId}")
    public Result<AdminOrderDetailVO> orderDetail(@AuthenticationPrincipal Long adminId,
                                                  @PathVariable Long orderId) {
        return Result.success(adminService.getOrderDetail(orderId));
    }

    /**
     * 纠纷仲裁（M4 步骤6）：buyer_wins 退款买家并关单 / seller_wins 关单不退；
     * 按请求对买卖双方做信用分调整，并向双方发系统通知，写 admin_operation_log。
     */
    @RequireAdmin
    @PostMapping("/orders/{orderId}/arbitrate")
    public Result<ArbitrateResultVO> arbitrate(@AuthenticationPrincipal Long adminId,
                                              @PathVariable Long orderId,
                                              @RequestBody ArbitrateRequest request) {
        if (request == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        ArbitrateResultVO result = adminService.arbitrateOrder(adminId, orderId,
                request.getDecision(), request.getReason(),
                request.getBuyerCreditDelta(), request.getSellerCreditDelta());
        return Result.success(result);
    }
}
