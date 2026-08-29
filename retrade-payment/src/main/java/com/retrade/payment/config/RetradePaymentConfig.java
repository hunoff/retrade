package com.retrade.payment.config;

import org.springframework.context.annotation.Configuration;

/**
 * 闲转支付模块（retrade-payment）配置锚点。
 *
 * <p>本模块负责 PaymentGateway 适配层、沙箱担保托管、幂等回调、确认收货打款、退款。
 * 跨模块调用约定：通过 {@code retrade-common} 中定义的接口（如 {@code OrderApi}）注入
 * retrade-trade 的实现，避免 payment↔trade 的 Maven 循环依赖（详见 M2 步骤4/5 落地的接口）。</p>
 */
@Configuration
public class RetradePaymentConfig
{
}
