package com.retrade.common.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.retrade.common.core.exception.BizException;

/**
 * 领域事件序列化器（事务发件箱 / 消息代理共用）。
 *
 * <p>仅序列化事件的「业务字段」为 JSON（不序列化 Spring {@code ApplicationEvent.source}，避免把
 * 业务 Bean 误序列化进发件箱）。反序列化用于 broker 投递后由中继重建事件并进程内重放，保证
 * {@code EventConsumer} 的处理逻辑单份复用。</p>
 */
public final class EventSerializer {

    private static final ObjectMapper M = new ObjectMapper();

    private EventSerializer() {
    }

    /** 事件 → JSON（含 eventType + 业务字段） */
    public static String toJson(AbstractRetradeEvent e) {
        try {
            ObjectNode n = M.createObjectNode();
            n.put("eventType", e.getClass().getSimpleName());
            if (e instanceof OrderPaidEvent ev) {
                putOrder(n, ev.getOrderId(), ev.getBuyerId(), ev.getSellerId());
            } else if (e instanceof OrderConfirmedEvent ev) {
                putOrder(n, ev.getOrderId(), ev.getBuyerId(), ev.getSellerId());
            } else if (e instanceof OrderShippedEvent ev) {
                putOrder(n, ev.getOrderId(), ev.getBuyerId(), ev.getSellerId());
            } else if (e instanceof OrderCancelledEvent ev) {
                putOrder(n, ev.getOrderId(), ev.getBuyerId(), ev.getSellerId());
            } else if (e instanceof AfterSaleCreatedEvent ev) {
                n.put("afterNo", ev.getAfterNo());
                n.put("orderId", ev.getOrderId());
                n.put("buyerId", ev.getBuyerId());
                n.put("sellerId", ev.getSellerId());
                n.put("type", ev.getType());
            } else if (e instanceof ReviewCreatedEvent ev) {
                n.put("reviewId", ev.getReviewId());
                n.put("orderId", ev.getOrderId());
                n.put("productId", ev.getProductId());
                n.put("reviewerId", ev.getReviewerId());
                n.put("targetId", ev.getTargetId());
                n.put("rating", ev.getRating());
            } else if (e instanceof ProductAuditEvent ev) {
                n.put("productId", ev.getProductId());
                n.put("sellerId", ev.getSellerId());
                n.put("action", ev.getAction());
                n.put("approved", ev.isApproved());
            } else {
                throw new BizException(com.retrade.common.core.enums.ErrorCode.SERVER_ERROR,
                        "未知领域事件类型，无法序列化: " + e.getClass().getSimpleName());
            }
            return M.writeValueAsString(n);
        } catch (Exception ex) {
            throw new BizException(com.retrade.common.core.enums.ErrorCode.SERVER_ERROR, "事件序列化失败: " + ex.getMessage());
        }
    }

    private static void putOrder(ObjectNode n, long orderId, long buyerId, long sellerId) {
        n.put("orderId", orderId);
        n.put("buyerId", buyerId);
        n.put("sellerId", sellerId);
    }

    /** 聚合类型（用于发件箱维度归类） */
    public static String aggregateType(AbstractRetradeEvent e) {
        if (e instanceof ProductAuditEvent) {
            return "product";
        }
        if (e instanceof ReviewCreatedEvent) {
            return "review";
        }
        if (e instanceof AfterSaleCreatedEvent) {
            return "after_sale";
        }
        return "order";
    }

    /** 聚合 id（用于发件箱维度归类） */
    public static Long aggregateId(AbstractRetradeEvent e) {
        if (e instanceof ProductAuditEvent ev) {
            return ev.getProductId();
        }
        if (e instanceof ReviewCreatedEvent ev) {
            return ev.getReviewId();
        }
        if (e instanceof AfterSaleCreatedEvent ev) {
            return ev.getOrderId();
        }
        if (e instanceof OrderPaidEvent ev) {
            return ev.getOrderId();
        }
        if (e instanceof OrderConfirmedEvent ev) {
            return ev.getOrderId();
        }
        if (e instanceof OrderShippedEvent ev) {
            return ev.getOrderId();
        }
        if (e instanceof OrderCancelledEvent ev) {
            return ev.getOrderId();
        }
        return null;
    }

    /** JSON → 事件（source 固定为 "outbox-relay"，供进程内重放） */
    public static AbstractRetradeEvent fromJson(String json) {
        try {
            com.fasterxml.jackson.databind.JsonNode n = M.readTree(json);
            String type = n.get("eventType").asText();
            return switch (type) {
                case "OrderPaidEvent" ->
                        new OrderPaidEvent("outbox-relay", n.get("orderId").asLong(), n.get("buyerId").asLong(), n.get("sellerId").asLong());
                case "OrderConfirmedEvent" ->
                        new OrderConfirmedEvent("outbox-relay", n.get("orderId").asLong(), n.get("buyerId").asLong(), n.get("sellerId").asLong());
                case "OrderShippedEvent" ->
                        new OrderShippedEvent("outbox-relay", n.get("orderId").asLong(), n.get("buyerId").asLong(), n.get("sellerId").asLong());
                case "OrderCancelledEvent" ->
                        new OrderCancelledEvent("outbox-relay", n.get("orderId").asLong(), n.get("buyerId").asLong(), n.get("sellerId").asLong());
                case "AfterSaleCreatedEvent" ->
                        new AfterSaleCreatedEvent("outbox-relay", n.get("afterNo").asText(), n.get("orderId").asLong(),
                                n.get("buyerId").asLong(), n.get("sellerId").asLong(), n.get("type").asInt());
                case "ReviewCreatedEvent" ->
                        new ReviewCreatedEvent("outbox-relay", n.get("reviewId").asLong(), n.get("orderId").asLong(), n.get("productId").asLong(),
                                n.get("reviewerId").asLong(), n.get("targetId").asLong(), n.get("rating").asInt());
                case "ProductAuditEvent" ->
                        new ProductAuditEvent("outbox-relay", n.get("productId").asLong(), n.get("sellerId").asLong(),
                                n.get("action").asText(), n.get("approved").asBoolean());
                default -> throw new BizException(com.retrade.common.core.enums.ErrorCode.SERVER_ERROR, "未知事件类型: " + type);
            };
        } catch (Exception ex) {
            throw new BizException(com.retrade.common.core.enums.ErrorCode.SERVER_ERROR, "事件反序列化失败: " + ex.getMessage());
        }
    }
}
