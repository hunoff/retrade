package com.retrade.message.controller;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.retrade.common.core.domain.Result;
import com.retrade.message.dto.InquiryVO;
import com.retrade.message.dto.PostInquiryRequest;
import com.retrade.message.service.ProductInquiryService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商品异步咨询接口（P0 最小可用）。
 *
 * <ul>
 *   <li>{@code GET /api/v1/products/{id}/inquiries} —— 列表公开可溯（安全链已放行 GET）。</li>
 *   <li>{@code POST /api/v1/products/{id}/inquiries} —— 登录用户发布；敏感词过滤 + 商品存在校验（A2001）。</li>
 * </ul>
 */
@Tag(name = "商品咨询 ProductInquiry", description = "商品异步咨询接口")
@RestController
@RequestMapping("/api/v1/products")
public class ProductInquiryController {

    private final ProductInquiryService inquiryService;

    public ProductInquiryController(ProductInquiryService inquiryService) {
        this.inquiryService = inquiryService;
    }

    /** 商品咨询列表（公开） */
    @Operation(summary = "获取商品咨询列表")
    @GetMapping("/{productId}/inquiries")
    public Result<List<InquiryVO>> list(@PathVariable("productId") Long productId) {
        return Result.success(inquiryService.listByProduct(productId));
    }

    /** 发布咨询（登录） */
    @PostMapping("/{productId}/inquiries")
    public Result<List<InquiryVO>> post(@AuthenticationPrincipal Long memberId,
                                        @PathVariable("productId") Long productId,
                                        @RequestBody PostInquiryRequest req) {
        return Result.success(inquiryService.post(productId, memberId, req.getContent(), req.getParentId()));
    }
}
