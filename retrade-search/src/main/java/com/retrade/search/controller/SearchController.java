package com.retrade.search.controller;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.retrade.common.api.dto.SearchParam;
import com.retrade.common.api.dto.ProductSearchVO;
import com.retrade.common.core.domain.PageVO;
import com.retrade.common.core.domain.Result;
import com.retrade.search.service.SearchService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * 商品搜索接口（M3 步骤4）。
 *
 * <p>{@code GET /api/v1/search} 公开（安全链已放行 GET）。支持关键词 + 多维筛选 + 排序，
 * 返回结果标题/描述含关键词高亮，并补全卖家与类目信息；登录用户额外标记是否已收藏。</p>
 */
@Tag(name = "搜索 Search", description = "商品搜索接口")
@RestController
@RequestMapping("/api/v1")
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/search")
    public Result<PageVO<ProductSearchVO>> search(@AuthenticationPrincipal Long memberId,
                                                 @RequestParam(value = "keyword", required = false) String keyword,
                                                 @RequestParam(value = "categoryId", required = false) Long categoryId,
                                                 @RequestParam(value = "sellerId", required = false) Long sellerId,
                                                 @RequestParam(value = "conditionLevel", required = false) Integer conditionLevel,
                                                 @RequestParam(value = "minPrice", required = false) BigDecimal minPrice,
                                                 @RequestParam(value = "maxPrice", required = false) BigDecimal maxPrice,
                                                 @RequestParam(value = "sort", required = false, defaultValue = "newest") String sort,
                                                 @RequestParam(value = "page", required = false, defaultValue = "1") int page,
                                                 @RequestParam(value = "size", required = false, defaultValue = "20") int size) {
        SearchParam param = new SearchParam();
        param.setKeyword(keyword);
        param.setCategoryId(categoryId);
        param.setSellerId(sellerId);
        param.setConditionLevel(conditionLevel);
        param.setMinPrice(minPrice);
        param.setMaxPrice(maxPrice);
        param.setSort(sort);
        param.setPage(page);
        param.setSize(size);
        return Result.success(searchService.search(param, memberId));
    }
}
