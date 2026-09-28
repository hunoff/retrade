package com.retrade.product.cache;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import com.retrade.common.core.domain.PageVO;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.product.config.ProductCacheProperties;
import com.retrade.product.dto.ProductDetailVO;
import com.retrade.product.dto.ProductListVO;
import com.retrade.product.dto.ProductQuery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * 基于 Redis 的商品读链路缓存（{@code @Profile("!test")} 生效）。
 *
 * <h3>三大防护</h3>
 * <ul>
 *   <li><b>防击穿（breakdown）</b>：详情未命中时以 {@code SET NX PX} 抢分布式锁，抢到的实例负责加载并回填；
 *       未抢到的实例短等（最多 {@link #BREAKDOWN_WAIT_MS}）后直接读缓存，避免同一热点 key 的并发请求同时戳穿到 DB。
 *       注意：这里用「等待」而非「失败」语义——与 {@code DistributedLockManager} 的「抢不到即抛 CONFLICT 失败」
 *       （适用于防重复提交）不同，读路径不能因并发未命中而 500。</li>
 *   <li><b>防穿透（penetration）</b>：不存在/不可见的商品（loader 抛 NOT_FOUND/FORBIDDEN）缓存短 TTL 空标记，
 *       使恶意随机 id 不再每次打到 DB。</li>
 *   <li><b>防雪崩（avalanche）</b>：TTL = 基准 + 随机抖动，避免大量 key 同时过期引发集中回源。</li>
 * </ul>
 *
 * <h3>降级</h3>
 * 任意 Redis 访问抛 {@link DataAccessException} 时自动降级为直接查库（{@code loader.get()}），
 * 缓存层不致命；写路径的失效/版本 bump 在 Redis 异常时仅打日志、不抛错。
 */
@Service
@Profile("!test")
public class RedisProductReadCache implements ProductReadCache {

    private static final Logger log = LoggerFactory.getLogger(RedisProductReadCache.class);

    private static final String DETAIL = "retrade:product:detail:";
    private static final String RELATED = "retrade:product:related:";
    private static final String LIST = "retrade:product:list:";
    private static final String CATALOG_VERSION = "retrade:product:catalog:version";
    private static final String LOCK_PREFIX = "retrade:lock:product:detail:";
    /** 防击穿等待上限（毫秒），持有锁实例填好缓存后其他实例读缓存返回 */
    private static final int BREAKDOWN_WAIT_MS = 200;
    private static final int BREAKDOWN_POLL_MS = 20;
    /** 空标记：命中即视为商品不存在/不可见 */
    private static final String NULL_MARK = "__NULL__";

    private final StringRedisTemplate redis;
    private final ProductCacheProperties props;

    public RedisProductReadCache(StringRedisTemplate redis, ProductCacheProperties props) {
        this.redis = redis;
        this.props = props;
    }

    @Override
    public ProductDetailVO getDetail(Long id, Supplier<ProductDetailVO> loader) {
        if (!props.isDetailEnabled()) {
            return loader.get();
        }
        String key = DETAIL + id;
        try {
            String hit = redis.opsForValue().get(key);
            if (hit != null) {
                return resolveNull(hit);
            }
            return loadWithBreakdown(key, id, loader);
        } catch (DataAccessException e) {
            log.warn("[cache] product detail degraded to db, id={}, cause={}", id, e.getMessage());
            return loader.get();
        }
    }

    /** 防击穿：抢锁者加载回填，未抢到者短等后读缓存，极端兜底自己加载（幂等） */
    private ProductDetailVO loadWithBreakdown(String key, Long id, Supplier<ProductDetailVO> loader) {
        String lockKey = LOCK_PREFIX + id;
        Boolean locked = redis.opsForValue().setIfAbsent(lockKey, "1", Duration.ofSeconds(props.getLockLeaseSeconds()));
        if (Boolean.TRUE.equals(locked)) {
            try {
                return doLoadAndCache(key, loader);
            } finally {
                redis.delete(lockKey);
            }
        }
        long deadline = System.nanoTime() + (long) BREAKDOWN_WAIT_MS * 1_000_000L;
        while (System.nanoTime() < deadline) {
            try {
                Thread.sleep(BREAKDOWN_POLL_MS);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                break;
            }
            try {
                String filled = redis.opsForValue().get(key);
                if (filled != null) {
                    return resolveNull(filled);
                }
            } catch (DataAccessException ignore) {
                break;
            }
        }
        // 极端兜底：仍为空，自己加载（多实例写同一值无害）
        return doLoadAndCache(key, loader);
    }

    private ProductDetailVO doLoadAndCache(String key, Supplier<ProductDetailVO> loader) {
        try {
            ProductDetailVO v = loader.get();
            int jitter = ThreadLocalRandom.current().nextInt(props.getDetailJitterSeconds() + 1);
            redis.opsForValue().set(key, JSON.toJSONString(v),
                    Duration.ofSeconds(props.getDetailTtlSeconds() + jitter));
            return v;
        } catch (BizException e) {
            // 防穿透：不存在/不可见的商品缓存短 TTL 空标记
            if (ErrorCode.PRODUCT_NOT_FOUND.getCode().equals(e.getCode())
                    || ErrorCode.PRODUCT_FORBIDDEN.getCode().equals(e.getCode())) {
                redis.opsForValue().set(key, NULL_MARK, Duration.ofSeconds(props.getNullTtlSeconds()));
            }
            throw e;
        }
    }

    private ProductDetailVO resolveNull(String hit) {
        if (NULL_MARK.equals(hit)) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        return JSON.parseObject(hit, ProductDetailVO.class);
    }

    @Override
    public void evictDetail(Long id) {
        if (!props.isDetailEnabled()) {
            return;
        }
        try {
            redis.delete(DETAIL + id);
        } catch (DataAccessException e) {
            log.warn("[cache] evict detail failed, id={}", id);
        }
    }

    @Override
    public List<ProductListVO> getRelated(Long id, Supplier<List<ProductListVO>> loader) {
        if (!props.isRelatedEnabled()) {
            return loader.get();
        }
        String key = RELATED + id;
        try {
            String hit = redis.opsForValue().get(key);
            if (hit != null) {
                return JSON.parseArray(hit, ProductListVO.class);
            }
            List<ProductListVO> v = loader.get();
            int jitter = ThreadLocalRandom.current().nextInt(props.getRelatedJitterSeconds() + 1);
            redis.opsForValue().set(key, JSON.toJSONString(v),
                    Duration.ofSeconds(props.getRelatedTtlSeconds() + jitter));
            return v;
        } catch (DataAccessException e) {
            log.warn("[cache] related degraded to db, id={}", id);
            return loader.get();
        }
    }

    @Override
    public void evictRelated(Long id) {
        if (!props.isRelatedEnabled()) {
            return;
        }
        try {
            redis.delete(RELATED + id);
        } catch (DataAccessException e) {
            log.warn("[cache] evict related failed, id={}", id);
        }
    }

    @Override
    public PageVO<ProductListVO> getList(ProductQuery q, Supplier<PageVO<ProductListVO>> loader) {
        if (!props.isListEnabled()) {
            return loader.get();
        }
        try {
            String version = redis.opsForValue().get(CATALOG_VERSION);
            String key = LIST + (version == null ? "0" : version) + ":" + listDigest(q);
            String hit = redis.opsForValue().get(key);
            if (hit != null) {
                return JSON.parseObject(hit, new TypeReference<PageVO<ProductListVO>>() {});
            }
            PageVO<ProductListVO> v = loader.get();
            int jitter = ThreadLocalRandom.current().nextInt(props.getListJitterSeconds() + 1);
            redis.opsForValue().set(key, JSON.toJSONString(v),
                    Duration.ofSeconds(props.getListTtlSeconds() + jitter));
            return v;
        } catch (DataAccessException e) {
            log.warn("[cache] product list degraded to db, query={}", q);
            return loader.get();
        }
    }

    @Override
    public void bumpCatalogVersion() {
        if (!props.isListEnabled()) {
            return;
        }
        try {
            redis.opsForValue().increment(CATALOG_VERSION);
        } catch (DataAccessException e) {
            log.warn("[cache] bump catalog version failed");
        }
    }

    /** 列表缓存键：目录版本号 + 查询条件摘要（与 normalizeQuery 后的字段一致） */
    private String listDigest(ProductQuery q) {
        return String.join("|",
                str(q.getCategoryId()), str(q.getKeyword()), str(q.getMinPrice()),
                str(q.getMaxPrice()), str(q.getConditionLevel()), str(q.getSellerId()),
                str(q.getSort()), str(q.getStatus()), str(q.getPage()), str(q.getSize()));
    }

    private static String str(Object o) {
        return o == null ? "" : o.toString();
    }
}
