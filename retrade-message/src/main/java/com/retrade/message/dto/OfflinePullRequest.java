package com.retrade.message.dto;

/**
 * 离线消息拉取请求体。{@code conversationId} 为空表示拉取全部未读。
 */
public class OfflinePullRequest {

    private Long conversationId;

    public Long getConversationId() {
        return conversationId;
    }

    public void setConversationId(Long conversationId) {
        this.conversationId = conversationId;
    }
}
