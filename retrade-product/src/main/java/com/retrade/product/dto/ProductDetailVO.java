package com.retrade.product.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 商品详情视图（《P0 接口契约》§4.2）。
 */
public class ProductDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String title;
    private String description;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer stock;
    private Integer conditionLevel;
    private String conditionText;
    private Integer status;
    private Integer viewCount;
    private Integer favCount;
    /** 图片 URL 列表（≤9 张，按 sort 升序） */
    private List<String> images;
    private CategoryBriefVO category;
    private SellerBriefVO seller;
    /** 同类推荐（同卖家/同类目在售，≤6 条） */
    private List<ProductListVO> related;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public Integer getConditionLevel() {
        return conditionLevel;
    }

    public void setConditionLevel(Integer conditionLevel) {
        this.conditionLevel = conditionLevel;
    }

    public String getConditionText() {
        return conditionText;
    }

    public void setConditionText(String conditionText) {
        this.conditionText = conditionText;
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

    public List<String> getImages() {
        return images;
    }

    public void setImages(List<String> images) {
        this.images = images;
    }

    public CategoryBriefVO getCategory() {
        return category;
    }

    public void setCategory(CategoryBriefVO category) {
        this.category = category;
    }

    public SellerBriefVO getSeller() {
        return seller;
    }

    public void setSeller(SellerBriefVO seller) {
        this.seller = seller;
    }

    public List<ProductListVO> getRelated() {
        return related;
    }

    public void setRelated(List<ProductListVO> related) {
        this.related = related;
    }
}
