package com.retrade.product.domain;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 商品收藏。
 *
 * <p>对应数据库 {@code product_favorite} 表（M0 Flyway V1.00）。
 * 唯一键 {@code uk_user_product (user_id, product_id)}。</p>
 *
 * <p>注意：取消收藏采用<b>物理删除</b>而非软删 —— 该表是纯关联表，
 * 若软删会残留 {@code deleted=1} 的行，而唯一键会阻止用户再次收藏同一商品。</p>
 */
public class ProductFavorite implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    /** 收藏者 member.id */
    private Long userId;
    /** 商品 product.id */
    private Long productId;
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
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
