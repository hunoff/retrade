package com.retrade.user.config;

import com.retrade.user.security.C2cAccessDeniedHandler;
import com.retrade.user.security.C2cAuthenticationEntryPoint;
import com.retrade.user.security.JwtAuthFilter;
import com.retrade.common.security.JwtUtil;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;

/**
 * C2C（闲转卖家/买家）安全链，独立于 RuoYi 后台登录链。
 *
 * <p>通过 {@code @Order(1)} 让本链优先匹配 {@code /api/v1/**}；RuoYi 原有 {@code filterChain}
 * （无 @Order，默认最低优先级）作为兜底处理后台管理请求。两者互不干扰。</p>
 */
@Configuration
@Order(1)
public class RetradeUserSecurityConfig {

    private static final String[] PUBLIC_MATCHERS = {
            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/refresh",
            "/api/v1/auth/logout"
    };

    @Bean
    @Order(1)
    public SecurityFilterChain c2cFilterChain(HttpSecurity http,
                                              JwtUtil jwtUtil,
                                              ObjectMapper objectMapper,
                                              C2cAuthenticationEntryPoint entryPoint,
                                              C2cAccessDeniedHandler accessDeniedHandler) throws Exception {
        JwtAuthFilter jwtAuthFilter = new JwtAuthFilter(jwtUtil, objectMapper);
        http
            .securityMatcher("/api/v1/**", "/ws/im/**",
                "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html",
                "/swagger-resources/**", "/webjars/**")
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(c2cCorsConfigurationSource()))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(PUBLIC_MATCHERS).permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/products/*/inquiries").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/search").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/users/*/reviews").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/products/*/reviews").permitAll()
                // 公开读：类目树 + 商品浏览（与 JwtAuthFilter.PUBLIC_PATHS / PUBLIC_GET_PATTERNS 对齐）
                .requestMatchers(HttpMethod.GET, "/api/v1/categories").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/products").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/products/{id}").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/products/{id}/related").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/users/{sellerId}/products").permitAll()
                .requestMatchers("/ws/im/**").permitAll()
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**",
                    "/v3/api-docs/**", "/swagger-resources/**", "/webjars/**").permitAll()
                .anyRequest().authenticated())
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(entryPoint)
                .accessDeniedHandler(accessDeniedHandler));
        return http.build();
    }

    /** C2C 跨域配置（前端 localhost:80 → 后端 localhost:8080） */
    private CorsConfigurationSource c2cCorsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/v1/**", config);
        return source;
    }
}
