package com.retrade.search.service;

import com.retrade.common.api.ProductApi;
import com.retrade.common.api.UserApi;
import com.retrade.common.api.dto.SearchParam;
import com.retrade.common.api.dto.SellerBrief;
import com.retrade.common.api.dto.ProductSearchVO;
import com.retrade.common.core.domain.PageVO;
import com.retrade.common.util.SensitiveWordFilter;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 商品搜索业务（M3 步骤4）。
 *
 * <p>职责：持有 {@link SearchParam}，委托 {@link ProductApi#searchProducts} 完成在售筛选与排序，
 * 再由本模块补全卖家/类目快照与收藏标记，并对命中关键词的标题/描述做高亮。</p>
 *
 * <p>降级策略：关键词含敏感词时，不抛错、直接返回空分页（搜索不白屏，设计 §3.5 / §5）。</p>
 */
@Service
public class SearchService {

    private final ProductApi productApi;
    private final UserApi userApi;
    private final SensitiveWordFilter sensitiveWordFilter;
    private final ProductSearchAssembler assembler;

    public SearchService(ProductApi productApi,
                         UserApi userApi,
                         SensitiveWordFilter sensitiveWordFilter,
                         ProductSearchAssembler assembler) {
        this.productApi = productApi;
        this.userApi = userApi;
        this.sensitiveWordFilter = sensitiveWordFilter;
        this.assembler = assembler;
    }

    /**
     * 执行搜索。
     *
     * @param param    搜索参数（null 视为默认参数）
     * @param memberId 当前登录用户（null=未登录，favorited 恒为 false）
     * @return 分页搜索结果（含高亮与卖家/类目补全）
     */
    public PageVO<ProductSearchVO> search(SearchParam param, Long memberId) {
        if (param == null) {
            param = new SearchParam();
        }
        // 敏感词关键词 → 直接返回空结果，不报错（搜索降级不白屏）
        if (sensitiveWordFilter.contains(param.getKeyword())) {
            return new PageVO<>(Collections.emptyList(), 0L, param.getPage(), param.getSafeSize());
        }

        PageVO<ProductApi.ProductSearchItem> page = productApi.searchProducts(param);

        Set<Long> sellerIds = page.getList().stream()
                .map(ProductApi.ProductSearchItem::getSellerId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> categoryIds = page.getList().stream()
                .map(ProductApi.ProductSearchItem::getCategoryId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, SellerBrief> sellerMap = userApi.getSellerBriefs(sellerIds);
        Map<Long, String> categoryMap = productApi.getCategoryBriefs(categoryIds);
        Set<Long> favIds = memberId != null ? productApi.getFavoriteProductIds(memberId) : Collections.emptySet();

        List<ProductSearchVO> vos = assembler.assemble(
                page.getList(), param.getKeyword(), sellerMap, categoryMap, favIds);

        return new PageVO<>(vos, page.getTotal(), page.getPage(), page.getSize());
    }
}
