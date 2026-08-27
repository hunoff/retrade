package com.retrade.common.order;

/**
 * 触发订单状态跃迁的事件枚举。
 * 对应业务规则 BR2（订单状态机）。
 */
public enum OrderEvent {

    /** 支付成功 */
    PAY,
    /** 买家/卖家取消 */
    CANCEL,
    /** 30 分钟未支付超时 */
    TIMEOUT,
    /** 卖家发货 */
    SHIP,
    /** 买家确认收货 */
    CONFIRM_RECEIVE,
    /** 申请售后/退款 */
    APPLY_REFUND,
    /** 售后/退款完成 */
    REFUND_DONE,
    /** 关闭（终态） */
    CLOSE
}
