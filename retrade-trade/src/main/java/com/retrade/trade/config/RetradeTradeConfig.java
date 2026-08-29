package com.retrade.trade.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 闲转交易模块（retrade-trade）配置锚点。
 *
 * <p>本模块负责购物车、下单、订单状态机、确认收货打款、取消/超时释放、售后入口。
 * 跨模块调用约定：通过 {@code retrade-common} 中定义的接口（如 {@code PaymentApi}）注入
 * retrade-payment 的实现，避免 trade↔payment 的 Maven 循环依赖（详见 M2 步骤3/4 落地的接口）。</p>
 *
 * <p>{@code @EnableScheduling} 开启订单超时扫描（{@code OrderExpireScheduler}，BR3）。</p>
 */
@Configuration
@EnableScheduling
public class RetradeTradeConfig {
}
