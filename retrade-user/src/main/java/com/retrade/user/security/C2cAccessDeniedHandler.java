package com.retrade.user.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retrade.common.core.domain.Result;
import com.retrade.common.core.enums.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * C2c 链权限不足处理器：已登录但无权限时返回 403 + 统一 {@link Result}。
 */
@Component
public class C2cAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public C2cAccessDeniedHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), Result.error(ErrorCode.FORBIDDEN));
    }
}
