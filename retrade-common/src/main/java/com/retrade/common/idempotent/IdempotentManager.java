package com.retrade.common.idempotent;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 客户端幂等管理器（跨模块复用，置于 retrade-common）。
 *
 * <p>用于支付/下单等写操作防重复提交：调用方在请求中携带 {@code idempotentKey}，
 * 首次提交成功占用锁，重复提交（同一 key 在 TTL 内）直接拒绝。
 * 对应业务规则 BR7（资金幂等）。</p>
 */
@Component
public class IdempotentManager {

    private static final String KEY_PREFIX = "retrade:idem:";

    private final StringRedisTemplate redisTemplate;

    public IdempotentManager(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 尝试获取幂等锁。
     *
     * @param idempotentKey 业务幂等键（如 orderId + userId 的哈希）
     * @param ttlSeconds    锁存活时间（秒），过期自动释放
     * @return true=首次获取成功；false=该 key 已存在（重复提交）
     */
    public boolean tryAcquire(String idempotentKey, long ttlSeconds) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            throw new IllegalArgumentException("idempotentKey must not be blank");
        }
        Boolean ok = redisTemplate.opsForValue()
                .setIfAbsent(KEY_PREFIX + idempotentKey, "1", ttlSeconds, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(ok);
    }

    /**
     * 主动释放幂等锁（如业务已确认完成）。
     */
    public boolean release(String idempotentKey) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return false;
        }
        return Boolean.TRUE.equals(redisTemplate.delete(KEY_PREFIX + idempotentKey));
    }
}
