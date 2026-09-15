package com.retrade.message.controller;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.retrade.common.core.domain.PageVO;
import com.retrade.common.core.domain.Result;
import com.retrade.message.dto.ConversationVO;
import com.retrade.message.dto.MessageVO;
import com.retrade.message.dto.SendMessageRequest;
import com.retrade.message.dto.StartConversationRequest;
import com.retrade.message.service.ConversationService;
import com.retrade.message.service.MessageService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 私信会话接口（登录）。
 *
 * <ul>
 *   <li>{@code POST /api/v1/conversations} —— 取或建会话（两人唯一对），返回会话 id。</li>
 *   <li>{@code GET /api/v1/conversations} —— 我的会话列表（补全对方信息 + 未读数）。</li>
 *   <li>{@code GET /api/v1/conversations/{id}/messages} —— 消息历史（归属校验 + 引用商品置灰）。</li>
 *   <li>{@code POST /api/v1/conversations/{id}/messages} —— 发送私信（敏感词过滤 + 归属校验）。</li>
 * </ul>
 */
@Tag(name = "会话 Conversation", description = "私信会话接口")
@RestController
@RequestMapping("/api/v1/conversations")
public class ConversationController {

    private final ConversationService conversationService;
    private final MessageService messageService;

    public ConversationController(ConversationService conversationService, MessageService messageService) {
        this.conversationService = conversationService;
        this.messageService = messageService;
    }

    /** 取或建会话（发起聊天） */
    @PostMapping
    public Result<ConversationVO> start(@AuthenticationPrincipal Long memberId,
                                       @RequestBody StartConversationRequest req) {
        Long convId = conversationService.getOrCreateConversation(memberId, req.getPeerId());
        return Result.success(conversationService.getConversationVO(convId, memberId));
    }

    /** 我的会话列表 */
    @GetMapping
    public Result<PageVO<ConversationVO>> list(@AuthenticationPrincipal Long memberId,
                                              @RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        return Result.success(conversationService.myConversations(memberId, page, size));
    }

    /** 消息历史 */
    @GetMapping("/{id}/messages")
    public Result<PageVO<MessageVO>> history(@AuthenticationPrincipal Long memberId,
                                            @PathVariable("id") Long conversationId,
                                            @RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return Result.success(messageService.history(conversationId, memberId, page, size));
    }

    /** 发送私信 */
    @Operation(summary = "发送私信")
    @PostMapping("/{id}/messages")
    public Result<MessageVO> send(@AuthenticationPrincipal Long memberId,
                                  @PathVariable("id") Long conversationId,
                                  @RequestBody SendMessageRequest req) {
        return Result.success(messageService.send(conversationId, memberId, req.getContent(),
                req.getType(), req.getRefProductId()));
    }
}
