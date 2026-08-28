package com.retrade.user.service;

import com.retrade.user.dto.LoginRequest;
import com.retrade.user.dto.RefreshRequest;
import com.retrade.user.dto.RegisterRequest;
import com.retrade.user.dto.TokenResponse;

/**
 * C2C 认证业务接口（注册 / 登录 / 刷新）。
 */
public interface AuthService {

    TokenResponse register(RegisterRequest request);

    TokenResponse login(LoginRequest request);

    TokenResponse refresh(String refreshToken);
}
