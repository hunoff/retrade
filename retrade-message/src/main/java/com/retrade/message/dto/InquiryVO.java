package com.retrade.message.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * 商品咨询视图（公开可溯，含提问者 memberId 供前端解析昵称）。
 */
@Schema(description = "商品咨询视图（公开可溯，含提问者 memberId 供前端解析昵称）")
public class InquiryVO {

    @Schema(description = "id")
    private Long id;
    @Schema(description = "productId")
    private Long productId;
    @Schema(description = "userId")
    private Long userId;
    @Schema(description = "parentId")
    private Long parentId;
    @Schema(description = "content")
    private String content;
    @Schema(description = "createdAt")
    private LocalDateTime createdAt;

    public InquiryVO() {
    }

    public InquiryVO(Long id, Long productId, Long userId, Long parentId, String content, LocalDateTime createdAt) {
        this.id = id;
        this.productId = productId;
        this.userId = userId;
        this.parentId = parentId;
        this.content = content;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
