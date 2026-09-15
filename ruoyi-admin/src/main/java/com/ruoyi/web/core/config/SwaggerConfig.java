package com.ruoyi.web.core.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.ruoyi.common.config.RuoYiConfig;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * Swagger2的接口配置
 * 
 * @author ruoyi
 */
@Configuration
public class SwaggerConfig
{
    /** 系统基础配置 */
    @Autowired
    private RuoYiConfig ruoyiConfig;
    
    /**
     * 自定义的 OpenAPI 对象（覆盖 C2C {@code /api/v1/**} 全部接口）
     */
    @Bean
    public OpenAPI customOpenApi()
    {
        return new OpenAPI().components(new Components()
            // C2C 用 JWT Bearer：swagger-ui 的 Authorize 按钮填 accessToken 即可
            .addSecuritySchemes("bearerAuth", securityScheme()))
            .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
            .info(getApiInfo());
    }
    
    @Bean
    public SecurityScheme securityScheme()
    {
        return new SecurityScheme()
            .type(SecurityScheme.Type.HTTP)
            .scheme("bearer")
            .bearerFormat("JWT")
            .in(SecurityScheme.In.HEADER)
            .name("Authorization");
    }
    
    /**
     * 添加摘要信息
     */
    public Info getApiInfo()
    {
        return new Info()
            // 设置标题
            .title("闲转 Retrade · C2C 开放接口文档")
            // 描述
            .description("二手交易平台闲转（Retrade）C2C 端 API（前缀 /api/v1/**），涵盖用户、认证、商品、类目、"
                + "购物车、订单、支付、售后、评价、通知、私信会话、商品咨询、搜索、推荐与平台后台等模块。"
                + "除公开读接口外，其余端点需携带 Authorization: Bearer <accessToken>。")
            // 作者信息
            .contact(new Contact().name(ruoyiConfig.getName()))
            // 版本
            .version("版本号:" + ruoyiConfig.getVersion());
    }
}
