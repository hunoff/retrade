package com.retrade.product.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 编辑商品请求（《P0 接口契约》§4.5）。
 *
 * <p>字段同发布，但全部可选：{@code null} 表示不更新该项。
 * 注意 {@code stock} 为 {@code null} 时不改库存（与发布时「默认 1」的语义不同）。</p>
 */
@Schema(description = "编辑商品请求（《P0 接口契约》§4.5）")
public class ProductUpdateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "title")
    private String title;
    @Schema(description = "categoryId")
    private Long categoryId;
    @Schema(description = "conditionLevel")
    private Integer conditionLevel;
    @Schema(description = "price")
    private BigDecimal price;
    @Schema(description = "originalPrice")
    private BigDecimal originalPrice;
    @Schema(description = "description")
    private String description;
    @Schema(description = "stock")
    private Integer stock;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }
}
