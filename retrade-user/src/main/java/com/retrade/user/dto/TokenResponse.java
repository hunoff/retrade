package com.retrade.user.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * 双令牌响应（《P0 接口契约》§3.1/3.2/3.3）。
 */
@Schema(description = "双令牌响应（《P0 接口契约》§3.1/3.2/3.3）")
public class TokenResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /** accessToken（Bearer 前缀由客户端拼装） */
    @Schema(description = "accessToken（Bearer 前缀由客户端拼装）")
    private String accessToken;

    /** refreshToken（仅用于 /auth/refresh） */
    @Schema(description = "refreshToken（仅用于 /auth/refresh）")
    private String refreshToken;

    /** 令牌类型，固定 Bearer */
    @Schema(description = "令牌类型，固定 Bearer")
    private String tokenType = "Bearer";

    /** accessToken 剩余有效期（秒） */
    @Schema(description = "accessToken 剩余有效期（秒）")
    private long expiresIn;

    public TokenResponse() {
    }

    public TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.tokenType = tokenType;
        this.expiresIn = expiresIn;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }

    public long getExpiresIn() {
        return expiresIn;
    }

    public void setExpiresIn(long expiresIn) {
        this.expiresIn = expiresIn;
    }
}
