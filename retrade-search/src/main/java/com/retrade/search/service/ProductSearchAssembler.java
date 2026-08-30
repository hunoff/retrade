package com.retrade.search.service;

import com.retrade.common.api.ProductApi;
import com.retrade.common.api.dto.SellerBrief;
import com.retrade.common.api.dto.ProductSearchVO;
import com.retrade.common.util.HighlightUtil;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 商品搜索项 → 搜索结果视图的装配器（搜索 / 推荐共用，避免重复映射逻辑）。
 *
 * <p>只做「纯映射」，不发起任何跨模块调用；seller/category 快照由调用方先批量取回后传入，
 * 以合并查询、降低 N+1。</p>
 */
@Component
public class ProductSearchAssembler {

    /**
     * 装配一批搜索结果。
     *
     * @param items        商品搜索项（来自 ProductApi.searchProducts）
     * @param keyword      高亮关键词（null/空 → 仅转义，不高亮）
     * @param sellerMap    卖家 id → 卖家概要（来自 UserApi.getSellerBriefs）
     * @param categoryMap  类目 id → 类目名（来自 ProductApi.getCategoryBriefs）
     * @param favIds       当前用户收藏的商品 id 集合（用于标记 favorited）
     * @return 搜索结果视图列表，顺序与入参一致
     */
    public List<ProductSearchVO> assemble(List<ProductApi.ProductSearchItem> items,
                                         String keyword,
                                         Map<Long, SellerBrief> sellerMap,
                                         Map<Long, String> categoryMap,
                                         Set<Long> favIds) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        return items.stream()
                .map(it -> toVO(it, keyword, sellerMap, categoryMap, favIds))
                .collect(Collectors.toList());
    }

    private ProductSearchVO toVO(ProductApi.ProductSearchItem it, String keyword,
                                 Map<Long, SellerBrief> sellerMap, Map<Long, String> categoryMap,
                                 Set<Long> favIds) {
        ProductSearchVO vo = new ProductSearchVO();
        vo.setId(it.getId());
        vo.setTitle(HtmlUtils.htmlEscape(it.getTitle()));
        vo.setTitleHighlight(HighlightUtil.highlight(it.getTitle(), keyword));
        vo.setDescriptionHighlight(HighlightUtil.highlight(it.getDescription(), keyword));
        vo.setCoverImage(it.getCoverImage());
        vo.setPrice(it.getPrice());
        vo.setConditionLevel(it.getConditionLevel());
        vo.setFavCount(it.getFavCount());
        vo.setViewCount(it.getViewCount());

        Long sellerId = it.getSellerId();
        if (sellerId != null) {
            vo.setSeller(sellerMap != null ? sellerMap.get(sellerId) : null);
        }
        Long categoryId = it.getCategoryId();
        if (categoryId != null) {
            vo.setCategoryId(categoryId);
            vo.setCategoryName(categoryMap != null ? categoryMap.get(categoryId) : null);
        }
        vo.setFavorited(favIds != null && sellerId != null
                ? favIds.contains(it.getId())
                : (favIds != null && favIds.contains(it.getId())));
        return vo;
    }
}
