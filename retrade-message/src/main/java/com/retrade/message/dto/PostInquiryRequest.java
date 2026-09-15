package com.retrade.message.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 发布商品咨询请求（登录）。
 */
@Schema(description = "发布商品咨询请求（登录）")
public class PostInquiryRequest {

    @NotBlank(message = "咨询内容不能为空")
    @Size(max = 500, message = "咨询内容不能超过 500 字")
    @Schema(description = "content")
    private String content;

    /** 回复某条咨询时填空（顶层提问） */
    @Schema(description = "回复某条咨询时填空（顶层提问）")
    private Long parentId;

    public PostInquiryRequest() {
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }
}
