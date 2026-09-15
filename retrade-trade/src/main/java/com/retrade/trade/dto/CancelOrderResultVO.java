package com.retrade.trade.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * 取消订单结果视图。
 */
@Schema(description = "取消订单结果视图")
public class CancelOrderResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "orderId")
    private Long orderId;
    @Schema(description = "orderNo")
    private String orderNo;
    /** 取消后订单状态（4=已取消） */
    @Schema(description = "取消后订单状态（4=已取消）")
    private Integer status;

    public CancelOrderResultVO() {
    }

    public CancelOrderResultVO(Long orderId, String orderNo, Integer status) {
        this.orderId = orderId;
        this.orderNo = orderNo;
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

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
