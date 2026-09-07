package com.ruoyi.web.core.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * 显式提供 ObjectMapper Bean。
 *
 * <p>项目同时存在 com.fasterxml.jackson 与 tools.jackson 两套实现，Spring Boot
 * 自动配置在部分环境下无法正确暴露 com.fasterxml.jackson.databind.ObjectMapper，
 * 导致依赖该类型的组件（如 C2C 安全过滤器、ReviewService 等）启动失败。
 * 显式声明可确保上下文稳定。</p>
 */
@Configuration
public class JacksonConfig {

    @Bean
    @Primary
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}
