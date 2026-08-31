package com.retrade.trade.service.impl;

import com.retrade.common.core.exception.BizException;
import com.retrade.common.event.OrderPaidEvent;
import com.retrade.common.event.RetradeEventPublisher;
import com.retrade.common.order.OrderStatus;
import com.retrade.trade.domain.Order;
import com.retrade.trade.mapper.OrderMapper;
import com.retrade.trade.mapper.OrderStatusLogMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * OrderApiImpl 单元测试：支付回调确认（0→1）、退款完成关单（5→6）、状态/快照读取。
 * 重点验证幂等（已支付直接返回）与非法状态保护。
 */
@ExtendWith(MockitoExtension.class)
class OrderApiImplTest {

    @Mock
    private OrderMapper orderMapper;
    @Mock
    private OrderStatusLogMapper orderStatusLogMapper;
    @Mock
    private RetradeEventPublisher eventPublisher;

    private OrderApiImpl api;

    @BeforeEach
    void setUp() {
        api = new OrderApiImpl(orderMapper, orderStatusLogMapper, eventPublisher);
    }

    @Test
    void confirmPaidTransitionsToPaidAndPublishes() {
        Order o = order(OrderStatus.PENDING_PAYMENT);
        when(orderMapper.selectById(10L)).thenReturn(o);
        when(orderMapper.updateStatus(10L, OrderStatus.PAID.ordinal())).thenReturn(1);

        api.confirmPaid(10L, 1L);

        verify(orderMapper).updateStatus(10L, OrderStatus.PAID.ordinal());
        verify(orderStatusLogMapper).insert(any());
        verify(eventPublisher).publish(any(OrderPaidEvent.class));
    }

    @Test
    void confirmPaidIsIdempotentWhenAlreadyPaid() {
        Order o = order(OrderStatus.PAID);
        when(orderMapper.selectById(10L)).thenReturn(o);

        api.confirmPaid(10L, 1L);

        verify(orderMapper, never()).updateStatus(any(), anyInt());
    }

    @Test
    void confirmPaidRejectsMissingOrder() {
        when(orderMapper.selectById(10L)).thenReturn(null);
        assertCode("A3001", () -> api.confirmPaid(10L, 1L));
    }

    @Test
    void confirmPaidRejectsWrongBuyer() {
        Order o = order(OrderStatus.PENDING_PAYMENT);
        o.setBuyerId(99L);
        when(orderMapper.selectById(10L)).thenReturn(o);
        assertCode("A3002", () -> api.confirmPaid(10L, 1L));
    }

    /**
     * 幂等守卫是 {@code current >= PAID}，因此已取消(4) / 已关闭(6) 等越过支付态的订单
     * 同样直接返回，不会重复推进状态。
     */
    @Test
    void confirmPaidSkipsOrderAlreadyPastPayment() {
        when(orderMapper.selectById(10L)).thenReturn(order(OrderStatus.CANCELLED));

        api.confirmPaid(10L, 1L);

        verify(orderMapper, never()).updateStatus(any(), anyInt());
    }

    /** 脏数据防御：负状态（小于 PAID 且越界）走未知状态分支 */
    @Test
    void confirmPaidRejectsUnknownStatus() {
        Order o = order(OrderStatus.PENDING_PAYMENT);
        o.setStatus(-1);
        when(orderMapper.selectById(10L)).thenReturn(o);
        assertCode("A3003", () -> api.confirmPaid(10L, 1L));
    }

    @Test
    void refundDoneClosesRefundingOrder() {
        Order o = order(OrderStatus.REFUNDING);
        when(orderMapper.selectById(10L)).thenReturn(o);
        when(orderMapper.updateStatus(10L, OrderStatus.CLOSED.ordinal())).thenReturn(1);

        api.refundDone(10L);

        verify(orderMapper).updateStatus(10L, OrderStatus.CLOSED.ordinal());
        verify(orderStatusLogMapper).insert(any());
    }

    @Test
    void refundDoneIsIdempotentWhenAlreadyClosed() {
        Order o = order(OrderStatus.CLOSED);
        when(orderMapper.selectById(10L)).thenReturn(o);

        api.refundDone(10L);

        verify(orderMapper, never()).updateStatus(any(), anyInt());
    }

    @Test
    void refundDoneRejectsNonRefundingOrder() {
        Order o = order(OrderStatus.COMPLETED);
        when(orderMapper.selectById(10L)).thenReturn(o);
        assertCode("A3003", () -> api.refundDone(10L));
    }

    @Test
    void refundDoneRejectsMissingOrder() {
        when(orderMapper.selectById(10L)).thenReturn(null);
        assertCode("A3001", () -> api.refundDone(10L));
    }

    @Test
    void getStatusReturnsNullForBlankOrMissing() {
        assertNull(api.getStatus(null));
        when(orderMapper.selectById(10L)).thenReturn(null);
        assertNull(api.getStatus(10L));
    }

    @Test
    void getStatusReturnsCurrentStatus() {
        when(orderMapper.selectById(10L)).thenReturn(order(OrderStatus.SHIPPED));
        assertEquals(OrderStatus.SHIPPED.ordinal(), api.getStatus(10L));
    }

    @Test
    void getSnapshotReturnsNullForBlankOrMissing() {
        assertNull(api.getSnapshot(null));
        when(orderMapper.selectById(10L)).thenReturn(null);
        assertNull(api.getSnapshot(10L));
    }

    @Test
    void getSnapshotMapsCoreFields() {
        Order o = order(OrderStatus.PAID);
        o.setOrderNo("NO1");
        o.setProductId(5L);
        o.setQuantity(2);
        when(orderMapper.selectById(10L)).thenReturn(o);

        var snapshot = api.getSnapshot(10L);

        assertEquals(10L, snapshot.getOrderId());
        assertEquals("NO1", snapshot.getOrderNo());
        assertEquals(5L, snapshot.getProductId());
        assertEquals(Integer.valueOf(2), snapshot.getQuantity());
        assertEquals(1L, snapshot.getBuyerId());
        assertEquals(2L, snapshot.getSellerId());
    }

    private void assertCode(String expected, Runnable action) {
        BizException ex = assertThrows(BizException.class, action::run);
        assertEquals(expected, ex.getCode(),
                () -> "期望错误码 " + expected + "，实际 " + ex.getCode() + "：" + ex.getMsg());
    }

    private Order order(OrderStatus status) {
        Order o = new Order();
        o.setId(10L);
        o.setBuyerId(1L);
        o.setSellerId(2L);
        o.setProductId(5L);
        o.setQuantity(1);
        o.setStatus(status.ordinal());
        return o;
    }
}
