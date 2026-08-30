package com.retrade.common.idempotent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * IdempotentManager 单元测试（BR7）：验证首次获取成功、重复获取失败、空键拒绝、释放。
 */
@ExtendWith(MockitoExtension.class)
class IdempotentManagerTest {

    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOps;

    @Test
    void firstAcquireSucceeds() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), anyLong(), org.mockito.ArgumentMatchers.any(TimeUnit.class)))
                .thenReturn(true);

        IdempotentManager manager = new IdempotentManager(redisTemplate);
        assertTrue(manager.tryAcquire("order-1-buyer-1", 3600));
    }

    @Test
    void duplicateAcquireFails() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), anyLong(), org.mockito.ArgumentMatchers.any(TimeUnit.class)))
                .thenReturn(false);

        IdempotentManager manager = new IdempotentManager(redisTemplate);
        assertFalse(manager.tryAcquire("order-1-buyer-1", 3600));
    }

    @Test
    void blankKeyRejected() {
        IdempotentManager manager = new IdempotentManager(redisTemplate);
        assertThrows(IllegalArgumentException.class, () -> manager.tryAcquire("  ", 3600));
    }

    @Test
    void releaseDelegatesToRedisDelete() {
        when(redisTemplate.delete(anyString())).thenReturn(true);

        IdempotentManager manager = new IdempotentManager(redisTemplate);
        assertTrue(manager.release("order-1-buyer-1"));
    }
}
