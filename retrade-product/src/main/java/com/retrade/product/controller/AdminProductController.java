package com.retrade.product.controller;

import com.retrade.common.core.domain.Result;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.product.dto.AdminAuditRequest;
import com.retrade.product.dto.AdminAuditResultVO;
import com.retrade.product.service.ProductService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商品管理员接口（M1 步骤 7）。
 *
 * <p>路径前缀 {@code /api/v1/admin/products}，需 Bearer 令牌。M1 阶段管理员接口暂挂 C2C 登录态，
 * 由 {@code @AuthenticationPrincipal Long memberId} 取操作者（作为 audit_log.admin_id 的临时值）；
 * 真实平台管理员角色与权限门禁由 M4 拆 {@code retrade-admin} 时接入 RuoYi sys_user。</p>
 */
@RestController
@RequestMapping("/api/v1/admin/products")
public class AdminProductController {

    private final ProductService productService;

    public AdminProductController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * 审核 / 封禁商品：approve 通过 / reject 驳回 / ban 违规封禁 / off_shelf 下架。
     * 经状态机校验后变更状态并写 {@code product_audit_log}（BR6）。ban 必须带 reason。
     */
    @PostMapping("/{id}/audit")
    public Result<AdminAuditResultVO> audit(@AuthenticationPrincipal Long adminId,
                                            @PathVariable Long id,
                                            @RequestBody AdminAuditRequest request) {
        if (request == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        return Result.success(productService.audit(adminId, id, request.getAction(), request.getReason()));
    }
}
