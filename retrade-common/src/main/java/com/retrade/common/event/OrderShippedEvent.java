package com.retrade.common.event;

/** 卖家发货（担保交易进入待收货）。携带买卖方用于通知。 */
public class OrderShippedEvent extends AbstractRetradeEvent {

    private final long orderId;
    private final long buyerId;
    private final long sellerId;

    public OrderShippedEvent(Object source, long orderId, long buyerId, long sellerId) {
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
