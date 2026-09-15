package com.retrade.message.dto;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 发送私信请求体。
 *
 * <ul>
 *   <li>{@code content}：文本/图片 URL/商品引用说明，必填且 ≤1000 字，过敏感词过滤。</li>
 *   <li>{@code type}：0文本 / 1图片 / 2商品引用 / 3系统，缺省 0。</li>
 *   <li>{@code refProductId}：仅 type=2 时有效（引用商品外键，可空）。</li>
 * </ul>
 */
@Schema(description = "发送私信请求体")
public class SendMessageRequest {

    @Schema(description = "content")
    private String content;
    @Schema(description = "type")
    private Integer type;
    @Schema(description = "refProductId")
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
