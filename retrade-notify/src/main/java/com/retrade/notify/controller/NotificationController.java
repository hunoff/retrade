package com.retrade.notify.controller;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.retrade.common.api.NotifyApi;
import com.retrade.common.api.dto.NotificationVO;
import com.retrade.common.core.domain.Result;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 站内通知接口（C 端，登录）。
 *
 * <p>列表与单条已读均须登录；{@code /api/v1/notifications} 已被 C2C 安全链
 * （{@code securityMatcher("/api/v1/**")}）兜底为 {@code authenticated()}，无需额外放行。</p>
 */
@Tag(name = "通知 Notification", description = "站内通知接口")
@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotifyApi notifyApi;

    public NotificationController(NotifyApi notifyApi) {
        this.notifyApi = notifyApi;
    }

    /** 我的通知列表（unread=1 仅未读；page 从 1 起；size 默认 20） */
    @GetMapping
    public Result<List<NotificationVO>> list(@AuthenticationPrincipal Long memberId,
                                            @RequestParam(defaultValue = "false") boolean unread,
                                            @RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return Result.success(notifyApi.listNotifications(memberId, unread, page, size));
    }

    /** 标记单条已读（须本人，归属校验在 service 内） */
    @Operation(summary = "标记通知已读")
    @PutMapping("/{id}/read")
    public Result<Void> markRead(@AuthenticationPrincipal Long memberId,
                                 @PathVariable("id") Long id) {
        notifyApi.markRead(memberId, id);
        return Result.success();
    }
}
