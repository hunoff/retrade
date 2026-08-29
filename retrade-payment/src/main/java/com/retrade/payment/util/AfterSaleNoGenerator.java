package com.retrade.payment.util;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 售后单号生成器（与时间序列组合，单 JVM 内唯一）。
 *
 * <p>格式：{@code AS} + 毫秒时间戳(13) + 4 位原子序列，总长 19，落在
 * after_sale.after_no VARCHAR(32) 内。</p>
 */
public final class AfterSaleNoGenerator {

    private static final AtomicInteger SEQ = new AtomicInteger(0);

    private AfterSaleNoGenerator() {
    }

    public static String next() {
        long ts = System.currentTimeMillis();
        int s = SEQ.incrementAndGet() & 0xFFFF;
        return "AS" + ts + String.format("%04d", s);
    }
}
