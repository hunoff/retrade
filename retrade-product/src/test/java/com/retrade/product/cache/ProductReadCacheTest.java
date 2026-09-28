package com.retrade.product.cache;

import com.retrade.common.core.domain.PageVO;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.product.config.ProductCacheProperties;
import com.retrade.product.dto.ProductDetailVO;
import com.retrade.product.dto.ProductListVO;
import com.retrade.product.dto.ProductQuery;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * RedisProductReadCache 单元测试（不依赖真实 Redis，纯 Mockito）。
 * 覆盖：cache-aside 命中/未命中、防穿透空标记、Redis 降级、防击穿等待路径、列表缓存往返。
 */
class ProductReadCacheTest {

    private StringRedisTemplate redis() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        return redis;
    }

    private ProductDetailVO sampleDetail(Long id) {
        ProductDetailVO v = new ProductDetailVO();
        v.setId(id);
        v.setTitle("商品" + id);
        v.setPrice(new BigDecimal("99.00"));
        v.setStatus(2);
        return v;
    }

    // ===== cache-aside：首次未命中加载并回填，二次命中不重复加载 =====
    @Test
    void detail_cacheAside_hitAfterMiss() {
        StringRedisTemplate redis = redis();
        ValueOperations<String, String> ops = redis.opsForValue();
        ProductCacheProperties props = new ProductCacheProperties();
        RedisProductReadCache cache = new RedisProductReadCache(redis, props);

        when(ops.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        // 第 1 次 get=miss(null)，第 2 次 get=hit(json)
        when(ops.get("retrade:product:detail:1")).thenReturn(null,
                "{\"id\":1,\"title\":\"商品1\",\"price\":99.00,\"status\":2}");

        var loader = mock(java.util.function.Supplier.class);
        when(loader.get()).thenReturn(sampleDetail(1L));

        ProductDetailVO first = cache.getDetail(1L, loader);
        ProductDetailVO second = cache.getDetail(1L, loader);

        assertNotNull(first);
        assertEquals(1L, second.getId());
        assertEquals("商品1", second.getTitle());
        verify(loader, times(1)).get(); // 仅未命中时加载一次
        verify(ops).set(eq("retrade:product:detail:1"), contains("\"id\":1"), any(Duration.class));
    }

    // ===== 防穿透：不存在/不可见商品缓存空标记，二次命中直接抛 NOT_FOUND 不查库 =====
    @Test
    void detail_penetration_nullMarker() {
        StringRedisTemplate redis = redis();
        ValueOperations<String, String> ops = redis.opsForValue();
        RedisProductReadCache cache = new RedisProductReadCache(redis, new ProductCacheProperties());

        when(ops.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        when(ops.get("retrade:product:detail:999")).thenReturn(null, "__NULL__");

        var loader = mock(java.util.function.Supplier.class);
        when(loader.get()).thenThrow(new BizException(ErrorCode.PRODUCT_NOT_FOUND));

        assertThrows(BizException.class, () -> cache.getDetail(999L, loader));
        // 二次命中空标记 → 仍抛 NOT_FOUND，且不再触发 loader
        BizException ex = assertThrows(BizException.class, () -> cache.getDetail(999L, loader));
        assertEquals(ErrorCode.PRODUCT_NOT_FOUND.getCode(), ex.getCode());
        verify(loader, times(1)).get();
        verify(ops).set(eq("retrade:product:detail:999"), eq("__NULL__"), any(Duration.class));
    }

    // ===== 降级：Redis 读异常时直接走 loader，缓存层不致命 =====
    @Test
    void detail_degrade_onRedisException() {
        StringRedisTemplate redis = redis();
        ValueOperations<String, String> ops = redis.opsForValue();
        RedisProductReadCache cache = new RedisProductReadCache(redis, new ProductCacheProperties());

        when(ops.get(anyString())).thenThrow(new RedisConnectionFailureException("redis down"));

        var loader = mock(java.util.function.Supplier.class);
        when(loader.get()).thenReturn(sampleDetail(2L));

        ProductDetailVO v = cache.getDetail(2L, loader);
        assertNotNull(v);
        assertEquals(2L, v.getId());
        verify(loader, times(1)).get(); // 降级后仍能返回数据
    }

    // ===== 防击穿：未抢到锁的实例短等后读缓存，不重复加载（singleflight） =====
    @Test
    void detail_breakdown_waiterReadsCache() {
        StringRedisTemplate redis = redis();
        ValueOperations<String, String> ops = redis.opsForValue();
        RedisProductReadCache cache = new RedisProductReadCache(redis, new ProductCacheProperties());

        // 抢锁失败 → 走等待路径
        when(ops.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);
        // 初次 miss(null)，等待轮询时命中 json
        when(ops.get("retrade:product:detail:3")).thenReturn(null,
                "{\"id\":3,\"title\":\"商品3\",\"price\":99.00,\"status\":2}");

        var loader = mock(java.util.function.Supplier.class);
        when(loader.get()).thenReturn(sampleDetail(3L));

        ProductDetailVO v = cache.getDetail(3L, loader);
        assertNotNull(v);
        assertEquals(3L, v.getId());
        verify(loader, never()).get(); // 等待者读缓存，不加载
    }

    // ===== 列表缓存：cache-aside + 版本号键 + PageVO 泛型往返不丢类型 =====
    @Test
    void list_cacheAside_roundTrip() {
        StringRedisTemplate redis = redis();
        ValueOperations<String, String> ops = redis.opsForValue();
        RedisProductReadCache cache = new RedisProductReadCache(redis, new ProductCacheProperties());

        // 列表键含目录版本号；首次 miss
        when(ops.get("retrade:product:catalog:version")).thenReturn(null);
        when(ops.get(startsWith("retrade:product:list:"))).thenReturn(null,
                "{\"list\":[{\"id\":10,\"title\":\"列表商品\"}],\"total\":1,\"page\":1,\"size\":20}");

        var loader = mock(java.util.function.Supplier.class);
        ProductListVO item = new ProductListVO();
        item.setId(10L);
        item.setTitle("列表商品");
        when(loader.get()).thenReturn(new PageVO<>(List.of(item), 1L, 1, 20));

        ProductQuery q = new ProductQuery();
        PageVO<ProductListVO> first = cache.getList(q, loader);
        PageVO<ProductListVO> second = cache.getList(q, loader);

        assertEquals(1L, second.getTotal());
        assertEquals(10L, second.getList().get(0).getId());
        assertEquals("列表商品", second.getList().get(0).getTitle());
        verify(loader, times(1)).get();
    }

    // ===== 写路径失效：bumpCatalogVersion 令列表版本号 +1 =====
    @Test
    void bumpCatalogVersion_increments() {
        StringRedisTemplate redis = redis();
        ValueOperations<String, String> ops = redis.opsForValue();
        RedisProductReadCache cache = new RedisProductReadCache(redis, new ProductCacheProperties());

        cache.bumpCatalogVersion();
        verify(ops).increment("retrade:product:catalog:version");
    }
}
