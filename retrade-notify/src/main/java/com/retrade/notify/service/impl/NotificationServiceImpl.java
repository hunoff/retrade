package com.retrade.notify.service.impl;

import com.retrade.common.api.NotifyApi;
import com.retrade.common.api.dto.NotificationVO;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.notify.domain.Notification;
import com.retrade.notify.mapper.NotificationMapper;
import com.retrade.notify.service.NotificationRealtimeService;
import com.retrade.notify.util.EmailSandbox;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 通知业务实现（M4 步骤3），实现跨模块契约 {@link NotifyApi}。
 *
 * <p>{@code notify}：先落库站内信，再走邮件沙箱（仅日志，失败不影响站内信），最后经
 * {@link NotificationRealtimeService} 实时推送（离线静默，由 REST 拉取兜底）；
 * {@code listNotifications}：按会员分页，{@code unreadOnly} 时仅取未读；
 * {@code markRead}：通过 mapper 的 WHERE(member_id) 做归属校验，0 行则按不存在/无权限抛错。</p>
 */
@Service
public class NotificationServiceImpl implements NotifyApi {

    private final NotificationMapper mapper;
    private final EmailSandbox emailSandbox;
    private final NotificationRealtimeService realtimeService;

    public NotificationServiceImpl(NotificationMapper mapper, EmailSandbox emailSandbox,
                                  NotificationRealtimeService realtimeService) {
        this.mapper = mapper;
        this.emailSandbox = emailSandbox;
        this.realtimeService = realtimeService;
    }

    @Override
    public void notify(Long memberId, int type, String title, String content, String refType, Long refId) {
        LocalDateTime now = LocalDateTime.now();
        Notification n = new Notification();
        n.setMemberId(memberId);
        n.setType(type);
        n.setTitle(title);
        n.setContent(content);
        n.setRefType(refType);
        n.setRefId(refId);
        n.setIsRead(0);
        n.setDeleted(0);
        n.setCreatedAt(now);
        n.setUpdatedAt(now);
        mapper.insert(n);
        // 邮件沙箱：仅写日志不真发；降级保证站内信不受影响
        emailSandbox.send(memberId, title, content);
        // 实时推送：在线会员经 /ws/im 的 /topic/notifications/{id} 即时收到；离线由 REST 补拉
        realtimeService.push(memberId, toVO(n));
    }

    @Override
    public List<NotificationVO> listNotifications(Long memberId, boolean unreadOnly, int page, int size) {
        int p = Math.max(1, page);
        int s = Math.max(1, size);
        int offset = (p - 1) * s;
        Integer isReadFilter = unreadOnly ? 0 : null;
        List<Notification> list = mapper.selectByMember(memberId, isReadFilter, offset, s);
        return list.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public void markRead(Long memberId, Long notificationId) {
        int affected = mapper.markRead(memberId, notificationId);
        if (affected == 0) {
            Notification existing = mapper.selectById(notificationId);
            if (existing == null) {
                throw new BizException(ErrorCode.NOT_FOUND, "通知不存在");
            }
            throw new BizException(ErrorCode.FORBIDDEN, "无权操作该通知");
        }
    }

    private NotificationVO toVO(Notification n) {
        return new NotificationVO(n.getId(), n.getMemberId(), n.getType(), n.getTitle(),
                n.getContent(), n.getRefType(), n.getRefId(), n.getIsRead(), n.getCreatedAt());
    }
}
