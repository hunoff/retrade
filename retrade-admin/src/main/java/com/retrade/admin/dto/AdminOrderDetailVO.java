package com.retrade.admin.dto;

import java.io.Serializable;

/**
 * 后台订单详情视图（M4 步骤6，供后台在仲裁前查看纠纷订单）。
 *
 * <p>组合 {@code OrderSnapshot} 与订单状态；避免 retrade-admin 反向依赖交易域 order 表。</p>
 */
public class AdminOrderDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long orderId;
    private String orderNo;
    private Long productId;
    private Integer quantity;
    private Long buyerId;
    private Long sellerId;
    /** 订单状态序数（对齐 OrderStatus：0 待付/1 已付/2 已发/3 完成/4 取消/5 退款中/6 关闭） */
    private Integer status;

    public AdminOrderDetailVO() {
    }

    public AdminOrderDetailVO(Long orderId, String orderNo, Long productId, Integer quantity,
                              Long buyerId, Long sellerId, Integer status) {
        this.orderId = orderId;
        this.orderNo = orderNo;
        this.productId = productId;
        this.quantity = quantity;
        this.buyerId = buyerId;
        this.sellerId = sellerId;
        this.status = status;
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

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
