package com.retrade.common.api.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 评价视图（retrade-trade 实现 ReviewApi 后返回）。
 */
@Schema(description = "评价视图（retrade-trade 实现 ReviewApi 后返回）")
public class ReviewVO {

    @Schema(description = "id")
    private Long id;
    @Schema(description = "orderId")
    private Long orderId;
    @Schema(description = "productId")
    private Long productId;
    @Schema(description = "reviewerId")
    private Long reviewerId;
    @Schema(description = "reviewerName")
    private String reviewerName;
    @Schema(description = "targetId")
    private Long targetId;
    @Schema(description = "rating")
    private int rating;
    @Schema(description = "content")
    private String content;
    @Schema(description = "field")
    private List<String> images;
    @Schema(description = "createdAt")
    private LocalDateTime createdAt;

    public ReviewVO() {
    }

    public ReviewVO(Long id, Long orderId, Long productId, Long reviewerId, String reviewerName,
                    Long targetId, int rating, String content, List<String> images, LocalDateTime createdAt) {
        this.id = id;
        this.orderId = orderId;
        this.productId = productId;
        this.reviewerId = reviewerId;
        this.reviewerName = reviewerName;
        this.targetId = targetId;
        this.rating = rating;
        this.content = content;
        this.images = images;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getReviewerId() {
        return reviewerId;
    }

    public void setReviewerId(Long reviewerId) {
        this.reviewerId = reviewerId;
    }

    public String getReviewerName() {
        return reviewerName;
    }

    public void setReviewerName(String reviewerName) {
        this.reviewerName = reviewerName;
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public List<String> getImages() {
        return images;
    }

    public void setImages(List<String> images) {
        this.images = images;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
