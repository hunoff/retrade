package com.retrade.product.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 发布商品请求（《P0 接口契约》§4.3）。
 *
 * <p>字段约束由 service 显式校验并抛 {@code BizException}，不走 {@code @Valid}
 * （原因见《C2C 接口编写约定》：RuoYi 已接管 MethodArgumentNotValidException，会破坏统一 Result）。</p>
 */
@Schema(description = "发布商品请求（《P0 接口契约》§4.3）")
public class ProductCreateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 标题，1–100 字 */
    @Schema(description = "标题，1–100 字")
    private String title;
    /** 二级类目 id */
    @Schema(description = "二级类目 id")
    private Long categoryId;
    /** 成色 1–5 */
    @Schema(description = "成色 1–5")
    private Integer conditionLevel;
    /** 售价，> 0 */
    @Schema(description = "售价，> 0")
    private BigDecimal price;
    /** 原价（选填，应 ≥ price） */
    @Schema(description = "原价（选填，应 ≥ price）")
    private BigDecimal originalPrice;
    /** 详情，≤2000 字 */
    @Schema(description = "详情，≤2000 字")
    private String description;
    /** 库存，默认 1（二手多为 1，BR3） */
    @Schema(description = "库存，默认 1（二手多为 1，BR3）")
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
