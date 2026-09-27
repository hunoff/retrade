package com.retrade.notify.consumer;

import com.retrade.common.event.AfterSaleCreatedEvent;
import com.retrade.common.event.EventSerializer;
import com.retrade.common.event.OrderCancelledEvent;
import com.retrade.common.event.OrderConfirmedEvent;
import com.retrade.common.event.OrderPaidEvent;
import com.retrade.common.event.OrderShippedEvent;
import com.retrade.common.event.OutboxRelay;
import com.retrade.common.event.ProductAuditEvent;
import com.retrade.common.event.ReviewCreatedEvent;
import com.retrade.notify.mapper.ProcessedEventMapper;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 领域事件消费方（企业级第一关改造：消费幂等 + broker 模式）。
 *
 * <p>监听 retrade-common 的领域事件，按业务语义生成站内信。所有监听均用
 * {@code @TransactionalEventListener(AFTER_COMMIT)}：仅当发布方业务事务成功提交后才生成通知。</p>
 *
 * <p>幂等：每个事件以稳定 {@code event_key} 写入 {@code processed_event}（INSERT IGNORE + 唯一键），
 * 重投直接跳过（配合 broker 模式的「至少一次投递」实现「恰好一次处理」）。</p>
 *
 * <p>broker 模式（retrade.event.broker-enabled=true）：{@link #onBrokerMessage} 从 RabbitMQ 接收事件 JSON
 * 并进程内重放，复用下方 @TransactionalEventListener 处理逻辑，无需重复编写——此时发件箱中继负责跨实例投递。</p>
 */
@Component
public class EventConsumer {

    private final com.retrade.common.api.NotifyApi notifyApi;
    private final ProcessedEventMapper processedEventMapper;
    private final ApplicationEventPublisher eventPublisher;

    public EventConsumer(com.retrade.common.api.NotifyApi notifyApi,
                         ProcessedEventMapper processedEventMapper,
                         ApplicationEventPublisher eventPublisher) {
        this.notifyApi = notifyApi;
        this.processedEventMapper = processedEventMapper;
        this.eventPublisher = eventPublisher;
    }

    /** 领取事件处理权：首次返回 true，重复（重投）返回 false */
    private boolean claimed(String eventKey) {
        return processedEventMapper.markIfAbsent(eventKey) == 1;
    }

    /** 评价提交 → 通知被评价人（卖家） */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReviewCreated(ReviewCreatedEvent e) {
        if (!claimed("review:" + e.getReviewId())) {
            return;
        }
        notifyApi.notify(e.getTargetId(), 3, "收到新评价",
                String.format("买家对你的订单 #%d 给出了 %d 星评价", e.getOrderId(), e.getRating()),
                "review", e.getReviewId());
    }

    /** 订单支付成功 → 通知卖家发货 */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderPaid(OrderPaidEvent e) {
        if (!claimed("order:" + e.getOrderId() + ":paid")) {
            return;
        }
        notifyApi.notify(e.getSellerId(), 1, "订单已支付，请尽快发货",
                String.format("订单 #%d 已支付，请尽快安排发货", e.getOrderId()),
                "order", e.getOrderId());
    }

    /** 买家确认收货 → 通知卖家款项已结算 */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderConfirmed(OrderConfirmedEvent e) {
        if (!claimed("order:" + e.getOrderId() + ":confirmed")) {
            return;
        }
        notifyApi.notify(e.getSellerId(), 1, "订单已完成，款项已结算",
                String.format("订单 #%d 买家已确认收货，款项已结算至你的账户", e.getOrderId()),
                "order", e.getOrderId());
    }

    /** 卖家发货 → 通知买家待收货 */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderShipped(OrderShippedEvent e) {
        if (!claimed("order:" + e.getOrderId() + ":shipped")) {
            return;
        }
        notifyApi.notify(e.getBuyerId(), 1, "卖家已发货",
                String.format("订单 #%d 卖家已发货，请注意查收", e.getOrderId()),
                "order", e.getOrderId());
    }

    /** 订单取消 → 通知买卖双方 */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderCancelled(OrderCancelledEvent e) {
        if (!claimed("order:" + e.getOrderId() + ":cancelled")) {
            return;
        }
        notifyApi.notify(e.getBuyerId(), 1, "订单已取消",
                String.format("订单 #%d 已取消", e.getOrderId()), "order", e.getOrderId());
        notifyApi.notify(e.getSellerId(), 1, "订单已取消",
                String.format("订单 #%d 已取消", e.getOrderId()), "order", e.getOrderId());
    }

    /** 买家发起售后 → 通知卖家处理 */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAfterSaleCreated(AfterSaleCreatedEvent e) {
        if (!claimed("aftersale:" + e.getAfterNo())) {
            return;
        }
        String kind = e.getType() == 1 ? "仅退款" : "退货退款";
        notifyApi.notify(e.getSellerId(), 2, "买家发起售后",
                String.format("买家对订单 #%d 发起了%s申请（售后单号 %s）", e.getOrderId(), kind, e.getAfterNo()),
                "after_sale", e.getOrderId());
    }

    /** 商品审核结果 → 通知卖家 */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onProductAudit(ProductAuditEvent e) {
        if (!claimed("audit:" + e.getProductId())) {
            return;
        }
        String result = e.isApproved() ? "审核通过" : "审核未通过";
        notifyApi.notify(e.getSellerId(), 4, "商品审核结果",
                String.format("你的商品 #%d %s", e.getProductId(), result),
                "product", e.getProductId());
    }

    /**
     * broker 模式入口：从 RabbitMQ 接收事件 JSON 并进程内重放，复用上方 @TransactionalEventListener 处理逻辑。
     * 仅当 retrade.event.broker-enabled=true 时注册（测试/默认进程内模式不创建监听容器，避免无代理连接报错）。
     */
    @RabbitListener(bindings = @QueueBinding(
            exchange = @Exchange(name = OutboxRelay.EXCHANGE, type = "topic"),
            key = "#",
            value = @Queue(name = "retrade.notify", durable = "true")))
    @ConditionalOnProperty(name = "retrade.event.broker-enabled", havingValue = "true")
    @Transactional
    public void onBrokerMessage(String payloadJson) {
        // broker 模式：事件已由发件箱中继可靠投递到 RabbitMQ，此处消费并进程内重放。
        // 必须处于事务中（@Transactional），否则下方 @TransactionalEventListener(AFTER_COMMIT)
        // 处理器在无活动事务时不会被触发（事件被丢弃），通知将永远无法生成。
        eventPublisher.publishEvent(EventSerializer.fromJson(payloadJson));
    }
}
