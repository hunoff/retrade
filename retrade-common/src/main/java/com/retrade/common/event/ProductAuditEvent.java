package com.retrade.common.event;

/** 商品审核结果（通过/下架/封禁），触发卖家通知。 */
public class ProductAuditEvent extends AbstractRetradeEvent {

    private final long productId;
    private final long sellerId;
    private final String action;
    private final boolean approved;

    public ProductAuditEvent(Object source, long productId, long sellerId, String action, boolean approved) {
        super(source);
        this.productId = productId;
        this.sellerId = sellerId;
        this.action = action;
        this.approved = approved;
    }

    public long getProductId() {
        return productId;
    }

    public long getSellerId() {
        return sellerId;
    }

    public String getAction() {
        return action;
    }

    public boolean isApproved() {
        return approved;
    }
}
