package com.retrade.product.config;

import org.springframework.context.annotation.Configuration;

/**
 * 闲转商品模块（retrade-product）配置锚点。
 * 后续 Step 6 的 MinioClient Bean、商品状态机、Redis 计数等将注册于此。
 * 仅作模块组件扫描锚点，运行期不会注册任何 Bean。
 */
@Configuration
public class RetradeProductConfig
{
}
