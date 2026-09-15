package com.retrade.trade.dto;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 加入购物车请求。
 */
@Schema(description = "加入购物车请求")
public class CartAddRequest {

    @Schema(description = "productId")
    private Long productId;
    @Schema(description = "quantity")
    private Integer quantity;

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
}
