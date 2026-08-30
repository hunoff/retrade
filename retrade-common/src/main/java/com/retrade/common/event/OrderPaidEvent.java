package com.retrade.common.event;

/** 订单支付成功（担保交易落账，待发货）。携带买卖方用于通知。 */
public class OrderPaidEvent extends AbstractRetradeEvent {

    private final long orderId;
    private final long buyerId;
    private final long sellerId;

    public OrderPaidEvent(Object source, long orderId, long buyerId, long sellerId) {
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
