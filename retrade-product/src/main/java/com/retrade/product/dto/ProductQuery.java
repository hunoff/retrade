package com.retrade.product.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 商品列表查询条件（《P0 接口契约》§4.1）。
 *
 * <p>{@code sort} 取值：{@code newest}(默认) / {@code price_asc} / {@code price_desc} / {@code credit}。
 * 排序在 mapper 里用静态分支映射，不会把入参拼进 SQL。</p>
 */
@Schema(description = "商品列表查询条件（《P0 接口契约》§4.1）")
public class ProductQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 页码，从 1 开始 */
    @Schema(description = "页码，从 1 开始")
    private Integer page = 1;
    /** 每页条数 */
    @Schema(description = "每页条数")
    private Integer size = 20;
    /** 二级类目 id */
    @Schema(description = "二级类目 id")
    private Long categoryId;
    /** 标题/描述模糊匹配 */
    @Schema(description = "标题/描述模糊匹配")
    private String keyword;
    /** 价格下限 */
    @Schema(description = "价格下限")
    private BigDecimal minPrice;
    /** 价格上限 */
    @Schema(description = "价格上限")
    private BigDecimal maxPrice;
    /** 成色 1–5 */
    @Schema(description = "成色 1–5")
    private Integer conditionLevel;
    /** 卖家 member.id */
    @Schema(description = "卖家 member.id")
    private Long sellerId;
    /** newest / price_asc / price_desc / credit */
    @Schema(description = "newest / price_asc / price_desc / credit")
    private String sort = "newest";
    /** 状态筛选（仅卖家中心 /mine 使用；公开列表忽略）0草稿/1待审核/2上架/3下架/4售罄/5封禁 */
    @Schema(description = "状态筛选（仅 /mine 使用）：0草稿/1待审核/2上架/3下架/4售罄/5封禁")
    private Integer status;

    public Integer getPage() {
        return page;
    }

    public void setPage(Integer page) {
        this.page = page;
    }

    public Integer getSize() {
        return size;
    }

    public void setSize(Integer size) {
        this.size = size;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public BigDecimal getMinPrice() {
        return minPrice;
    }

    public void setMinPrice(BigDecimal minPrice) {
        this.minPrice = minPrice;
    }

    public BigDecimal getMaxPrice() {
        return maxPrice;
    }

    public void setMaxPrice(BigDecimal maxPrice) {
        this.maxPrice = maxPrice;
    }

    public Integer getConditionLevel() {
        return conditionLevel;
    }

    public void setConditionLevel(Integer conditionLevel) {
        this.conditionLevel = conditionLevel;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public void setSellerId(Long sellerId) {
        this.sellerId = sellerId;
    }

    public String getSort() {
        return sort;
    }

    public void setSort(String sort) {
        this.sort = sort;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
