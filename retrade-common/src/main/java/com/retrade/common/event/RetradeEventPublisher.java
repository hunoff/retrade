package com.retrade.common.event;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * 领域事件发布器（对 {@link ApplicationEventPublisher} 的轻封装）。
 *
 * <p>统一发布 {@link AbstractRetradeEvent} 子类，便于各模块解耦发布、后续若需切换到
 * MQ 只需替换实现。监听方在各自模块用 {@code @EventListener} 接收。</p>
 */
@Component
public class RetradeEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;

    public RetradeEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
        this.applicationEventPublisher = applicationEventPublisher;
    }

    public void publish(AbstractRetradeEvent event) {
        applicationEventPublisher.publishEvent(event);
    }
}
