package com.retrade.message.controller;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.retrade.common.core.domain.Result;
import com.retrade.message.dto.MessageVO;
import com.retrade.message.dto.OfflinePullRequest;
import com.retrade.message.service.MessageService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 私信消息接口（登录）。
 *
 * <ul>
 *   <li>{@code POST /api/v1/messages/offline-pull} —— 上线补拉离线未读（批量置已读）。</li>
 * </ul>
 */
@Tag(name = "私信 Message", description = "私信消息接口")
@RestController
@RequestMapping("/api/v1/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    /** 拉取离线未读消息（可指定会话，缺省拉取全部） */
    @PostMapping("/offline-pull")
    public Result<List<MessageVO>> offlinePull(@AuthenticationPrincipal Long memberId,
                                              @RequestBody(required = false) OfflinePullRequest req) {
        Long conversationId = (req != null) ? req.getConversationId() : null;
        return Result.success(messageService.pullUnread(memberId, conversationId));
    }
}
