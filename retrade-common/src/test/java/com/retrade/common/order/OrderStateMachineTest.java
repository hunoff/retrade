package com.retrade.common.order;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 订单状态机纯逻辑测试（BR2）：验证合法跃迁与非法跃迁抛异常。
 */
class OrderStateMachineTest {

    @Test
    void pendingPayTransitionsToPaid() {
        assertEquals(OrderStatus.PAID,
                OrderStateMachine.transition(OrderStatus.PENDING_PAYMENT, OrderEvent.PAY));
    }

    @Test
    void shippedConfirmReceiveTransitionsToCompleted() {
        assertEquals(OrderStatus.COMPLETED,
                OrderStateMachine.transition(OrderStatus.SHIPPED, OrderEvent.CONFIRM_RECEIVE));
    }

    @Test
    void refundingRefundDoneTransitionsToClosed() {
        assertEquals(OrderStatus.CLOSED,
                OrderStateMachine.transition(OrderStatus.REFUNDING, OrderEvent.REFUND_DONE));
    }

    @Test
    void illegalTransitionThrowsIllegalState() {
        // 已支付订单不能直接确认收货（须先发货）
        assertThrows(IllegalStateException.class,
                () -> OrderStateMachine.transition(OrderStatus.PAID, OrderEvent.CONFIRM_RECEIVE));
    }

    @Test
    void nullArgumentsThrow() {
        assertThrows(IllegalArgumentException.class,
                () -> OrderStateMachine.transition(null, OrderEvent.PAY));
    }
}
