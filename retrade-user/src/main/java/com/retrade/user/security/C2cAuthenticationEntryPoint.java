package com.retrade.user.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retrade.common.core.domain.Result;
import com.retrade.common.core.enums.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * C2C 链认证失败处理器：未携带/失效令牌时返回 401 + 统一 {@link Result}。
 *
 * <p>仅作用于 {@code /api/v1/**} 安全链；RuoYi 后台链仍用其自身的 {@code AuthenticationEntryPointImpl}。</p>
 */
@Component
public class C2cAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    public C2cAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), Result.error(ErrorCode.UNAUTHORIZED));
    }
}
