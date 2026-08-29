package com.retrade.trade.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 确认收货结果视图。
 */
public class ConfirmReceiveResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long orderId;
    private String orderNo;
    /** 完成后订单状态（3=已完成） */
    private Integer status;
    private LocalDateTime finishedAt;

    public ConfirmReceiveResultVO() {
    }

    public ConfirmReceiveResultVO(Long orderId, String orderNo, Integer status, LocalDateTime finishedAt) {
        this.orderId = orderId;
        this.orderNo = orderNo;
        this.status = status;
        this.finishedAt = finishedAt;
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

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(LocalDateTime finishedAt) {
        this.finishedAt = finishedAt;
    }
}
