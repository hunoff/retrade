package com.retrade.message.dto;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 发起 / 取回会话请求体（取或建：两人之间唯一会话）。
 */
@Schema(description = "发起 / 取回会话请求体（取或建：两人之间唯一会话）")
public class StartConversationRequest {

    @Schema(description = "peerId")
    private Long peerId;

    public Long getPeerId() {
        return peerId;
    }

    public void setPeerId(Long peerId) {
        this.peerId = peerId;
    }
}
