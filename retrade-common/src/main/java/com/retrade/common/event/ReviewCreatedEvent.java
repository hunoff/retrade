package com.retrade.common.event;

/** 评价提交成功，触发双方信用分调整（BR5）与通知。 */
public class ReviewCreatedEvent extends AbstractRetradeEvent {

    private final long reviewId;
    private final long orderId;
    private final long productId;
    private final long reviewerId;
    private final long targetId;
    private final int rating;

    public ReviewCreatedEvent(Object source, long reviewId, long orderId, long productId,
                             long reviewerId, long targetId, int rating) {
        super(source);
        this.reviewId = reviewId;
        this.orderId = orderId;
        this.productId = productId;
        this.reviewerId = reviewerId;
        this.targetId = targetId;
        this.rating = rating;
    }

    public long getReviewId() {
        return reviewId;
    }

    public long getOrderId() {
        return orderId;
    }

    public long getProductId() {
        return productId;
    }

    public long getReviewerId() {
        return reviewerId;
    }

    public long getTargetId() {
        return targetId;
    }

    public int getRating() {
        return rating;
    }
}
