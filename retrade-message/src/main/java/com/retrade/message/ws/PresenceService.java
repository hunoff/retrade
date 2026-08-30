package com.retrade.message.ws;

import com.retrade.message.security.MemberPrincipal;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.messaging.SessionConnectEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 在线状态簿（单 JVM 内 WebSocket 会话计数）。
 *
 * <p>连接事件 +1、断开 -1；归零移除以释放。供发送消息时判断是否「接收方在线」——
 * 在线则即时推送并标记已读，离线则保留未读待上线 {@code offline-pull} 补拉。</p>
 */
@Service
public class PresenceService {

    private final Map<Long, AtomicInteger> online = new ConcurrentHashMap<>();

    @EventListener(SessionConnectEvent.class)
    public void onConnect(SessionConnectEvent event) {
        Principal principal = event.getUser();
        if (principal instanceof MemberPrincipal mp) {
            online.computeIfAbsent(mp.getMemberId(), k -> new AtomicInteger(0)).incrementAndGet();
        }
    }

    @EventListener(SessionDisconnectEvent.class)
    public void onDisconnect(SessionDisconnectEvent event) {
        Principal principal = event.getUser();
        if (principal instanceof MemberPrincipal mp) {
            AtomicInteger count = online.get(mp.getMemberId());
            if (count != null && count.decrementAndGet() <= 0) {
                online.remove(mp.getMemberId());
            }
        }
    }

    public boolean isOnline(Long memberId) {
        AtomicInteger count = online.get(memberId);
        return count != null && count.get() > 0;
    }
}
