package com.retrade.common.event;

/** 买家发起售后（退款/退货退款），触发卖家/平台处理通知。 */
public class AfterSaleCreatedEvent extends AbstractRetradeEvent {

    private final String afterNo;
    private final long orderId;
    private final long buyerId;
    private final long sellerId;
    private final int type;

    public AfterSaleCreatedEvent(Object source, String afterNo, long orderId, long buyerId, long sellerId, int type) {
        super(source);
        this.afterNo = afterNo;
        this.orderId = orderId;
        this.buyerId = buyerId;
        this.sellerId = sellerId;
        this.type = type;
    }

    public String getAfterNo() {
        return afterNo;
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

    public int getType() {
        return type;
    }
}
