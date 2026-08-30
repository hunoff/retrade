package com.retrade.common.event;

/** 订单取消（未支付取消/超时取消/已支付退款取消），触发库存回补（BR3）。 */
public class OrderCancelledEvent extends AbstractRetradeEvent {

    private final long orderId;
    private final long buyerId;
    private final long sellerId;

    public OrderCancelledEvent(Object source, long orderId, long buyerId, long sellerId) {
        super(source);
        this.orderId = orderId;
        this.buyerId = buyerId;
        this.sellerId = sellerId;
    }

    public long getOrderId() {
        return orderId;
    }

    public long getBuyerId() {
        return buyerId;
    }

    public long getSellerId() {
        return sellerId;
    }
}
