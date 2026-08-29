package com.retrade.payment.util;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 退款流水号生成器（与时间序列组合，单 JVM 内唯一）。
 *
 * <p>格式：{@code RF} + 毫秒时间戳(13) + 4 位原子序列，总长 19，落在
 * payment_refund.refund_no VARCHAR(32) 内。</p>
 */
public final class RefundNoGenerator {

    private static final AtomicInteger SEQ = new AtomicInteger(0);

    private RefundNoGenerator() {
    }

    public static String next() {
        long ts = System.currentTimeMillis();
        int s = SEQ.incrementAndGet() & 0xFFFF;
        return "RF" + ts + String.format("%04d", s);
    }
}
