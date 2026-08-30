package com.retrade.message.config;

import com.retrade.message.security.MemberPrincipal;
import com.retrade.message.ws.JwtHandshakeInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.server.HandshakeHandler;
import org.springframework.web.socket.server.support.DefaultHandshakeHandler;

import java.security.Principal;
import java.util.Map;

/**
 * 私信 IM 实时通道配置（STOMP over WebSocket）。
 *
 * <ul>
 *   <li>端点 {@code /ws/im}（SockJS 兼容）；握手经 {@link JwtHandshakeInterceptor} 校验 JWT。</li>
 *   <li>服务端推送前缀 {@code /topic}；客户端发送应用前缀 {@code /app}。</li>
 *   <li>单 JVM 模块化单体：用内置 SimpleBroker（内存）做消息中继，不接 RabbitMQ relay（M3 类图的 MQ 留微服务化）。</li>
 * </ul>
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtHandshakeInterceptor jwtHandshakeInterceptor;

    public WebSocketConfig(JwtHandshakeInterceptor jwtHandshakeInterceptor) {
        this.jwtHandshakeInterceptor = jwtHandshakeInterceptor;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws/im")
                .setAllowedOriginPatterns("*")
                .addInterceptors(jwtHandshakeInterceptor)
                .setHandshakeHandler(handshakeHandler())
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }

    /** 把握手属性中的 memberId 绑定为 STOMP 会话 Principal，供 {@code @MessageMapping} 取用 */
    @Bean
    public HandshakeHandler handshakeHandler() {
        return new DefaultHandshakeHandler() {
            @Override
            protected Principal determineUser(org.springframework.http.server.ServerHttpRequest request,
                                             WebSocketHandler wsHandler,
                                             Map<String, Object> attributes) {
                Object id = attributes.get("memberId");
                if (id == null) {
                    return null;
                }
                return new MemberPrincipal((Long) id);
            }
        };
    }
}
