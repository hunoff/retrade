package com.retrade.trade.dto;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 下单请求。
 *
 * <p>{@code idempotencyKey} 由客户端生成并携带，用于防重复提交（BR7）。
 * 重复提交同一 key 在 TTL 内返回同一笔订单，而不是再下一单。</p>
 */
@Schema(description = "下单请求")
public class CreateOrderRequest {

    @Schema(description = "addressId")
    private Long addressId;
    @Schema(description = "productId")
    private Long productId;
    @Schema(description = "quantity")
    private Integer quantity;
    @Schema(description = "idempotencyKey")
    private String idempotencyKey;

    public Long getAddressId() {
        return addressId;
    }

    public void setAddressId(Long addressId) {
        this.addressId = addressId;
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

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }
}
