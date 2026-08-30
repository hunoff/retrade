package com.retrade.message.dto;

/**
 * 发起 / 取回会话请求体（取或建：两人之间唯一会话）。
 */
public class StartConversationRequest {

    private Long peerId;

    public Long getPeerId() {
        return peerId;
    }

    public void setPeerId(Long peerId) {
        this.peerId = peerId;
    }
}
