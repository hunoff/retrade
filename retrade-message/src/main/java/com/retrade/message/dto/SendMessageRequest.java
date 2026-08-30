package com.retrade.message.dto;

/**
 * 发送私信请求体。
 *
 * <ul>
 *   <li>{@code content}：文本/图片 URL/商品引用说明，必填且 ≤1000 字，过敏感词过滤。</li>
 *   <li>{@code type}：0文本 / 1图片 / 2商品引用 / 3系统，缺省 0。</li>
 *   <li>{@code refProductId}：仅 type=2 时有效（引用商品外键，可空）。</li>
 * </ul>
 */
public class SendMessageRequest {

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
