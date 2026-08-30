package com.retrade.search.service;

import com.alibaba.fastjson2.JSON;
import com.retrade.common.api.ProductApi;
import com.retrade.common.api.UserApi;
import com.retrade.common.api.dto.SearchParam;
import com.retrade.common.api.dto.SellerBrief;
import com.retrade.common.api.dto.ProductSearchVO;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 规则版「猜你喜欢」推荐（M3 步骤4）。
 *
 * <p>规则（设计 §3.4）：
 * <ul>
 *   <li>新用户（无收藏）→ 全站热门（credit 综合排序：信用+热度）取前 N；</li>
 *   <li>老用户（有收藏）→ 取偏好类目（收藏商品的类目），同类目在售按信用+热度排序，
 *       去重已收藏，不足 N 再用热门补足；</li>
 *   <li>结果缓存 Redis TTL 5min，降低计算压力。</li>
 * </ul>
 * 缓存读写均容错：Redis 不可用时不阻塞主流程，退化为准实时计算。</p>
 */
@Service
public class RecommendService {

    /** 推荐条数 */
    private static final int LIMIT = 20;
    /** Redis 缓存键前缀 */
    private static final String CACHE_PREFIX = "retrade:guess:";
    /** 缓存时长 */
    private static final Duration TTL = Duration.ofMinutes(5);

    private final ProductApi productApi;
    private final UserApi userApi;
    private final ProductSearchAssembler assembler;
    private final StringRedisTemplate redisTemplate;

    public RecommendService(ProductApi productApi,
                           UserApi userApi,
                           ProductSearchAssembler assembler,
                           StringRedisTemplate redisTemplate) {
        this.productApi = productApi;
        this.userApi = userApi;
        this.assembler = assembler;
        this.redisTemplate = redisTemplate;
    }

    /**
     * 猜你喜欢。
     *
     * @param userId 当前登录用户（必填；该接口要求登录）
     * @return 推荐商品视图列表（已补全卖家/类目，无关键词高亮）
     */
    public List<ProductSearchVO> guess(Long userId) {
        String cacheKey = CACHE_PREFIX + userId;
        // 1. 读缓存（容错）
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null && !cached.isEmpty()) {
                return JSON.parseArray(cached, ProductSearchVO.class);
            }
        } catch (Exception ignored) {
            // Redis 不可用 → 走实时计算
        }

        List<ProductSearchVO> result = compute(userId);

        // 2. 写缓存（容错）
        try {
            redisTemplate.opsForValue().set(cacheKey, JSON.toJSONString(result), TTL);
        } catch (Exception ignored) {
            // 写入失败不阻塞返回
        }
        return result;
    }

    private List<ProductSearchVO> compute(Long userId) {
        Set<Long> favIds = productApi.getFavoriteProductIds(userId);

        Set<Long> exclude = favIds == null ? new LinkedHashSet<>() : new LinkedHashSet<>(favIds);
        List<ProductApi.ProductSearchItem> candidates = new ArrayList<>();

        if (favIds == null || favIds.isEmpty()) {
            // 新用户：全站热门
            candidates.addAll(productApi.searchProducts(hotParam()).getList());
        } else {
            // 老用户：偏好类目 → 同类目在售
            Map<Long, Long> catMap = productApi.getProductCategoryIds(favIds);
            Set<Long> categories = catMap.values().stream()
                    .filter(c -> c != null)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            for (Long categoryId : categories) {
                if (candidates.size() >= LIMIT) {
                    break;
                }
                productApi.searchProducts(categoryParam(categoryId)).getList().stream()
                        .filter(it -> !exclude.contains(it.getId()))
                        .forEach(candidates::add);
            }
            // 偏好类目结果不足 → 用热门补足（仍排除已收藏）
            if (candidates.size() < LIMIT) {
                productApi.searchProducts(hotParam()).getList().stream()
                        .filter(it -> !exclude.contains(it.getId()))
                        .filter(it -> !candidates.contains(it))
                        .forEach(candidates::add);
            }
        }

        // 截断到 LIMIT 并补全卖家/类目（推荐无需高亮关键词）
        List<ProductApi.ProductSearchItem> top = candidates.stream().limit(LIMIT).collect(Collectors.toList());
        Set<Long> sellerIds = top.stream().map(ProductApi.ProductSearchItem::getSellerId)
                .filter(c -> c != null).collect(Collectors.toSet());
        Set<Long> categoryIds = top.stream().map(ProductApi.ProductSearchItem::getCategoryId)
                .filter(c -> c != null).collect(Collectors.toSet());
        Map<Long, SellerBrief> sellerMap = userApi.getSellerBriefs(sellerIds);
        Map<Long, String> categoryMap = productApi.getCategoryBriefs(categoryIds);

        return assembler.assemble(top, null, sellerMap, categoryMap, exclude);
    }

    private SearchParam hotParam() {
        SearchParam p = new SearchParam();
        p.setSort("credit");
        p.setSize(LIMIT);
        return p;
    }

    private SearchParam categoryParam(Long categoryId) {
        SearchParam p = new SearchParam();
        p.setCategoryId(categoryId);
        p.setSort("credit");
        p.setSize(LIMIT);
        return p;
    }
}
