package com.retrade.product.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品主表。
 *
 * <p>对应数据库 {@code product} 表（M0 Flyway V1.00__init_retrade_schema.sql）。
 * {@code sellerId} 外键指向 {@code member.id}；{@code categoryId} 指向二级类目。</p>
 *
 * <p>状态字段 {@link #status} 的取值与合法跃迁见
 * {@code com.retrade.product.state.ProductStatus} / {@code ProductStateMachine}，禁止直接赋值。</p>
 */
public class Product implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;
    /** 卖家 member.id */
    private Long sellerId;
    /** 二级类目 category.id */
    private Long categoryId;
    /** 标题（1–100 字，敏感词过滤） */
    private String title;
    /** 详情（BR4：≤2000 字） */
    private String description;
    /** 成色 1 全新 2 几乎全新 3 轻微使用 4 明显使用 5 报废 */
    private Integer conditionLevel;
    /** 售价（元） */
    private BigDecimal price;
    /** 原价（选填，应 ≥ price） */
    private BigDecimal originalPrice;
    /** 库存（二手多为 1） */
    private Integer stock;
    /** 0 草稿 1 待审核 2 已上架 3 已下架 4 已售罄 5 违规封禁 */
    private Integer status;
    /** 浏览量（Redis 计数回写） */
    private Integer viewCount;
    /** 收藏数 */
    private Integer favCount;
    /** 封面图 URL（取 images[0]） */
    private String coverImage;
    /** 卖家信用分冗余快照（M3 搜索信用排序用，避免 JOIN 用户表；发布时取 member.credit_score，M4 信用变动回写） */
    private Integer sellerCreditSnapshot;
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

    public Long getSellerId() {
        return sellerId;
    }

    public void setSellerId(Long sellerId) {
        this.sellerId = sellerId;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getConditionLevel() {
        return conditionLevel;
    }

    public void setConditionLevel(Integer conditionLevel) {
        this.conditionLevel = conditionLevel;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public BigDecimal getOriginalPrice() {
        return originalPrice;
    }

    public void setOriginalPrice(BigDecimal originalPrice) {
        this.originalPrice = originalPrice;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getViewCount() {
        return viewCount;
    }

    public void setViewCount(Integer viewCount) {
        this.viewCount = viewCount;
    }

    public Integer getFavCount() {
        return favCount;
    }

    public void setFavCount(Integer favCount) {
        this.favCount = favCount;
    }

    public String getCoverImage() {
        return coverImage;
    }

    public void setCoverImage(String coverImage) {
        this.coverImage = coverImage;
    }

    public Integer getSellerCreditSnapshot() {
        return sellerCreditSnapshot;
    }

    public void setSellerCreditSnapshot(Integer sellerCreditSnapshot) {
        this.sellerCreditSnapshot = sellerCreditSnapshot;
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
