package com.retrade.product.cache;

import com.retrade.common.core.domain.PageVO;
import com.retrade.product.dto.ProductDetailVO;
import com.retrade.product.dto.ProductListVO;
import com.retrade.product.dto.ProductQuery;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Supplier;

/**
 * 商品读链路缓存「直通」实现（{@code @Profile("test")} 生效）。
 *
 * <p>不接入 Redis、不做任何缓存：直接执行 loader，行为与未启缓存完全一致。
 * 用于 IT —— 保证测试确定性强、且不依赖 Redis 实例（CI 无商品缓存需求），
 * 不必在 application-test.yml 单独关闭缓存开关。</p>
 */
@Service
@Profile("test")
public class NoopProductReadCache implements ProductReadCache {

    @Override
    public ProductDetailVO getDetail(Long id, Supplier<ProductDetailVO> loader) {
        return loader.get();
    }

    @Override
    public void evictDetail(Long id) {
        // no-op
    }

    @Override
    public List<ProductListVO> getRelated(Long id, Supplier<List<ProductListVO>> loader) {
        return loader.get();
    }

    @Override
    public void evictRelated(Long id) {
        // no-op
    }

    @Override
    public PageVO<ProductListVO> getList(ProductQuery q, Supplier<PageVO<ProductListVO>> loader) {
        return loader.get();
    }

    @Override
    public void bumpCatalogVersion() {
        // no-op
    }
}
