package com.retrade.trade.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 申请售后结果视图（BR2）。
 */
@Schema(description = "申请售后结果视图（BR2）")
public class ApplyRefundResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "orderId")
    private Long orderId;
    @Schema(description = "orderNo")
    private String orderNo;
    /** 售后单号 */
    @Schema(description = "售后单号")
    private String afterNo;
    /** 申请后订单状态（5=退款中） */
    @Schema(description = "申请后订单状态（5=退款中）")
    private Integer status;
    /** 申请退款金额 */
    @Schema(description = "申请退款金额")
    private BigDecimal refundAmount;

    public ApplyRefundResultVO() {
    }

    public ApplyRefundResultVO(Long orderId, String orderNo, String afterNo, Integer status, BigDecimal refundAmount) {
        this.orderId = orderId;
        this.orderNo = orderNo;
        this.afterNo = afterNo;
        this.status = status;
        this.refundAmount = refundAmount;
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

    public String getAfterNo() {
        return afterNo;
    }

    public void setAfterNo(String afterNo) {
        this.afterNo = afterNo;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public BigDecimal getRefundAmount() {
        return refundAmount;
    }

    public void setRefundAmount(BigDecimal refundAmount) {
        this.refundAmount = refundAmount;
    }
}
