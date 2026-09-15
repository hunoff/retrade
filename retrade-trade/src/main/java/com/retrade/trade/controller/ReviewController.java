package com.retrade.trade.controller;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.retrade.common.api.ReviewApi;
import com.retrade.common.api.dto.ReviewVO;
import com.retrade.common.core.domain.Result;
import com.retrade.trade.dto.CreateReviewRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 评价接口（C 端）。
 *
 * <p>提交评价须登录且为订单买家本人；查看某用户/某商品的评价公开（安全链已放行对应 GET）。</p>
 */
@Tag(name = "评价 Review", description = "订单评价接口")
@RestController
@RequestMapping("/api/v1")
public class ReviewController {

    private final ReviewApi reviewApi;

    public ReviewController(ReviewApi reviewApi) {
        this.reviewApi = reviewApi;
    }

    /** 提交订单评价（须买家本人、订单已完成、且未评价过） */
    @PostMapping("/orders/{orderId}/reviews")
    public Result<ReviewVO> create(@AuthenticationPrincipal Long memberId,
                                   @PathVariable("orderId") Long orderId,
                                   @RequestBody CreateReviewRequest req) {
        if (req == null) {
            throw new com.retrade.common.core.exception.BizException(
                    com.retrade.common.core.enums.ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        return Result.success(reviewApi.createReview(memberId, orderId, req.getRating(),
                req.getContent(), req.getImages()));
    }

    /** 某用户收到的全部评价（公开） */
    @Operation(summary = "获取用户收到的评价")
    @GetMapping("/users/{userId}/reviews")
    public Result<List<ReviewVO>> listByUser(@PathVariable("userId") Long userId) {
        return Result.success(reviewApi.listByUser(userId));
    }

    /** 某商品下的全部评价（公开） */
    @GetMapping("/products/{productId}/reviews")
    public Result<List<ReviewVO>> listByProduct(@PathVariable("productId") Long productId) {
        return Result.success(reviewApi.listByProduct(productId));
    }
}
