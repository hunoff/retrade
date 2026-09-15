package com.retrade.common.api.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * 通知视图（retrade-notify 实现 NotifyApi 后返回）。
 *
 * <p>{@code type}：1 订单 / 2 售后 / 3 评价 / 4 商品审核 / 5 系统；{@code isRead}：0 未读 / 1 已读。</p>
 */
@Schema(description = "通知视图（retrade-notify 实现 NotifyApi 后返回）")
public class NotificationVO {

    @Schema(description = "id")
    private Long id;
    @Schema(description = "memberId")
    private Long memberId;
    @Schema(description = "type")
    private int type;
    @Schema(description = "title")
    private String title;
    @Schema(description = "content")
    private String content;
    @Schema(description = "refType")
    private String refType;
    @Schema(description = "refId")
    private Long refId;
    @Schema(description = "isRead")
    private Integer isRead;
    @Schema(description = "createdAt")
    private LocalDateTime createdAt;

    public NotificationVO() {
    }

    public NotificationVO(Long id, Long memberId, int type, String title, String content,
                          String refType, Long refId, Integer isRead, LocalDateTime createdAt) {
        this.id = id;
        this.memberId = memberId;
        this.type = type;
        this.title = title;
        this.content = content;
        this.refType = refType;
        this.refId = refId;
        this.isRead = isRead;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public void setMemberId(Long memberId) {
        this.memberId = memberId;
    }

    public int getType() {
        return type;
    }

    public void setType(int type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getRefType() {
        return refType;
    }

    public void setRefType(String refType) {
        this.refType = refType;
    }

    public Long getRefId() {
        return refId;
    }

    public void setRefId(Long refId) {
        this.refId = refId;
    }

    public Integer getIsRead() {
        return isRead;
    }

    public void setIsRead(Integer isRead) {
        this.isRead = isRead;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
