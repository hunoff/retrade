package com.retrade.common.lock;

import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * 分布式锁管理器（企业级第一关 · 分布式锁）。
 *
 * <p>基于现有 Redis（{@link StringRedisTemplate}）实现跨实例互斥，解决模块化单体在多实例部署时
 * 资金路径（支付 / 结算 / 退款）的并发重复执行问题：
 * <ul>
 *   <li>获取：{@code SET key token NX PX lease}，获取不到立即失败（不阻塞，避免双写/双通知）；</li>
 *   <li>看门狗：持锁期间定时 {code PEXPIRE} 续期，避免业务耗时超过 lease 时锁提前过期被他人抢占；</li>
 *   <li>释放：Lua 脚本「仅当 token 匹配才 DEL」，防止误删他人锁。</li>
 * </ul>
 * 说明：单 Redis 节点即「Redis 分布式锁（非 Redlock 多节点）」，足以覆盖本项目的多实例反超卖 /
 * 反重复结算场景；如需更强容错可升级为 Redisson RedLock。DB 层仍以条件 UPDATE + 唯一约束作为最终防线。</p>
 */
@Component
public class DistributedLockManager {

    private static final String LOCK_PREFIX = "retrade:lock:";

    /** 仅持有者方可释放锁（token 匹配才 DEL） */
    private static final DefaultRedisScript<Long> RELEASE_LUA = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    /** 看门狗续期（仅持有者才 PEXPIRE） */
    private static final DefaultRedisScript<Long> RENEW_LUA = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('pexpire', KEYS[1], ARGV[2]) else return 0 end",
            Long.class);

    private final StringRedisTemplate redisTemplate;
    private final ScheduledExecutorService watchdog = Executors.newScheduledThreadPool(2, r -> {
        Thread t = new Thread(r, "retrade-lock-watchdog");
        t.setDaemon(true);
        return t;
    });

    public DistributedLockManager(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 在分布式锁保护下执行动作（有返回值）。
     *
     * @param key         业务锁键（如 paymentNo / orderId），内部自动加前缀
     * @param leaseSeconds 锁租期（秒）；业务正常应在租期内完成，否则看门狗续期
     * @param action       受保护的业务动作
     * @param <T>          返回值类型
     * @return 动作返回值
     * @throws BizException 锁被其他实例/线程持有（{@code ErrorCode.CONFLICT}）
     */
    public <T> T runWithLock(String key, int leaseSeconds, Supplier<T> action) {
        String lockKey = LOCK_PREFIX + key;
        String token = UUID.randomUUID().toString();
        // SET NX PX：原子获取锁，失败立即返回（不阻塞重试）
        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(lockKey, token, java.time.Duration.ofSeconds(leaseSeconds));
        if (Boolean.FALSE.equals(acquired)) {
            throw new BizException(ErrorCode.CONFLICT, "操作正在处理中，请勿重复提交");
        }
        // 看门狗：每 lease/3 秒续期一次，防止业务未结束锁已过期
        long renewMs = Math.max(1_000L, leaseSeconds * 1000L / 3L);
        java.util.concurrent.ScheduledFuture<?> future = watchdog.scheduleAtFixedRate(() ->
                redisTemplate.execute(RENEW_LUA, List.of(lockKey), token, String.valueOf(leaseSeconds * 1000L)),
                renewMs, renewMs, TimeUnit.MILLISECONDS);
        try {
            return action.get();
        } finally {
            future.cancel(true);
            redisTemplate.execute(RELEASE_LUA, Collections.singletonList(lockKey), token);
        }
    }

    /** 在分布式锁保护下执行动作（无返回值）。 */
    public void runWithLock(String key, int leaseSeconds, Runnable action) {
        runWithLock(key, leaseSeconds, () -> {
            action.run();
            return null;
        });
    }
}
