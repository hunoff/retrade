package com.retrade.trade.controller;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.retrade.common.core.domain.PageVO;
import com.retrade.common.core.domain.Result;
import com.retrade.trade.dto.ApplyRefundRequest;
import com.retrade.trade.dto.ApplyRefundResultVO;
import com.retrade.trade.dto.CancelOrderResultVO;
import com.retrade.trade.dto.ConfirmReceiveResultVO;
import com.retrade.trade.dto.CreateOrderRequest;
import com.retrade.trade.dto.CreateOrderResultVO;
import com.retrade.trade.dto.OrderListVO;
import com.retrade.trade.dto.OrderQuery;
import com.retrade.trade.dto.ShipRequest;
import com.retrade.trade.dto.ShipResultVO;
import com.retrade.trade.service.OrderService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订单接口（C 端，须登录）。
 */
@Tag(name = "订单 Order", description = "订单创建与状态流转接口")
@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /** 我的订单列表（买家/卖家，分页 + 状态/角色筛选，须登录） */
    @GetMapping
    public Result<PageVO<OrderListVO>> list(@AuthenticationPrincipal Long memberId,
                                            @ModelAttribute OrderQuery query) {
        return Result.success(orderService.myOrders(memberId, query));
    }

    @PostMapping
    public Result<CreateOrderResultVO> create(@AuthenticationPrincipal Long memberId,
                                               @RequestBody CreateOrderRequest req) {
        return Result.success(orderService.createOrder(memberId, req));
    }

    @PostMapping("/{orderId}/confirm")
    public Result<ConfirmReceiveResultVO> confirmReceive(@AuthenticationPrincipal Long memberId,
                                                          @PathVariable("orderId") Long orderId) {
        return Result.success(orderService.confirmReceive(memberId, orderId));
    }

    @PostMapping("/{orderId}/ship")
    @Operation(summary = "卖家发货（PAID→SHIPPED）")
    public Result<ShipResultVO> ship(@AuthenticationPrincipal Long memberId,
                                     @PathVariable("orderId") Long orderId,
                                     @RequestBody ShipRequest req) {
        return Result.success(orderService.ship(memberId, orderId, req));
    }

    @PostMapping("/{orderId}/cancel")
    public Result<CancelOrderResultVO> cancel(@AuthenticationPrincipal Long memberId,
                                               @PathVariable("orderId") Long orderId) {
        return Result.success(orderService.cancel(memberId, orderId));
    }

    @PostMapping("/{orderId}/refund")
    public Result<ApplyRefundResultVO> applyRefund(@AuthenticationPrincipal Long memberId,
                                                   @PathVariable("orderId") Long orderId,
                                                   @RequestBody ApplyRefundRequest req) {
        return Result.success(orderService.applyRefund(memberId, orderId, req));
    }
}
