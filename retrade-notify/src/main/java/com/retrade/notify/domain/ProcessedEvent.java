package com.retrade.notify.domain;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 事件消费幂等记录（企业级第一关 · 分布式事务幂等防线）。
 *
 * <p>同一领域事件可能因消息代理重投而多次到达，消费前以 {@code event_key} 唯一写入，
 * 已处理过的直接跳过，保证「至少一次投递、恰好一次处理」。</p>
 */
public class ProcessedEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    /** 事件幂等键（如 review:123 / order:45 / aftersale:ASxxx） */
    private String eventKey;
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEventKey() {
        return eventKey;
    }

    public void setEventKey(String eventKey) {
        this.eventKey = eventKey;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
