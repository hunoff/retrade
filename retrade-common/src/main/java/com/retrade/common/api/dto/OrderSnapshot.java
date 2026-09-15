package com.retrade.common.api.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * 订单快照（跨模块传输对象，置于 retrade-common）。
 *
 * <p>退款执行时支付域需要订单的关键字段（商品/数量/买卖双方）来归还库存与校验操作方，
 * 由交易域 {@code OrderApi.getSnapshot} 提供，避免在支付域直接持有订单 DB mapper。</p>
 */
@Schema(description = "订单快照（跨模块传输对象，置于 retrade-common）")
public class OrderSnapshot implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "orderId")
    private Long orderId;
    @Schema(description = "orderNo")
    private String orderNo;
    /** 商品 product.id（一单一品） */
    @Schema(description = "商品 product.id（一单一品）")
    private Long productId;
    @Schema(description = "quantity")
    private Integer quantity;
    /** 买家 member.id */
    @Schema(description = "买家 member.id")
    private Long buyerId;
    /** 卖家 member.id */
    @Schema(description = "卖家 member.id")
    private Long sellerId;

    public OrderSnapshot() {
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public String getOrderNo() {
        return orderNo;
    }

    public void setOrderNo(String orderNo) {
        this.orderNo = orderNo;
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

    public Long getBuyerId() {
        return buyerId;
    }

    public void setBuyerId(Long buyerId) {
        this.buyerId = buyerId;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public void setSellerId(Long sellerId) {
        this.sellerId = sellerId;
    }
}
