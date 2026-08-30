package com.retrade.notify.service;

import com.retrade.common.api.dto.NotificationVO;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

/**
 * 通知实时推送（M4 步骤4）。
 *
 * <p>复用 retrade-message 的 WebSocket 通道：客户端连接同一 {@code /ws/im}（SockJS + JWT 握手），
 * 订阅 {@code /topic/notifications/{memberId}} 即可收到实时通知。本服务仅负责把刚生成的
 * {@link NotificationVO} 推到对应会员频道；若无订阅者（离线）则静默丢弃，由
 * {@code GET /api/v1/notifications?unread=1} 的离线补拉兜底，保证不丢。</p>
 */
@Service
public class NotificationRealtimeService {

    /** 通知实时推送目的地址前缀：{@code /topic/notifications/{memberId}} */
    public static final String DEST_PREFIX = "/topic/notifications/";

    private final SimpMessagingTemplate template;

    public NotificationRealtimeService(SimpMessagingTemplate template) {
        this.template = template;
    }

    /** 向指定会员的私聊通知频道推送（离线即无订阅者，convertAndSend 静默无副作用） */
    public void push(Long memberId, NotificationVO vo) {
        template.convertAndSend(DEST_PREFIX + memberId, vo);
    }
}
