package com.retrade.message.dto;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 离线消息拉取请求体。{@code conversationId} 为空表示拉取全部未读。
 */
@Schema(description = "离线消息拉取请求体")
public class OfflinePullRequest {

    @Schema(description = "conversationId")
    private Long conversationId;

    public Long getConversationId() {
        return conversationId;
    }

    public void setConversationId(Long conversationId) {
        this.conversationId = conversationId;
    }
}
