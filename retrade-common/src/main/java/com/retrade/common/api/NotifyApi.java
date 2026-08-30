package com.retrade.common.api;

import com.retrade.common.api.dto.NotificationVO;

import java.util.List;

/**
 * 通知域对外能力（跨模块调用契约，置于 retrade-common）。
 *
 * <p>实现由 {@code retrade-notify} 提供（M4 步骤3 落地）。各业务模块（订单/售后/评价/审核）
 * 通过本接口生成站内信；实时推送由 retrade-notify 在落库后通过 WebSocket 完成。</p>
 */
public interface NotifyApi {

    /**
     * 生成一条通知（站内信必落库；邮件在沙箱环境仅写日志不真发，失败不影响站内信）。
     *
     * @param memberId 接收人 member.id
     * @param type     通知类型：1 订单 / 2 售后 / 3 评价 / 4 商品审核 / 5 系统
     * @param title    标题
     * @param content  正文
     * @param refType  关联业务类型
     * @param refId    关联业务 id
     */
    void notify(Long memberId, int type, String title, String content, String refType, Long refId);

    /**
     * 查询我的通知（分页，page 从 1 起）。
     *
     * @param unreadOnly true 仅返回未读
     */
    List<NotificationVO> listNotifications(Long memberId, boolean unreadOnly, int page, int size);

    /**
     * 标记单条通知已读（归属校验由实现方做）。
     */
    void markRead(Long memberId, Long notificationId);
}
