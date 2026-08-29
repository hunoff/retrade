package com.retrade.payment.util;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 支付流水号生成器（与时间序列组合，单 JVM 内唯一）。
 *
 * <p>格式：{@code PY} + 毫秒时间戳(13) + 4 位原子序列，总长 19，落在 payment.payment_no VARCHAR(32) 内。</p>
 */
public final class PaymentNoGenerator {

    private static final AtomicInteger SEQ = new AtomicInteger(0);

    private PaymentNoGenerator() {
    }

    public static String next() {
        long ts = System.currentTimeMillis();
        int s = SEQ.incrementAndGet() & 0xFFFF;
        return "PY" + ts + String.format("%04d", s);
    }
}
