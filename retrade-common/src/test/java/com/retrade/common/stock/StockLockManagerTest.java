package com.retrade.common.stock;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * StockLockManager 单元测试：Redis 库存预占闸门的播种/覆盖/加锁/释放四态。
 * Lua 脚本结果由 mock 直接返回，验证返回值到布尔语义的映射正确。
 */
@ExtendWith(MockitoExtension.class)
class StockLockManagerTest {

    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOps;

    private StockLockManager manager;

    /** @Mock 注入晚于字段初始化器，必须在 @BeforeEach 里构造，否则注入的是 null */
    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        manager = new StockLockManager(redisTemplate);
    }

    @Test
    void ensureStockSeedsOnlyWhenAbsent() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString())).thenReturn(true);

        manager.ensureStock(5L, 10);

        verify(valueOps).setIfAbsent("retrade:stock:5", "10");
    }

    @Test
    void setStockOverridesMirror() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);

        manager.setStock(5L, 3);

        verify(valueOps).set(eq("retrade:stock:5"), eq("3"));
    }

    @Test
    void lockSucceedsWhenScriptReturnsOne() {
        stubLockScript(1L, "1");

        assertTrue(manager.lock(5L, 1, "NO1", 1800L));
    }

    @Test
    void lockFailsWhenAlreadyOccupied() {
        stubLockScript(-1L, "1");

        assertFalse(manager.lock(5L, 1, "NO1", 1800L));
    }

    @Test
    void lockFailsWhenStockInsufficient() {
        stubLockScript(-2L, "99");

        assertFalse(manager.lock(5L, 99, "NO1", 1800L));
    }

    @Test
    void lockFailsWhenRedisReturnsNull() {
        stubLockScript(null, "1");

        assertFalse(manager.lock(5L, 1, "NO1", 1800L));
    }

    /**
     * Lua 脚本结果直接由 mock 返回。varargs 需逐个 eq 匹配（{@code any()} 只匹配单个可变参数），
     * 顺带校验了传入脚本的 quantity / ttl 实参。
     */
    private void stubLockScript(Long scriptResult, String quantityArg) {
        when(redisTemplate.execute(ArgumentMatchers.<RedisScript<Long>>any(), anyList(),
                eq(quantityArg), eq("1800"))).thenReturn(scriptResult);
    }

    @Test
    void unlockSucceedsWhenScriptReturnsOne() {
        when(redisTemplate.execute(ArgumentMatchers.<RedisScript<Long>>any(), anyList())).thenReturn(1L);

        assertTrue(manager.unlock(5L, "NO1"));
    }

    @Test
    void unlockFailsWhenNoLockExists() {
        when(redisTemplate.execute(ArgumentMatchers.<RedisScript<Long>>any(), anyList())).thenReturn(0L);

        assertFalse(manager.unlock(5L, "NO1"));
    }
}
