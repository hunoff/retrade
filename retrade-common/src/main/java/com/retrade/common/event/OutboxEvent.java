package com.retrade.common.event;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 事务发件箱事件行（企业级第一关 · 分布式事务 / 可靠消息最终一致性）。
 *
 * <p>与业务数据在「同一数据库事务」内写入，保证：事件不丢失（即使进程在提交后崩溃，发件箱仍在库）、
 * 可被中继可靠投递给消息代理（多实例消费），是跨模块最终一致性的标准做法。
 * 状态：0 待投递(NEW) / 1 已投递(SENT)。</p>
 */
public class OutboxEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    /** 聚合类型（如 order / product / review / after_sale） */
    private String aggregateType;
    /** 聚合 id（用于按聚合维度排查） */
    private Long aggregateId;
    /** 事件类型（简单类名，如 OrderConfirmedEvent） */
    private String eventType;
    /** 事件业务字段 JSON（由 EventSerializer 序列化/反序列化） */
    private String payloadJson;
    /** 0 待投递 / 1 已投递 */
    private int status;
    private LocalDateTime createdAt;
    private LocalDateTime sentAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAggregateType() {
        return aggregateType;
    }

    public void setAggregateType(String aggregateType) {
        this.aggregateType = aggregateType;
    }

    public Long getAggregateId() {
        return aggregateId;
    }

    public void setAggregateId(Long aggregateId) {
        this.aggregateId = aggregateId;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public String getPayloadJson() {
        return payloadJson;
    }

    public void setPayloadJson(String payloadJson) {
        this.payloadJson = payloadJson;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }

    public void setSentAt(LocalDateTime sentAt) {
        this.sentAt = sentAt;
    }
}
