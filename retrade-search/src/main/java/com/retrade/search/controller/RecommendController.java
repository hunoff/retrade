package com.retrade.search.controller;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.retrade.common.api.dto.ProductSearchVO;
import com.retrade.common.core.domain.Result;
import com.retrade.search.service.RecommendService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 「猜你喜欢」推荐接口（M3 步骤4）。
 *
 * <p>{@code GET /api/v1/recommend/guess} 需登录（安全链要求 JWT）。返回规则版推荐列表，
 * 结果缓存 5min。</p>
 */
@Tag(name = "推荐 Recommend", description = "个性化推荐接口")
@RestController
@RequestMapping("/api/v1")
public class RecommendController {

    private final RecommendService recommendService;

    public RecommendController(RecommendService recommendService) {
        this.recommendService = recommendService;
    }

    @Operation(summary = "猜你喜欢推荐")
    @GetMapping("/recommend/guess")
    public Result<List<ProductSearchVO>> guess(@AuthenticationPrincipal Long memberId) {
        return Result.success(recommendService.guess(memberId));
    }
}
