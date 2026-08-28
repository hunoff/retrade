package com.retrade.user.config;

import org.springframework.context.annotation.Configuration;

/**
 * 闲转用户模块（retrade-user）配置锚点。
 * 后续 Step 3 的 JWT 工具类、登录拦截器、Redis 限流等 Bean 将注册于此。
 * 仅作模块组件扫描锚点，运行期不会注册任何 Bean。
 */
@Configuration
public class RetradeUserConfig
{
}
