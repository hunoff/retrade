package com.retrade.common.event;

import org.springframework.context.ApplicationEvent;

/**
 * 闲转领域事件基类（进程内 Spring 事件，单 JVM 一致，不依赖 RabbitMQ）。
 *
 * <p>各业务模块通过 {@link RetradeEventPublisher} 发布，监听方用
 * {@code @EventListener} / {@code @TransactionalEventListener} 消费
 * （如 retrade-notify 据此生成站内信 / 系统通知）。</p>
 */
public abstract class AbstractRetradeEvent extends ApplicationEvent {

    private final long occurredAt = System.currentTimeMillis();

    protected AbstractRetradeEvent(Object source) {
        super(source);
    }

    public long getOccurredAt() {
        return occurredAt;
    }
}
