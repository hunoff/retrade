package com.retrade.trade.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * 卖家发货请求（《P0 接口契约》§5.x）。
 *
 * <p>物流公司 {@code company} 与运单号 {@code trackingNo} 由卖家填写，发货后写入
 * {@code order_logistics} 并将订单置为「待收货」。</p>
 */
@Schema(description = "卖家发货请求")
public class ShipRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 物流公司 */
    @Schema(description = "物流公司（如 顺丰、圆通），必填")
    private String company;

    /** 运单号 */
    @Schema(description = "运单号，必填")
    private String trackingNo;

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
}
