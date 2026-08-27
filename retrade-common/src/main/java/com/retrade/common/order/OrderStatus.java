package com.retrade.common.order;

/**
 * 订单状态枚举（担保交易托管模型）。
 * 对应业务规则 BR2（订单状态机）。
 */
public enum OrderStatus {

    /** 待支付：下单后、支付前 */
    PENDING_PAYMENT,
    /** 已支付：担保托管中，待卖家发货 */
    PAID,
    /** 已发货：待买家确认收货 */
    SHIPPED,
    /** 已完成：买家确认收货，资金打款给卖家 */
    COMPLETED,
    /** 已取消：未支付取消或支付后退款取消 */
    CANCELLED,
    /** 售后/退款中 */
    REFUNDING,
    /** 已关闭：终态 */
    CLOSED
}
