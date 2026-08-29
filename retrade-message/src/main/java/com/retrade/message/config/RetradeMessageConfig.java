package com.retrade.message.config;

import org.springframework.context.annotation.Configuration;

/**
 * 闲转沟通模块（retrade-message）配置锚点。
 *
 * <p>本模块负责商品异步咨询（公开可溯）与基础实时私信 IM（WebSocket STOMP + 消息持久化 + 离线拉取）。
 * 跨模块调用约定：通过 {@code retrade-common} 中定义的接口（{@code ProductApi} / {@code UserApi}）注入
 * retrade-product / retrade-user 的实现，避免 message 与业务模块间的 Maven 循环依赖。</p>
 */
@Configuration
public class RetradeMessageConfig {
}
