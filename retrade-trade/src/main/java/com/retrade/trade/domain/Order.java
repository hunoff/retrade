package com.retrade.trade.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单主表。
 *
 * <p>对应数据库 {@code orders} 表（M0 Flyway V1.00）。本期「一单一品」（BR2），
 * {@code productId} 直接挂在主表上。</p>
 *
 * <p>{@code status} 取值与 {@code com.retrade.common.order.OrderStatus} 枚举序数一致：
 * 0 待付款 / 1 已支付(待发货) / 2 已发货(待收货) / 3 已完成 / 4 已取消 / 5 退款中 / 6 已关闭。
 * 状态变更必须走 {@code OrderStateMachine}，禁止直接赋值。</p>
 */
public class Order implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    /** 业务订单号（不暴露自增 id） */
    private String orderNo;
    /** 买家 member.id */
    private Long buyerId;
    /** 卖家 member.id */
    private Long sellerId;
    /** 商品 product.id（一单一品） */
    private Long productId;
    private Integer quantity;
    /** 订单金额 = 单价 * 数量 */
    private BigDecimal amount;
    /** 0 待付款 1 已支付 2 已发货 3 已完成 4 已取消 5 退款中 6 已关闭 */
    private Integer status;
    /** 下单时收货地址快照（JSON） */
    private String addressSnapshot;
    private LocalDateTime paidAt;
    /** 待付款过期时间（BR3 默认 30 分钟） */
    private LocalDateTime expireAt;
    /** 确认收货时间 */
    private LocalDateTime finishedAt;
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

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

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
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

    public String getAddressSnapshot() {
        return addressSnapshot;
    }

    public void setAddressSnapshot(String addressSnapshot) {
        this.addressSnapshot = addressSnapshot;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public LocalDateTime getExpireAt() {
        return expireAt;
    }

    public void setExpireAt(LocalDateTime expireAt) {
        this.expireAt = expireAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(LocalDateTime finishedAt) {
        this.finishedAt = finishedAt;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
