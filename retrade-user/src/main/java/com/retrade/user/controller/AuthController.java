package com.retrade.user.controller;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.retrade.common.core.domain.Result;
import com.retrade.user.dto.LoginRequest;
import com.retrade.user.dto.RefreshRequest;
import com.retrade.user.dto.RegisterRequest;
import com.retrade.user.dto.TokenResponse;
import com.retrade.user.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * C2C 认证接口（《P0 接口契约》§3）。
 *
 * <p>路径前缀 {@code /api/v1/auth}，公开白名单见 {@code RetradeUserSecurityConfig}。</p>
 */
@Tag(name = "认证 Auth", description = "C2C 登录注册与令牌管理接口")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public Result<TokenResponse> register(@Valid @RequestBody RegisterRequest request) {
        return Result.success(authService.register(request));
    }

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public Result<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.success(authService.login(request));
    }

    @PostMapping("/refresh")
    public Result<TokenResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return Result.success(authService.refresh(request.getRefreshToken()));
    }

    @Operation(summary = "用户登出")
    @PostMapping("/logout")
    public Result<Void> logout() {
        // 无状态 JWT：服务端不持有会话，客户端丢弃令牌即可；预留后续黑名单扩展点
        return Result.success();
    }
}
