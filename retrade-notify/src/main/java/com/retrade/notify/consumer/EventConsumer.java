package com.retrade.notify.consumer;

import com.retrade.common.api.NotifyApi;
import com.retrade.common.event.AfterSaleCreatedEvent;
import com.retrade.common.event.OrderCancelledEvent;
import com.retrade.common.event.OrderConfirmedEvent;
import com.retrade.common.event.OrderPaidEvent;
import com.retrade.common.event.OrderShippedEvent;
import com.retrade.common.event.ProductAuditEvent;
import com.retrade.common.event.ReviewCreatedEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 领域事件消费方（M4 步骤3，retrade-notify）。
 *
 * <p>监听 retrade-common 的领域事件，按业务语义生成对应站内信。事件由各自业务模块经
 * {@code RetradeEventPublisher} 发布，同 JVM 进程内由本监听器接收。所有监听均用
 * {@code @TransactionalEventListener(AFTER_COMMIT)}：仅当发布方业务事务成功提交后才生成通知，
 * 避免通知早于业务数据可见或事务回滚后仍能发出（最终一致）。</p>
 */
@Component
public class EventConsumer {

    private final NotifyApi notifyApi;

    public EventConsumer(NotifyApi notifyApi) {
        this.notifyApi = notifyApi;
    }

    /** 评价提交 → 通知被评价人（卖家） */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReviewCreated(ReviewCreatedEvent e) {
        notifyApi.notify(e.getTargetId(), 3, "收到新评价",
                String.format("买家对你的订单 #%d 给出了 %d 星评价", e.getOrderId(), e.getRating()),
                "review", e.getReviewId());
    }

    /** 订单支付成功 → 通知卖家发货 */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderPaid(OrderPaidEvent e) {
        notifyApi.notify(e.getSellerId(), 1, "订单已支付，请尽快发货",
                String.format("订单 #%d 已支付，请尽快安排发货", e.getOrderId()),
                "order", e.getOrderId());
    }

    /** 买家确认收货 → 通知卖家款项已结算 */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderConfirmed(OrderConfirmedEvent e) {
        notifyApi.notify(e.getSellerId(), 1, "订单已完成，款项已结算",
                String.format("订单 #%d 买家已确认收货，款项已结算至你的账户", e.getOrderId()),
                "order", e.getOrderId());
    }

    /** 卖家发货 → 通知买家待收货 */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderShipped(OrderShippedEvent e) {
        notifyApi.notify(e.getBuyerId(), 1, "卖家已发货",
                String.format("订单 #%d 卖家已发货，请注意查收", e.getOrderId()),
                "order", e.getOrderId());
    }

    /** 订单取消 → 通知买卖双方 */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderCancelled(OrderCancelledEvent e) {
        notifyApi.notify(e.getBuyerId(), 1, "订单已取消",
                String.format("订单 #%d 已取消", e.getOrderId()), "order", e.getOrderId());
        notifyApi.notify(e.getSellerId(), 1, "订单已取消",
                String.format("订单 #%d 已取消", e.getOrderId()), "order", e.getOrderId());
    }

    /** 买家发起售后 → 通知卖家处理 */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAfterSaleCreated(AfterSaleCreatedEvent e) {
        String kind = e.getType() == 1 ? "仅退款" : "退货退款";
        notifyApi.notify(e.getSellerId(), 2, "买家发起售后",
                String.format("买家对订单 #%d 发起了%s申请（售后单号 %s）", e.getOrderId(), kind, e.getAfterNo()),
                "after_sale", e.getOrderId());
    }

    /** 商品审核结果 → 通知卖家 */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onProductAudit(ProductAuditEvent e) {
        String result = e.isApproved() ? "审核通过" : "审核未通过";
        notifyApi.notify(e.getSellerId(), 4, "商品审核结果",
                String.format("你的商品 #%d %s", e.getProductId(), result),
                "product", e.getProductId());
    }
}
