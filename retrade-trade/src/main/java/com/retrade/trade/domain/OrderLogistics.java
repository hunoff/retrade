package com.retrade.trade.domain;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 物流信息。
 *
 * <p>对应数据库 {@code order_logistics} 表（M0 Flyway V1.00）。一对一 {@code orders.id}，
 * 卖家发货时写入 {@code company} / {@code trackingNo}，买家确认收货时 {@code status} 置 2。</p>
 */
public class OrderLogistics implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long orderId;
    /** 物流公司 */
    private String company;
    /** 运单号 */
    private String trackingNo;
    /** 0 待揽收 1 运输中 2 已签收 */
    private Integer status;
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public String getCompany() {
        return company;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public String getTrackingNo() {
        return trackingNo;
    }

    public void setTrackingNo(String trackingNo) {
        this.trackingNo = trackingNo;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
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
