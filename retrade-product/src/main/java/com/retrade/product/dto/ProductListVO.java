package com.retrade.product.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 商品卡片视图（《P0 接口契约》§2.2）。
 *
 * <p>用于列表 / 推荐 / 卖家在售 / 编辑返回。</p>
 */
@Schema(description = "商品卡片视图（《P0 接口契约》§2.2）")
public class ProductListVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "id")
    private Long id;
    @Schema(description = "title")
    private String title;
    @Schema(description = "coverImage")
    private String coverImage;
    @Schema(description = "price")
    private BigDecimal price;
    @Schema(description = "conditionLevel")
    private Integer conditionLevel;
    /** 成色文案，如「几乎全新」 */
    @Schema(description = "成色文案，如「几乎全新」")
    private String conditionText;
    @Schema(description = "status")
    private Integer status;
    @Schema(description = "favCount")
    private Integer favCount;
    @Schema(description = "viewCount")
    private Integer viewCount;
    @Schema(description = "seller")
    private SellerBriefVO seller;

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

    public SellerBriefVO getSeller() {
        return seller;
    }

    public void setSeller(SellerBriefVO seller) {
        this.seller = seller;
    }
}
