package com.retrade.message.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * 私信消息视图。
 *
 * <p>{@code refProductGrayed}：引用商品已下架/不存在时为 {@code true}，前端据此置灰卡片。</p>
 */
@Schema(description = "私信消息视图")
public class MessageVO {

    @Schema(description = "id")
    private Long id;
    @Schema(description = "conversationId")
    private Long conversationId;
    @Schema(description = "senderId")
    private Long senderId;
    @Schema(description = "receiverId")
    private Long receiverId;
    @Schema(description = "content")
    private String content;
    @Schema(description = "type")
    private Integer type;
    @Schema(description = "refProductId")
    private Long refProductId;
    @Schema(description = "refProductGrayed")
    private boolean refProductGrayed;
    @Schema(description = "isRead")
    private Integer isRead;
    @Schema(description = "createdAt")
    private LocalDateTime createdAt;

    public MessageVO() {
    }

    public MessageVO(Long id, Long conversationId, Long senderId, Long receiverId, String content,
                     Integer type, Long refProductId, boolean refProductGrayed, Integer isRead,
                     LocalDateTime createdAt) {
        this.id = id;
        this.conversationId = conversationId;
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.content = content;
        this.type = type;
        this.refProductId = refProductId;
        this.refProductGrayed = refProductGrayed;
        this.isRead = isRead;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public void setConversationId(Long conversationId) {
        this.conversationId = conversationId;
    }

    public Long getSenderId() {
        return senderId;
    }

    public void setSenderId(Long senderId) {
        this.senderId = senderId;
    }

    public Long getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(Long receiverId) {
        this.receiverId = receiverId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Integer getType() {
        return type;
    }

    public void setType(Integer type) {
        this.type = type;
    }

    public Long getRefProductId() {
        return refProductId;
    }

    public void setRefProductId(Long refProductId) {
        this.refProductId = refProductId;
    }

    public boolean isRefProductGrayed() {
        return refProductGrayed;
    }

    public void setRefProductGrayed(boolean refProductGrayed) {
        this.refProductGrayed = refProductGrayed;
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
