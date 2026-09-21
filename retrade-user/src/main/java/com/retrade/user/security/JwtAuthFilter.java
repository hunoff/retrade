package com.retrade.user.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retrade.common.security.JwtUtil;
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
import java.util.regex.Pattern;

/**
 * C2C 用户 JWT 校验过滤器（仅作用于 {@code /api/v1/**}）。
 *
 * <p>流程：
 * <ol>
 *   <li>非 {@code /api/v1/**} 请求直接放行（交给 RuoYi 后台链）；</li>
 *   <li>公开白名单：{@link #PUBLIC_PATHS}（路径全匹配）+ {@link #PUBLIC_GET_PATTERNS}
 *       （GET + 路径模式，支持 {@code {var}} 单段匹配）；</li>
 *   <li>其余请求取 {@code Authorization: Bearer <token>}，校验通过后把 memberId 注入
 *       {@code SecurityContext}（principal=Long memberId）与 {@code request.setAttribute("memberId", ...)}；
 *       校验失败则直接写 401 + 统一 {@link Result} JSON，不再放行。</li>
 * </ol>
 * 由 {@code RetradeUserSecurityConfig} 的 {@code @Order(1)} 安全链注册，与 RuoYi 后台登录共存。
 *
 * <p>公开读接口必须同时限定方法（GET），否则 {@code POST /products} 这类写操作也会被放行。</p>
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    /** 公开路径（全匹配，不限方法：认证端点与类目树均为只读语义的 POST/GET） */
    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/refresh",
            "/api/v1/auth/logout",
            // 公开读接口：类目树（P0 契约 §4.10）
            "/api/v1/categories");

    /**
     * 公开读接口（GET + 路径模式）。{@code {xxx}} 匹配单个路径段。
     * 商品列表/详情/推荐、某卖家在售、商品咨询列表 —— P0 契约 §4.1 / §4.2 / §4.8 / §4.9 / §4.6。
     */
    private static final List<Pattern> PUBLIC_GET_PATTERNS =
            List.of("/api/v1/search",
                    "/api/v1/products",
                    "/api/v1/products/{id}",
                    "/api/v1/products/{id}/related",
                    "/api/v1/products/{id}/inquiries",
                    "/api/v1/users/{sellerId}/products")
                    .stream()
                    .map(JwtAuthFilter::compile)
                    .toList();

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
        if (isPublicGet(request, path)) {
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

    /** 公开读接口：限定 GET 方法 + 路径模式匹配 */
    private boolean isPublicGet(HttpServletRequest request, String path) {
        if (!"GET".equalsIgnoreCase(request.getMethod())) {
            return false;
        }
        for (Pattern pattern : PUBLIC_GET_PATTERNS) {
            if (pattern.matcher(path).matches()) {
                return true;
            }
        }
        return false;
    }

    /** 把 {@code {var}} 占位符编译成正则；数值型 ID（{id}/{sellerId}）严格匹配数字，
     *  其余按单段字面量处理。这样 /api/v1/products/{id} 只匹配数字 ID，
     *  不会误把字面子路径 /api/v1/products/mine（「我的商品」，必须登录）判成公开接口。 */
    private static Pattern compile(String pattern) {
        StringBuilder regex = new StringBuilder("^");
        int i = 0;
        while (i < pattern.length()) {
            char c = pattern.charAt(i);
            if (c == '{') {
                int end = pattern.indexOf('}', i);
                String name = end < 0 ? "" : pattern.substring(i + 1, end);
                // 数值型路径变量（商品/卖家 ID）必须匹配 \d+，避免 /products/mine 被误判为公开（安全漏洞：未登录可读「我的商品」）。
                if ("id".equals(name) || "sellerId".equals(name)) {
                    regex.append("\\d+");
                } else {
                    regex.append("[^/]+");
                }
                i = end < 0 ? pattern.length() : end + 1;
            } else {
                regex.append(c);
                i++;
            }
        }
        return Pattern.compile(regex.append('$').toString());
    }
}
