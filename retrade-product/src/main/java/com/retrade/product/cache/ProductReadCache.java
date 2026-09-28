package com.retrade.product.cache;

import com.retrade.common.core.domain.PageVO;
import com.retrade.product.dto.ProductDetailVO;
import com.retrade.product.dto.ProductListVO;
import com.retrade.product.dto.ProductQuery;

import java.util.List;
import java.util.function.Supplier;

/**
 * 商品读链路缓存门面。
 *
 * <p>实现有两种，按 Spring profile 二选一：
 * <ul>
 *   <li>{@link RedisProductReadCache}（{@code @Profile("!test")}）：真缓存，基于 Redis；</li>
 *   <li>{@link NoopProductReadCache}（{@code @Profile("test")}）：直通，不缓存，保证 IT 确定性强、不依赖 Redis。</li>
 * </ul>
 * 业务层只依赖本接口，不感知具体实现。</p>
 */
public interface ProductReadCache {

    /** 详情缓存读取（含防击穿/防穿透/降级），未命中时由 loader 加载并回填 */
    ProductDetailVO getDetail(Long id, Supplier<ProductDetailVO> loader);

    /** 失效指定商品详情缓存 */
    void evictDetail(Long id);

    /** 相关推荐缓存读取 */
    List<ProductListVO> getRelated(Long id, Supplier<List<ProductListVO>> loader);

    /** 失效指定商品相关推荐缓存 */
    void evictRelated(Long id);

    /** 列表缓存读取（含版本号整体失效/降级），未命中时由 loader 加载并回填 */
    PageVO<ProductListVO> getList(ProductQuery q, Supplier<PageVO<ProductListVO>> loader);

    /** 目录版本号 +1，令所有列表缓存键整体失效（写路径在商品增删改时调用） */
    void bumpCatalogVersion();
}
