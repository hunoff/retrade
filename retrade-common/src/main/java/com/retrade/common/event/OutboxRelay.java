package com.retrade.common.event;

import com.retrade.common.mapper.OutboxEventMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

/**
 * 事务发件箱中继（企业级第一关 · 分布式事务 / 可靠消息最终一致性）。
 *
 * <p>业务事务提交后（{@code AFTER_COMMIT} 监听 {@link OutboxFlushEvent}）把发件箱待投递行处理掉：
 * <ul>
 *   <li>默认（broker 关闭）：仅标记已投递，事件已由 {@link RetradeEventPublisher} 进程内直接发布；</li>
 *   <li>broker 开启：把事件 JSON 发往 RabbitMQ 主题交换机（多实例消费）；若代理暂不可用则回退进程内重放；</li>
 *   <li>投递失败保留 NEW，由 {@code @Scheduled} 兜底轮询重试（仅 broker 模式）。</li>
 * </ul>
 * 交换机固定为 {@code retrade.events}（Topic），routingKey = 事件类型简单名。</p>
 */
@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);
    /** 事件主题交换机（RabbitMQ 中需存在，或由 RetradeEventConfig 自动声明） */
    public static final String EXCHANGE = "retrade.events";

    private final OutboxEventMapper outboxMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectProvider<RabbitTemplate> rabbitTemplateProvider;
    private final boolean brokerEnabled;

    public OutboxRelay(OutboxEventMapper outboxMapper, ApplicationEventPublisher eventPublisher,
                       ObjectProvider<RabbitTemplate> rabbitTemplateProvider,
                       @Value("${retrade.event.broker-enabled:false}") boolean brokerEnabled) {
        this.outboxMapper = outboxMapper;
        this.eventPublisher = eventPublisher;
        this.rabbitTemplateProvider = rabbitTemplateProvider;
        this.brokerEnabled = brokerEnabled;
    }

    /** 业务事务提交后触发：标记已投递（broker 开启时先投递代理） */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void flush(OutboxFlushEvent event) {
        flushNew();
    }

    /** 兜底轮询：仅 broker 模式启用，处理失败重试与多实例转发 */
    @Scheduled(fixedDelay = 5000)
    public void scheduledFlush() {
        if (!brokerEnabled) {
            return;
        }
        flushNew();
    }

    private void flushNew() {
        List<OutboxEvent> news = outboxMapper.selectNew(200);
        if (news.isEmpty()) {
            return;
        }
        for (OutboxEvent ob : news) {
            try {
                if (brokerEnabled) {
                    RabbitTemplate rt = rabbitTemplateProvider.getIfAvailable();
                    if (rt != null) {
                        rt.convertAndSend(EXCHANGE, ob.getEventType(), ob.getPayloadJson());
                    } else {
                        // 代理不可用：回退进程内重放（保证不丢）
                        eventPublisher.publishEvent(EventSerializer.fromJson(ob.getPayloadJson()));
                    }
                }
                outboxMapper.markSent(ob.getId());
            } catch (Exception ex) {
                log.error("发件箱投递失败，保留待重试 id={}", ob.getId(), ex);
            }
        }
    }
}
