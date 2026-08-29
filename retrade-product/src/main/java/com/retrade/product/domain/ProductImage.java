package com.retrade.product.domain;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 商品图片。
 *
 * <p>对应数据库 {@code product_image} 表（M0 Flyway V1.00__init_retrade_schema.sql）。
 * {@code productId} 外键指向 {@code product.id}；BR4 约束单商品 ≤ 9 张。</p>
 */
public class ProductImage implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;
    /** 所属商品 product.id */
    private Long productId;
    /** 图片 URL（MinIO/CDN） */
    private String url;
    /** 展示顺序 */
    private Integer sort;
    /** 逻辑删除标记 0 未删 1 已删 */
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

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

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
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
