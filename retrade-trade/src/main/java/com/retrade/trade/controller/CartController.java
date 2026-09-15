package com.retrade.trade.controller;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.retrade.common.core.domain.Result;
import com.retrade.trade.dto.CartAddRequest;
import com.retrade.trade.dto.CartItemVO;
import com.retrade.trade.service.CartService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 购物车接口（C 端，须登录）。
 */
@Tag(name = "购物车 Cart", description = "购物车管理接口")
@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @PostMapping
    public Result<Void> add(@AuthenticationPrincipal Long memberId, @RequestBody CartAddRequest req) {
        cartService.addToCart(memberId, req);
        return Result.success();
    }

    @Operation(summary = "获取购物车列表")
    @GetMapping
    public Result<List<CartItemVO>> list(@AuthenticationPrincipal Long memberId) {
        return Result.success(cartService.listCart(memberId));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@AuthenticationPrincipal Long memberId, @PathVariable Long id,
                               @RequestParam Integer quantity) {
        cartService.updateQuantity(memberId, id, quantity);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> remove(@AuthenticationPrincipal Long memberId, @PathVariable Long id) {
        cartService.remove(memberId, id);
        return Result.success();
    }
}
