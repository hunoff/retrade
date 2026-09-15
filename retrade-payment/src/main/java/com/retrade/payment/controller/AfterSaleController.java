package com.retrade.payment.controller;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.retrade.common.core.domain.Result;
import com.retrade.payment.service.PaymentService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 售后/退款处理入口（M2 退款执行）。
 *
 * <p>售后申请由交易域 {@code OrderController.applyRefund} 经 {@code PaymentApi.createAfterSale} 落单。
 * 本控制器提供后续处理入口：</p>
 * <ul>
 *   <li>卖家同意退款：{@code POST /api/v1/after-sales/{afterNo}/approve}（operatorType=1，校验为订单卖家）</li>
 *   <li>平台仲裁判买家胜（执行退款）：{@code POST /api/v1/admin/after-sales/{afterNo}/refund}（operatorType=2）</li>
 *   <li>平台仲裁驳回（关闭纠纷，无资金动作）：{@code POST /api/v1/admin/after-sales/{afterNo}/reject}</li>
 * </ul>
 *
 * <p>身份沿用 C2C 登录态（{@code @AuthenticationPrincipal Long} 取操作者 member.id）；
 * 真实平台管理员角色门禁由 M4 拆 {@code retrade-admin} 时接入，本期仅按 operatorType 区分操作方。</p>
 */
@Tag(name = "售后 AfterSale", description = "售后退款与仲裁处理接口")
@RestController
@RequestMapping("/api/v1")
public class AfterSaleController {

    private final PaymentService paymentService;

    public AfterSaleController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /** 卖家同意退款 → 执行退款（资金原路退回买家 + 订单关闭 + 退货退款归还库存） */
    @PostMapping("/after-sales/{afterNo}/approve")
    public Result<Void> approve(@AuthenticationPrincipal Long sellerId,
                                @PathVariable("afterNo") String afterNo,
                                @RequestParam(required = false) String remark) {
        paymentService.refund(afterNo, sellerId, 1, remark);
        return Result.success();
    }

    /** 平台仲裁判买家胜 → 执行退款（operatorType=2） */
    @Operation(summary = "平台仲裁判买家胜（执行退款）")
    @PostMapping("/admin/after-sales/{afterNo}/refund")
    public Result<Void> adminRefund(@AuthenticationPrincipal Long adminId,
                                    @PathVariable("afterNo") String afterNo,
                                    @RequestParam(required = false) String remark) {
        paymentService.refund(afterNo, adminId, 2, remark);
        return Result.success();
    }

    /** 平台仲裁驳回 → 关闭纠纷（无资金动作） */
    @PostMapping("/admin/after-sales/{afterNo}/reject")
    public Result<Void> adminReject(@AuthenticationPrincipal Long adminId,
                                    @PathVariable("afterNo") String afterNo,
                                    @RequestParam(required = false) String remark) {
        paymentService.rejectAfterSale(afterNo, adminId, remark);
        return Result.success();
    }
}
