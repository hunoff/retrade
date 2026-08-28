package com.retrade.user.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * C2C 用户 JWT 配置（独立密钥，与 RuoYi 后台 token 互不干扰）。
 *
 * <p>绑定 {@code retrade.jwt.*}（见 application.yml）。</p>
 */
@Component
@ConfigurationProperties(prefix = "retrade.jwt")
public class JwtProperties {

    /** HS256 密钥原文，要求 ≥ 32 字节 */
    private String secret = "retrade-c2c-jwt-secret-2026-xiantrade-platform-9f3a7b2c";

    /** accessToken 有效期（分钟） */
    private long accessTtlMinutes = 120;

    /** refreshToken 有效期（天） */
    private long refreshTtlDays = 7;

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public long getAccessTtlMinutes() {
        return accessTtlMinutes;
    }

    public void setAccessTtlMinutes(long accessTtlMinutes) {
        this.accessTtlMinutes = accessTtlMinutes;
    }

    public long getRefreshTtlDays() {
        return refreshTtlDays;
    }

    public void setRefreshTtlDays(long refreshTtlDays) {
        this.refreshTtlDays = refreshTtlDays;
    }
}
