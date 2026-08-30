package com.retrade.trade.domain;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 评价主表（对应 {@code review}，M0 Flyway V1.00 + M4 V1.05 补 images 列）。
 *
 * <p>一订单一评价（{@code uk_order} 唯一）；{@code reviewerId} 为买家、{@code revieweeId} 为卖家。
 * 评分 {@code rating} 1–5，触发对方信用分调整（BR5）。</p>
 */
public class Review implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    /** FK->orders.id（一订单一评价） */
    private Long orderId;
    /** FK->product.id */
    private Long productId;
    /** 评价人（买家） */
    private Long reviewerId;
    /** 被评价人（卖家） */
    private Long revieweeId;
    /** 1-5 星 */
    private Integer rating;
    /** 评价内容（≤500 字，可为空） */
    private String content;
    /** 标签（描述相符/发货快等，预留） */
    private String tags;
    /** 评价图片 URL（JSON 数组，最多 9 张，可为空） */
    private String images;
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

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

    public Long getRevieweeId() {
        return revieweeId;
    }

    public void setRevieweeId(Long revieweeId) {
        this.revieweeId = revieweeId;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getTags() {
        return tags;
    }

    public void setTags(String tags) {
        this.tags = tags;
    }

    public String getImages() {
        return images;
    }

    public void setImages(String images) {
        this.images = images;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
