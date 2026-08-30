package com.retrade.message.ws;

import com.retrade.common.security.JwtUtil;
import com.retrade.message.security.MemberPrincipal;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * WebSocket 握手 JWT 校验拦截器（STOMP 连接前）。
 *
 * <p>从 {@code ?token=} 查询参数或 {@code Authorization: Bearer} 头取令牌，用共享 {@link JwtUtil} 解析 memberId；
 * 解析失败（缺令牌 / 签名错 / 过期）→ 返回 false 拒绝握手。解析成功把 memberId 写入握手属性，
 * 由 {@code WebSocketConfig#handshakeHandler()} 的 {@code determineUser} 绑定为 STOMP 会话 Principal。</p>
 */
@Component
public class JwtHandshakeInterceptor implements HandshakeInterceptor {

    private final JwtUtil jwtUtil;

    public JwtHandshakeInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                  WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String token = null;
        if (request instanceof ServletServerHttpRequest servletRequest) {
            String param = servletRequest.getServletRequest().getParameter("token");
            if (param != null && !param.isEmpty()) {
                token = param;
            }
        }
        if (token == null) {
            String auth = request.getHeaders().getFirst("Authorization");
            if (auth != null && auth.startsWith("Bearer ")) {
                token = auth.substring(7);
            }
        }
        if (token == null) {
            return false;
        }
        try {
            Long memberId = jwtUtil.parseMemberId(token);
            if (memberId == null) {
                return false;
            }
            attributes.put("memberId", memberId);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, @Nullable Exception exception) {
        // 无需处理
    }
}
