package com.retrade.trade.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import com.retrade.common.api.ProductApi.ProductSummary;

import java.math.BigDecimal;

/**
 * 购物车项展示 VO（内嵌商品概要，便于前端置灰/展示）。
 */
@Schema(description = "购物车项展示 VO（内嵌商品概要，便于前端置灰/展示）")
public class CartItemVO {

    @Schema(description = "id")
    private Long id;
    @Schema(description = "productId")
    private Long productId;
    @Schema(description = "quantity")
    private Integer quantity;
    @Schema(description = "sellerId")
    private Long sellerId;
    @Schema(description = "title")
    private String title;
    @Schema(description = "price")
    private BigDecimal price;
    @Schema(description = "coverImage")
    private String coverImage;
    @Schema(description = "status")
    private Integer status;
    @Schema(description = "stock")
    private int stock;
    @Schema(description = "onSale")
    private boolean onSale;

    public CartItemVO() {
    }

    public static CartItemVO from(ProductSummary s, Long cartId, Integer quantity) {
        CartItemVO vo = new CartItemVO();
        vo.setId(cartId);
        if (s != null) {
            vo.setProductId(s.productId);
            vo.setSellerId(s.sellerId);
            vo.setTitle(s.title);
            vo.setPrice(s.price);
            vo.setCoverImage(s.coverImage);
            vo.setStatus(s.status);
            vo.setStock(s.stock);
            vo.setOnSale(s.isOnSale());
        }
        vo.setQuantity(quantity);
        return vo;
    }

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

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public void setSellerId(Long sellerId) {
        this.sellerId = sellerId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getCoverImage() {
        return coverImage;
    }

    public void setCoverImage(String coverImage) {
        this.coverImage = coverImage;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public boolean isOnSale() {
        return onSale;
    }

    public void setOnSale(boolean onSale) {
        this.onSale = onSale;
    }
}
