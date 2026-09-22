package com.retrade.trade.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单列表视图（《P0 接口契约》§5 扩展）。
 *
 * <p>聚合 {@code orders} 主表与 {@code order_item} 快照（标题/封面/成交价/数量），
 * 便于前端直接渲染订单卡片，无需再查商品。{@code role} 由服务层按当前用户相对 buyer/seller 计算。</p>
 */
@Schema(description = "订单列表视图")
public class OrderListVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "订单 id")
    private Long id;
    @Schema(description = "业务订单号")
    private String orderNo;
    @Schema(description = "支付流水号（待付款态用于「去支付」）")
    private String paymentNo;
    @Schema(description = "买家 member.id")
    private Long buyerId;
    @Schema(description = "卖家 member.id")
    private Long sellerId;
    @Schema(description = "商品 product.id")
    private Long productId;
    @Schema(description = "订单金额（单价 * 数量）")
    private BigDecimal amount;
    @Schema(description = "订单状态 0待付款 1待发货 2待收货 3已完成 4已取消 5退款中 6已关闭")
    private Integer status;
    @Schema(description = "当前用户相对该订单的角色：buyer / seller")
    private String role;
    @Schema(description = "商品标题快照")
    private String itemTitle;
    @Schema(description = "商品封面快照")
    private String itemCover;
    @Schema(description = "成交单价快照")
    private BigDecimal itemPrice;
    @Schema(description = "购买数量快照")
    private Integer itemQuantity;
    @Schema(description = "下单时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOrderNo() {
        return orderNo;
    }

    public void setOrderNo(String orderNo) {
        this.orderNo = orderNo;
    }

    public String getPaymentNo() {
        return paymentNo;
    }

    public void setPaymentNo(String paymentNo) {
        this.paymentNo = paymentNo;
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

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getItemTitle() {
        return itemTitle;
    }

    public void setItemTitle(String itemTitle) {
        this.itemTitle = itemTitle;
    }

    public String getItemCover() {
        return itemCover;
    }

    public void setItemCover(String itemCover) {
        this.itemCover = itemCover;
    }

    public BigDecimal getItemPrice() {
        return itemPrice;
    }

    public void setItemPrice(BigDecimal itemPrice) {
        this.itemPrice = itemPrice;
    }

    public Integer getItemQuantity() {
        return itemQuantity;
    }

    public void setItemQuantity(Integer itemQuantity) {
        this.itemQuantity = itemQuantity;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
