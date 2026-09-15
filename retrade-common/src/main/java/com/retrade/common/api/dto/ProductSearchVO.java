package com.retrade.common.api.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 搜索结果卡片视图（M3 搜索模块对外返回，置于 retrade-common 便于 Controller 直接序列化）。
 *
 * <p>相比 {@code ProductListVO}，本类额外提供 {@code titleHighlight} / {@code descriptionHighlight}
 * （关键词高亮后的 HTML 片段，已做 HTML 转义）。前端按白名单渲染即可，无需二次转义。</p>
 */
@Schema(description = "搜索结果卡片视图（M3 搜索模块对外返回，置于 retrade-common 便于 Controller 直接序列化）")
public class ProductSearchVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "id")
    private Long id;
    /** 原标题（HTML 转义后，不含高亮标签） */
    @Schema(description = "原标题（HTML 转义后，不含高亮标签）")
    private String title;
    /** 高亮后的标题 HTML 片段（已转义，关键词包裹 {@code <em class="hl">}） */
    @Schema(description = "高亮后的标题 HTML 片段（已转义，关键词包裹 <em class=\"hl\">）")
    private String titleHighlight;
    /** 高亮后的描述 HTML 片段（可能较长，前端按需截断） */
    @Schema(description = "高亮后的描述 HTML 片段（可能较长，前端按需截断）")
    private String descriptionHighlight;
    @Schema(description = "coverImage")
    private String coverImage;
    @Schema(description = "price")
    private BigDecimal price;
    @Schema(description = "conditionLevel")
    private Integer conditionLevel;
    @Schema(description = "favCount")
    private Integer favCount;
    @Schema(description = "viewCount")
    private Integer viewCount;
    /** 卖家公开概要（来自 UserApi.getSellerBriefs） */
    @Schema(description = "卖家公开概要（来自 UserApi.getSellerBriefs）")
    private SellerBrief seller;
    @Schema(description = "categoryId")
    private Long categoryId;
    @Schema(description = "categoryName")
    private String categoryName;
    /** 当前登录用户是否已收藏（未登录为 false） */
    @Schema(description = "当前登录用户是否已收藏（未登录为 false）")
    private Boolean favorited;

    public ProductSearchVO() {
    }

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

    public String getTitleHighlight() {
        return titleHighlight;
    }

    public void setTitleHighlight(String titleHighlight) {
        this.titleHighlight = titleHighlight;
    }

    public String getDescriptionHighlight() {
        return descriptionHighlight;
    }

    public void setDescriptionHighlight(String descriptionHighlight) {
        this.descriptionHighlight = descriptionHighlight;
    }

    public String getCoverImage() {
        return coverImage;
    }

    public void setCoverImage(String coverImage) {
        this.coverImage = coverImage;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getConditionLevel() {
        return conditionLevel;
    }

    public void setConditionLevel(Integer conditionLevel) {
        this.conditionLevel = conditionLevel;
    }

    public Integer getFavCount() {
        return favCount;
    }

    public void setFavCount(Integer favCount) {
        this.favCount = favCount;
    }

    public Integer getViewCount() {
        return viewCount;
    }

    public void setViewCount(Integer viewCount) {
        this.viewCount = viewCount;
    }

    public SellerBrief getSeller() {
        return seller;
    }

    public void setSeller(SellerBrief seller) {
        this.seller = seller;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public Boolean getFavorited() {
        return favorited;
    }

    public void setFavorited(Boolean favorited) {
        this.favorited = favorited;
    }
}
