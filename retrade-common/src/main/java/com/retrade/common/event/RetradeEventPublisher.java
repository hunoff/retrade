package com.retrade.common.event;

import com.retrade.common.mapper.OutboxEventMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 领域事件发布器（企业级第一关改造：事务发件箱）。
 *
 * <p>改造前：直接 {@code ApplicationEventPublisher.publishEvent}（进程内、提交后触发、不持久化、不可跨实例）。</p>
 * <p>改造后：
 * <ol>
 *   <li>与业务数据「同一数据库事务」写入 {@code outbox_event}（不丢、可重投、可跨实例消费）；</li>
 *   <li>broker 关闭（默认）：事件仍进程内直接发布（与改造前行为一致，测试无感）；</li>
 *   <li>broker 开启：不进程内发布，交由 {@link OutboxRelay} 投递 RabbitMQ（多实例可靠消费）；</li>
 *   <li>发布 {@link OutboxFlushEvent} 触发中继在提交后标记已投递。</li>
 * </ol>
 * 这是「可靠消息最终一致性」的标准落地，使模块间事件具备跨实例与崩溃恢复能力。</p>
 */
@Component
public class RetradeEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;
    private final OutboxEventMapper outboxMapper;
    private final boolean brokerEnabled;

    public RetradeEventPublisher(ApplicationEventPublisher applicationEventPublisher,
                                 OutboxEventMapper outboxMapper,
                                 @Value("${retrade.event.broker-enabled:false}") boolean brokerEnabled) {
        this.applicationEventPublisher = applicationEventPublisher;
        this.outboxMapper = outboxMapper;
        this.brokerEnabled = brokerEnabled;
    }

    public void publish(AbstractRetradeEvent event) {
        // 1. 同事务落库发件箱（持久化 + 可重投）
        OutboxEvent ob = new OutboxEvent();
        ob.setAggregateType(EventSerializer.aggregateType(event));
        ob.setAggregateId(EventSerializer.aggregateId(event));
        ob.setEventType(event.getClass().getSimpleName());
        ob.setPayloadJson(EventSerializer.toJson(event));
        ob.setStatus(0);
        ob.setCreatedAt(LocalDateTime.now());
        outboxMapper.insert(ob);

        // 2. 进程内投递（默认）：与改造前一致；broker 模式交由中继发代理，避免重复投递
        if (!brokerEnabled) {
            applicationEventPublisher.publishEvent(event);
        }
        // 3. 触发中继在事务提交后标记已投递（broker 模式同时完成代理投递）
        applicationEventPublisher.publishEvent(new OutboxFlushEvent(this));
    }
}
