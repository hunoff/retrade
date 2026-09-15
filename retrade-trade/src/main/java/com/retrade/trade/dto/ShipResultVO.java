package com.retrade.trade.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 卖家发货结果视图。
 */
@Schema(description = "卖家发货结果视图")
public class ShipResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "orderId")
    private Long orderId;
    @Schema(description = "orderNo")
    private String orderNo;
    /** 发货后订单状态（2=待收货） */
    @Schema(description = "发货后订单状态（2=待收货）")
    private Integer status;
    @Schema(description = "shippedAt")
    private LocalDateTime shippedAt;

    public ShipResultVO() {
    }

    public ShipResultVO(Long orderId, String orderNo, Integer status, LocalDateTime shippedAt) {
        this.orderId = orderId;
        this.orderNo = orderNo;
        this.status = status;
        this.shippedAt = shippedAt;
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

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getShippedAt() {
        return shippedAt;
    }

    public void setShippedAt(LocalDateTime shippedAt) {
        this.shippedAt = shippedAt;
    }
}
