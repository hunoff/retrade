package com.retrade.common.api.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 搜索查询参数（M3 搜索接口契约）。
 *
 * <p>对应《M3 设计》§3.2 入参：keyword / categoryId / minPrice / maxPrice /
 * conditionLevel / sellerId / sort(newest|price_asc|price_desc|credit)。</p>
 *
 * <p>排序分支在 mapper 中用静态 {@code <choose>} 映射，{@code sort} 不会原样拼进 SQL。</p>
 */
@Schema(description = "搜索查询参数（M3 搜索接口契约）")
public class SearchParam implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 关键词（标题/描述模糊匹配） */
    @Schema(description = "关键词（标题/描述模糊匹配）")
    private String keyword;
    /** 二级类目 id */
    @Schema(description = "二级类目 id")
    private Long categoryId;
    /** 价格下限 */
    @Schema(description = "价格下限")
    private BigDecimal minPrice;
    /** 价格上限 */
    @Schema(description = "价格上限")
    private BigDecimal maxPrice;
    /** 成色 1–5 */
    @Schema(description = "成色 1–5")
    private Integer conditionLevel;
    /** 卖家 member.id（仅看某卖家在售） */
    @Schema(description = "卖家 member.id（仅看某卖家在售）")
    private Long sellerId;
    /** newest(默认) / price_asc / price_desc / credit（综合：信用+热度） */
    @Schema(description = "newest(默认) / price_asc / price_desc / credit（综合：信用+热度）")
    private String sort = "newest";
    /** 页码，从 1 开始 */
    @Schema(description = "页码，从 1 开始")
    private int page = 1;
    /** 每页条数 */
    @Schema(description = "每页条数")
    private int size = 20;

    public SearchParam() {
    }

    /** 计算分页偏移量（page 至少 1，size 至少 1） */
    public long getOffset() {
        int p = page < 1 ? 1 : page;
        int s = size < 1 ? 20 : size;
        return (long) (p - 1) * s;
    }

    public int getSafeSize() {
        return size < 1 ? 20 : size;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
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

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }
}
