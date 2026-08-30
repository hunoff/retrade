package com.retrade.message.ws;

/**
 * STOMP 私信发送载荷（{@code SEND /app/conversations/{id}/messages}）。
 */
public class ImSendPayload {

    private String content;
    private Integer type;
    private Long refProductId;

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
}
