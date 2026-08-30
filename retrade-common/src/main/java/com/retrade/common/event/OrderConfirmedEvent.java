package com.retrade.common.event;

/** 买家确认收货，订单完成，触发卖家打款（BR1）。 */
public class OrderConfirmedEvent extends AbstractRetradeEvent {

    private final long orderId;
    private final long buyerId;
    private final long sellerId;

    public OrderConfirmedEvent(Object source, long orderId, long buyerId, long sellerId) {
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
