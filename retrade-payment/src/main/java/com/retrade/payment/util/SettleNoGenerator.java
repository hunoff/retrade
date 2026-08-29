package com.retrade.payment.util;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 结算流水号生成器（与时间序列组合，单 JVM 内唯一）。
 *
 * <p>格式：{@code ST} + 毫秒时间戳(13) + 4 位原子序列，总长 19，落在
 * wallet_transactions.ref_no VARCHAR(32) 内（SETTLE 类型）。</p>
 */
public final class SettleNoGenerator {

    private static final AtomicInteger SEQ = new AtomicInteger(0);

    private SettleNoGenerator() {
    }

    public static String next() {
        long ts = System.currentTimeMillis();
        int s = SEQ.incrementAndGet() & 0xFFFF;
        return "ST" + ts + String.format("%04d", s);
    }
}
