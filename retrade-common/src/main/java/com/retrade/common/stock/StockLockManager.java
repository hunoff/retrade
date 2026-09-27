package com.retrade.common.stock;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 库存锁定管理器（跨模块复用，置于 retrade-common）。
 *
 * <p>基于 Redis 实现下单时的库存预占与超时释放：
 * <ul>
 *   <li>{@link #lock} 使用 Lua 脚本原子地「扣减库存 + 打占用锁」，避免超卖；</li>
 *   <li>占用锁带 TTL（默认 30 分钟），未支付订单由超时任务调用 {@link #unlock} 释放；</li>
 *   <li>对应业务规则 BR2（30 分钟超时释放）与 BR4（商品发布/库存约束）。</li>
 * </ul>
 * 真实库存数量以数据库为准，Redis 仅作高并发预占与防超卖闸门。</p>
 */
@Component
public class StockLockManager {

    private static final String STOCK_KEY = "retrade:stock:%s";        // %s = skuId
    private static final String LOCK_KEY = "retrade:stocklock:%s:%s";  // %s = skuId, orderId

    /** 返回值：1=成功，-1=已占用，-2=库存不足 */
    private static final DefaultRedisScript<Long> DEDUCT_LUA = new DefaultRedisScript<>(
            "if redis.call('exists', KEYS[2]) == 1 then return -1 end "
                    + "local stock = tonumber(redis.call('get', KEYS[1])) "
                    + "if stock == nil or stock < tonumber(ARGV[1]) then return -2 end "
                    + "redis.call('decrby', KEYS[1], ARGV[1]) "
                    + "redis.call('set', KEYS[2], ARGV[1], 'EX', ARGV[2]) "
                    + "return 1",
            Long.class);

    /** 返回值：1=成功释放，0=无锁可释放 */
    private static final DefaultRedisScript<Long> RELEASE_LUA = new DefaultRedisScript<>(
            "if redis.call('exists', KEYS[2]) == 0 then return 0 end "
                    + "local locked = tonumber(redis.call('get', KEYS[2])) "
                    + "redis.call('incrby', KEYS[1], locked) "
                    + "redis.call('del', KEYS[2]) "
                    + "return 1",
            Long.class);

    private final StringRedisTemplate redisTemplate;

    public StockLockManager(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 播种 Redis 库存镜像（仅当 key 不存在时），避免 {@link #lock} 因 stock=nil 永远返回「库存不足」。
     *
     * <p>真实库存以数据库为准，Redis 镜像只是高并发预占闸门；下单前用 DB 当前库存刷新一次即可。
     * 使用 {@code setIfAbsent} 保证并发下只播种一次，不覆盖已被其他订单扣减后的值。</p>
     *
     * @param skuId 商品/库存单元 id（本期即 product.id）
     * @param stock 数据库当前可用库存
     */
    public void ensureStock(Long skuId, int stock) {
        String stockKey = String.format(STOCK_KEY, skuId);
        redisTemplate.opsForValue().setIfAbsent(stockKey, String.valueOf(stock));
    }

    /**
     * 覆盖式刷新 Redis 库存镜像（取消 / 超时释放 / 退款归还库存后调用）。
     *
     * <p>与 {@link #ensureStock} 的 {@code setIfAbsent} 不同，本方法无条件覆盖现有镜像，
     * 使镜像与数据库在归还库存后重新对齐，避免预占闸门长期读到陈旧（偏高）值。
     * 真实库存仍以数据库为准，本方法仅刷新高并发预占闸门。</p>
     *
     * @param skuId 商品/库存单元 id（本期即 product.id）
     * @param stock 数据库当前可用库存
     */
    public void setStock(Long skuId, int stock) {
        String stockKey = String.format(STOCK_KEY, skuId);
        redisTemplate.opsForValue().set(stockKey, String.valueOf(stock));
    }

    /**
     * 锁定库存（下单时调用）。
     *
     * @return true=锁定成功；false=已占用或库存不足
     */
    public boolean lock(Long skuId, int quantity, String orderId, long ttlSeconds) {
        String stockKey = String.format(STOCK_KEY, skuId);
        String lockKey = String.format(LOCK_KEY, skuId, orderId);
        Long r = redisTemplate.execute(DEDUCT_LUA, List.of(stockKey, lockKey),
                String.valueOf(quantity), String.valueOf(ttlSeconds));
        return Long.valueOf(1).equals(r);
    }

    /**
     * 释放库存（取消 / 超时 / 退款时调用）。
     *
     * <p>对应「占用被取消」语义：把预占的库存加回闸门（{@code incrby STOCK_KEY}），
     * 并删除占用标记。仅当库存确实要归还时使用（下单失败回滚、取消、超时、退款）。</p>
     *
     * @return true=释放成功
     */
    public boolean unlock(Long skuId, String orderId) {
        String stockKey = String.format(STOCK_KEY, skuId);
        String lockKey = String.format(LOCK_KEY, skuId, orderId);
        Long r = redisTemplate.execute(RELEASE_LUA, List.of(stockKey, lockKey));
        return Long.valueOf(1).equals(r);
    }

    /**
     * 仅清理占用标记（下单成功、库存已真实扣减后调用）。
     *
     * <p>与 {@link #unlock} 的区别：本方法<b>不</b>把库存加回闸门（库存已通过 DB 条件扣减真实占用，
     * 闸门 {@code STOCK_KEY} 应保持扣减后的值以反映真实可用库存），只删除本订单的占用标记
     * {@code LOCK_KEY}（其 TTL 也会在窗口结束后自动过期）。这样多次成功下单后 Redis 闸门不会越漂越高。</p>
     *
     * @return true=占用标记存在并已删除
     */
    public boolean releaseLock(Long skuId, String orderId) {
        String lockKey = String.format(LOCK_KEY, skuId, orderId);
        return Boolean.TRUE.equals(redisTemplate.delete(lockKey));
    }
}
