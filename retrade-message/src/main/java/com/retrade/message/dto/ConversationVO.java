package com.retrade.message.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * 会话视图（我的会话列表 / 会话详情）。
 *
 * <p>对方信息（peer）由 UserApi 批量补全；{@code unreadCount} 为当前用户在该会话的未读数。</p>
 */
@Schema(description = "会话视图（我的会话列表 / 会话详情）")
public class ConversationVO {

    @Schema(description = "id")
    private Long id;
    @Schema(description = "peerId")
    private Long peerId;
    @Schema(description = "peerNickname")
    private String peerNickname;
    @Schema(description = "peerAvatar")
    private String peerAvatar;
    @Schema(description = "peerCreditScore")
    private Integer peerCreditScore;
    @Schema(description = "lastMsg")
    private String lastMsg;
    @Schema(description = "lastAt")
    private LocalDateTime lastAt;
    @Schema(description = "unreadCount")
    private Integer unreadCount;

    public ConversationVO() {
    }

    public ConversationVO(Long id, Long peerId, String peerNickname, String peerAvatar,
                          Integer peerCreditScore, String lastMsg, LocalDateTime lastAt, Integer unreadCount) {
        this.id = id;
        this.peerId = peerId;
        this.peerNickname = peerNickname;
        this.peerAvatar = peerAvatar;
        this.peerCreditScore = peerCreditScore;
        this.lastMsg = lastMsg;
        this.lastAt = lastAt;
        this.unreadCount = unreadCount;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPeerId() {
        return peerId;
    }

    public void setPeerId(Long peerId) {
        this.peerId = peerId;
    }

    public String getPeerNickname() {
        return peerNickname;
    }

    public void setPeerNickname(String peerNickname) {
        this.peerNickname = peerNickname;
    }

    public String getPeerAvatar() {
        return peerAvatar;
    }

    public void setPeerAvatar(String peerAvatar) {
        this.peerAvatar = peerAvatar;
    }

    public Integer getPeerCreditScore() {
        return peerCreditScore;
    }

    public void setPeerCreditScore(Integer peerCreditScore) {
        this.peerCreditScore = peerCreditScore;
    }

    public String getLastMsg() {
        return lastMsg;
    }

    public void setLastMsg(String lastMsg) {
        this.lastMsg = lastMsg;
    }

    public LocalDateTime getLastAt() {
        return lastAt;
    }

    public void setLastAt(LocalDateTime lastAt) {
        this.lastAt = lastAt;
    }

    public Integer getUnreadCount() {
        return unreadCount;
    }

    public void setUnreadCount(Integer unreadCount) {
        this.unreadCount = unreadCount;
    }
}
