package com.retrade.message.controller;

import com.retrade.message.dto.MessageVO;
import com.retrade.message.security.MemberPrincipal;
import com.retrade.message.service.MessageService;
import com.retrade.message.ws.ImSendPayload;
import com.retrade.message.ws.PresenceService;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;

/**
 * 私信 STOMP 入口（WebSocket 实时收发）。
 *
 * <p>客户端向 {@code /app/conversations/{id}/messages} 发送 {@link ImSendPayload}；
 * 服务端复用 {@link MessageService#send}（归属校验 + 敏感词 + 落库），再根据接收方在线状态：
 * 在线 → 即时推送到 {@code /topic/conversations/{id}} 并标记已读；离线 → 保留未读，待上线 offline-pull 补拉。</p>
 */
@Controller
public class ImController {

    private final MessageService messageService;
    private final SimpMessagingTemplate messagingTemplate;
    private final PresenceService presenceService;

    public ImController(MessageService messageService, SimpMessagingTemplate messagingTemplate,
                       PresenceService presenceService) {
        this.messageService = messageService;
        this.messagingTemplate = messagingTemplate;
        this.presenceService = presenceService;
    }

    @MessageMapping("/conversations/{id}/messages")
    public void send(@DestinationVariable Long id, Principal principal,
                     @Payload ImSendPayload payload) {
        Long senderId = ((MemberPrincipal) principal).getMemberId();
        MessageVO vo = messageService.send(id, senderId, payload.getContent(),
                payload.getType(), payload.getRefProductId());
        // 接收方在线则即时投递并标记已读；离线保留未读，由 offline-pull 兜底
        if (presenceService.isOnline(vo.getReceiverId())) {
            messageService.markRead(vo.getId());
            vo = messageService.getById(vo.getId());
        }
        messagingTemplate.convertAndSend("/topic/conversations/" + id, vo);
    }
}
