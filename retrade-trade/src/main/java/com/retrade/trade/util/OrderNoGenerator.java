package com.retrade.trade.util;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 业务订单号生成器（单 JVM 内唯一，时间+序列）。
 *
 * <p>格式：{@code RT} + 毫秒时间戳(13) + 4 位原子序列，落在 {@code orders.order_no VARCHAR(32)} 内。
 * 分布式多实例场景应改用雪花算法或号段模式，本期单体足够。</p>
 */
public final class OrderNoGenerator {

    private static final AtomicInteger SEQ = new AtomicInteger(0);

    private OrderNoGenerator() {
    }

    public static String next() {
        long ts = System.currentTimeMillis();
        int s = SEQ.incrementAndGet() & 0xFFFF;
        return "RT" + ts + String.format("%04d", s);
    }
}
