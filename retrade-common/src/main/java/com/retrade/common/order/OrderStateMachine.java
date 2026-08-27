package com.retrade.common.order;

import java.util.EnumMap;
import java.util.Map;

/**
 * 订单状态机引擎（跨模块复用，置于 retrade-common）。
 *
 * <p>集中维护合法状态跃迁表，任何模块变更订单状态都必须经 {@link #transition(OrderStatus, OrderEvent)}
 * 校验，非法跃迁直接抛 {@link IllegalStateException}，避免散落的 if/else 导致状态错乱。
 * 对应业务规则 BR2（订单状态机）。</p>
 */
public final class OrderStateMachine {

    private static final Map<OrderStatus, Map<OrderEvent, OrderStatus>> TRANSITIONS =
            new EnumMap<>(OrderStatus.class);

    static {
        // 待支付
        TRANSITIONS.put(OrderStatus.PENDING_PAYMENT, Map.of(
                OrderEvent.PAY, OrderStatus.PAID,
                OrderEvent.CANCEL, OrderStatus.CANCELLED,
                OrderEvent.TIMEOUT, OrderStatus.CANCELLED
        ));
        // 已支付（托管中）
        TRANSITIONS.put(OrderStatus.PAID, Map.of(
                OrderEvent.SHIP, OrderStatus.SHIPPED,
                OrderEvent.CANCEL, OrderStatus.REFUNDING,
                OrderEvent.REFUND_DONE, OrderStatus.CLOSED
        ));
        // 已发货
        TRANSITIONS.put(OrderStatus.SHIPPED, Map.of(
                OrderEvent.CONFIRM_RECEIVE, OrderStatus.COMPLETED,
                OrderEvent.APPLY_REFUND, OrderStatus.REFUNDING
        ));
        // 已完成
        TRANSITIONS.put(OrderStatus.COMPLETED, Map.of(
                OrderEvent.APPLY_REFUND, OrderStatus.REFUNDING
        ));
        // 售后/退款中
        TRANSITIONS.put(OrderStatus.REFUNDING, Map.of(
                OrderEvent.REFUND_DONE, OrderStatus.CLOSED
        ));
        // 已取消
        TRANSITIONS.put(OrderStatus.CANCELLED, Map.of(
                OrderEvent.CLOSE, OrderStatus.CLOSED
        ));
        // 已关闭（终态）
        TRANSITIONS.put(OrderStatus.CLOSED, Map.of());
    }

    private OrderStateMachine() {
    }

    /**
     * 计算跃迁后的目标状态；非法跃迁抛异常。
     */
    public static OrderStatus transition(OrderStatus current, OrderEvent event) {
        if (current == null || event == null) {
            throw new IllegalArgumentException("current status and event must not be null");
        }
        Map<OrderEvent, OrderStatus> row = TRANSITIONS.get(current);
        if (row == null || !row.containsKey(event)) {
            throw new IllegalStateException(
                    String.format("非法订单状态跃迁: %s --%s--> ?", current, event));
        }
        return row.get(event);
    }

    /**
     * 是否允许该跃迁（不抛异常，供前置校验使用）。
     */
    public static boolean canTransition(OrderStatus current, OrderEvent event) {
        Map<OrderEvent, OrderStatus> row = TRANSITIONS.get(current);
        return row != null && row.containsKey(event);
    }
}
