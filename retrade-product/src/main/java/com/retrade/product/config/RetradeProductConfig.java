package com.retrade.product.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 闲转商品模块（retrade-product）配置锚点。
 *
 * <p>文件存储（MinIO）的 {@code MinioClient} 由 retrade-common 的 {@code MinioConfig} 注册；
 * 这里只装配本模块自己的业务开关。</p>
 */
@Configuration
@EnableConfigurationProperties({ProductProperties.class, ProductCacheProperties.class})
public class RetradeProductConfig
{
}
