package com.retrade.common.event;

import org.springframework.context.ApplicationEvent;

/**
 * 发件箱刷新触发器（进程内标记事件）。
 *
 * <p>{@link RetradeEventPublisher} 在写入发件箱行后发布本事件；{@link OutboxRelay} 以
 * {@code AFTER_COMMIT} 监听，于业务事务提交后把待投递行标记已投递（broker 开启时先发消息代理）。</p>
 */
public class OutboxFlushEvent extends ApplicationEvent {

    public OutboxFlushEvent(Object source) {
        super(source);
    }
}
