package com.retrade.search.config;

import org.springframework.context.annotation.Configuration;

/**
 * 闲转搜索模块（retrade-search）配置锚点。
 *
 * <p>本模块负责关键词搜索、多维筛选、排序、关键词高亮与规则版「猜你喜欢」推荐。
 * 跨模块调用约定：通过 {@code retrade-common} 中定义的接口（{@code ProductApi} / {@code UserApi}）注入
 * retrade-product / retrade-user 的实现，避免 search 与业务模块间的 Maven 循环依赖。</p>
 */
@Configuration
public class RetradeSearchConfig {
}
