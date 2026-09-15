package com.retrade.user.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * 刷新令牌请求（《P0 接口契约》§3.3）。
 */
@Schema(description = "刷新令牌请求（《P0 接口契约》§3.3）")
public class RefreshRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** refreshToken */
    @Schema(description = "refreshToken")
    private String refreshToken;

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
