package com.retrade.user.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retrade.common.core.domain.Result;
import com.retrade.common.core.enums.ErrorCode;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * C2C 用户 JWT 校验过滤器（仅作用于 {@code /api/v1/**}）。
 *
 * <p>流程：
 * <ol>
 *   <li>非 {@code /api/v1/**} 请求直接放行（交给 RuoYi 后台链）；</li>
 *   <li>公开白名单（/api/v1/auth/register|login|refresh|logout）直接放行；</li>
 *   <li>其余请求取 {@code Authorization: Bearer <token>}，校验通过后把 memberId 注入
 *       {@code SecurityContext}（principal=Long memberId）与 {@code request.setAttribute("memberId", ...)}；
 *       校验失败则直接写 401 + 统一 {@link Result} JSON，不再放行。</li>
 * </ol>
 * 由 {@code RetradeUserSecurityConfig} 的 {@code @Order(1)} 安全链注册，与 RuoYi 后台登录共存。
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/refresh",
            "/api/v1/auth/logout",
            // 公开读接口：类目树（P0 契约 §4.10）
            "/api/v1/categories");

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    public JwtAuthFilter(JwtUtil jwtUtil, ObjectMapper objectMapper) {
        this.jwtUtil = jwtUtil;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!path.startsWith("/api/v1/")) {
            chain.doFilter(request, response);
            return;
        }
        if (PUBLIC_PATHS.contains(path)) {
            chain.doFilter(request, response);
            return;
        }

        String header = request.getHeader("Authorization");
        Long memberId = null;
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            try {
                memberId = jwtUtil.parseMemberId(token);
            } catch (JwtException e) {
                memberId = null;
            }
        }

        if (memberId == null) {
            writeUnauthorized(response);
            return;
        }

        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                memberId, null, AuthorityUtils.NO_AUTHORITIES);
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        request.setAttribute("memberId", memberId);

        chain.doFilter(request, response);
    }

    private void writeUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(),
                Result.error(ErrorCode.UNAUTHORIZED));
    }
}
