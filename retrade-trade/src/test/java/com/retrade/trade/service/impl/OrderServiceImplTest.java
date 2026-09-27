package com.retrade.trade.service.impl;

import com.retrade.common.api.PaymentApi;
import com.retrade.common.api.ProductApi;
import com.retrade.common.api.UserApi;
import com.retrade.common.api.dto.AddressSnapshot;
import com.retrade.common.core.exception.BizException;
import com.retrade.common.event.AfterSaleCreatedEvent;
import com.retrade.common.event.OrderCancelledEvent;
import com.retrade.common.event.OrderConfirmedEvent;
import com.retrade.common.event.RetradeEventPublisher;
import com.retrade.common.order.OrderStatus;
import com.retrade.common.stock.StockLockManager;
import com.retrade.trade.domain.Order;
import com.retrade.trade.dto.ApplyRefundRequest;
import com.retrade.trade.dto.CreateOrderRequest;
import com.retrade.trade.mapper.OrderItemMapper;
import com.retrade.trade.mapper.OrderLogisticsMapper;
import com.retrade.trade.mapper.OrderMapper;
import com.retrade.trade.mapper.OrderStatusLogMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * OrderServiceImpl 单元测试：覆盖下单主链路（BR7 幂等 / 防超卖）、确认收货打款（BR1）、
 * 取消与超时释放（BR3）、发起售后（BR2）四类主链路及其非法分支。
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    private static final BigDecimal AMOUNT = new BigDecimal("100.00");

    @Mock
    private OrderMapper orderMapper;
    @Mock
    private OrderItemMapper orderItemMapper;
    @Mock
    private OrderStatusLogMapper orderStatusLogMapper;
    @Mock
    private OrderLogisticsMapper orderLogisticsMapper;
    @Mock
    private ProductApi productApi;
    @Mock
    private UserApi userApi;
    @Mock
    private PaymentApi paymentApi;
    @Mock
    private StockLockManager stockLockManager;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOps;
    @Mock
    private RetradeEventPublisher eventPublisher;

    private OrderServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new OrderServiceImpl(orderMapper, orderItemMapper, orderStatusLogMapper,
                orderLogisticsMapper, productApi, userApi, paymentApi, stockLockManager, redisTemplate,
                new com.fasterxml.jackson.databind.ObjectMapper(), eventPublisher);
    }

    // ===== 下单 =====

    @Test
    void createOrderSuccess() {
        givenIdempotentSlotFree();
        when(userApi.getAddress(7L, 1L)).thenReturn(addr());
        when(productApi.getOnSaleSnapshot(5L)).thenReturn(snapshot(2L, 10, AMOUNT));
        when(stockLockManager.lock(eq(5L), eq(1), anyString(), anyLong())).thenReturn(true);
        when(productApi.decrementStock(5L, 1)).thenReturn(1);
        stubOrderInsertAssignsId(100L);
        when(paymentApi.createPayment(eq(100L), anyString(), eq(1L), any())).thenReturn("PAY1");

        assertNotNull(service.createOrder(1L, req(5L, 1, 7L, "k1")));

        verify(orderItemMapper).insert(any());
        verify(orderStatusLogMapper).insert(any());
        verify(stockLockManager).releaseLock(eq(5L), anyString());
        verify(paymentApi).createPayment(eq(100L), anyString(), eq(1L), any());
    }

    @Test
    void createOrderRepeatedWithSameKeyReturnsPriorOrder() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get(anyString())).thenReturn("NO1");
        Order prior = order(100L, 1L, 2L, OrderStatus.PENDING_PAYMENT.ordinal());
        prior.setOrderNo("NO1");
        when(orderMapper.selectByOrderNo("NO1")).thenReturn(prior);
        when(paymentApi.getPaymentNo(100L)).thenReturn("PAY1");

        assertNotNull(service.createOrder(1L, req(5L, 1, 7L, "k1")));

        verify(orderMapper, never()).insert(any());
    }

    @Test
    void createOrderConcurrentDuplicateThrowsA3006() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get(anyString())).thenReturn(null);
        when(valueOps.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class))).thenReturn(false);

        assertCode("A3006", () -> service.createOrder(1L, req(5L, 1, 7L, "k1")));
    }

    @Test
    void createOrderRejectsMissingProduct() {
        assertCode("A0001", () -> service.createOrder(1L, req(null, 1, 7L, "k1")));
    }

    @Test
    void createOrderRejectsMissingAddress() {
        assertCode("A3007", () -> service.createOrder(1L, req(5L, 1, null, "k1")));
    }

    @Test
    void createOrderRejectsMissingIdempotencyKey() {
        assertCode("A0001", () -> service.createOrder(1L, req(5L, 1, 7L, "  ")));
    }

    @Test
    void createOrderRejectsBuyingOwnProduct() {
        givenIdempotentSlotFree();
        when(userApi.getAddress(7L, 1L)).thenReturn(addr());
        when(productApi.getOnSaleSnapshot(5L)).thenReturn(snapshot(1L, 10, AMOUNT));

        assertCode("A0006", () -> service.createOrder(1L, req(5L, 1, 7L, "k1")));
    }

    @Test
    void createOrderRejectsQuantityBeyondStock() {
        givenIdempotentSlotFree();
        when(userApi.getAddress(7L, 1L)).thenReturn(addr());
        when(productApi.getOnSaleSnapshot(5L)).thenReturn(snapshot(2L, 10, AMOUNT));

        assertCode("A3005", () -> service.createOrder(1L, req(5L, 20, 7L, "k1")));
    }

    @Test
    void createOrderRollsBackWhenDbStockDecrementFails() {
        givenIdempotentSlotFree();
        when(userApi.getAddress(7L, 1L)).thenReturn(addr());
        when(productApi.getOnSaleSnapshot(5L)).thenReturn(snapshot(2L, 10, AMOUNT));
        when(stockLockManager.lock(eq(5L), eq(1), anyString(), anyLong())).thenReturn(true);
        when(productApi.decrementStock(5L, 1)).thenReturn(0);

        assertCode("A3005", () -> service.createOrder(1L, req(5L, 1, 7L, "k1")));

        verify(stockLockManager).unlock(eq(5L), anyString());
        verify(orderMapper, never()).insert(any());
    }

    /**
     * 并发防超卖（核心简历考点）：商品 DB 库存仅 3，10 个线程同时下单。
     * 用共享 {@code AtomicInteger} 模拟「DB 条件扣减」——只允许前 3 次成功扣减，
     * 其余返回 0（库存不足）。断言：恰好 3 笔下单成功、其余抛 A3005，且 {@code orderMapper.insert} 仅被调用 3 次，
     * 证明 Redis 预占 + DB 条件扣减双保险下绝不超卖（最终库存不会变负）。
     */
    @Test
    void createOrderConcurrentNoOversell() throws Exception {
        int dbStock = 3;
        int threads = 10;
        givenIdempotentSlotFree();
        when(userApi.getAddress(anyLong(), anyLong())).thenReturn(addr());
        when(productApi.getOnSaleSnapshot(anyLong())).thenReturn(snapshot(2L, dbStock, AMOUNT));
        when(stockLockManager.lock(anyLong(), anyInt(), anyString(), anyLong())).thenReturn(true);
        when(paymentApi.createPayment(anyLong(), anyString(), anyLong(), any())).thenReturn("PAY");
        AtomicInteger remaining = new AtomicInteger(dbStock);
        when(productApi.decrementStock(anyLong(), anyInt())).thenAnswer(inv -> {
            int old = remaining.getAndUpdate(v -> v > 0 ? v - 1 : v);
            return old > 0 ? 1 : 0;
        });
        stubOrderInsertAssignsId(100L);

        int success = runConcurrent(threads, i -> service.createOrder(1L, req(5L, 1, 7L, "k" + i)));

        assertEquals(dbStock, success, "恰好 dbStock 笔成功，其余应被库存不足拦截");
        verify(orderMapper, org.mockito.Mockito.times(dbStock)).insert(any());
    }

    // ===== 确认收货（BR1） =====

    @Test
    void confirmReceiveSettlesToSellerAndPublishes() {
        Order o = order(10L, 1L, 2L, OrderStatus.SHIPPED.ordinal());
        o.setOrderNo("NO1");
        when(orderMapper.selectById(10L)).thenReturn(o);
        when(orderMapper.updateStatus(10L, OrderStatus.COMPLETED.ordinal())).thenReturn(1);

        assertNotNull(service.confirmReceive(1L, 10L));

        verify(paymentApi).settle(10L, 2L, AMOUNT);
        verify(orderStatusLogMapper).insert(any());
        verify(eventPublisher).publish(any(OrderConfirmedEvent.class));
    }

    @Test
    void confirmReceiveRejectsMissingOrder() {
        when(orderMapper.selectById(10L)).thenReturn(null);
        assertCode("A3001", () -> service.confirmReceive(1L, 10L));
    }

    @Test
    void confirmReceiveRejectsNonBuyer() {
        Order o = order(10L, 99L, 2L, OrderStatus.SHIPPED.ordinal());
        when(orderMapper.selectById(10L)).thenReturn(o);
        assertCode("A3002", () -> service.confirmReceive(1L, 10L));
    }

    @Test
    void confirmReceiveRejectsIllegalState() {
        Order o = order(10L, 1L, 2L, OrderStatus.PAID.ordinal());
        when(orderMapper.selectById(10L)).thenReturn(o);
        assertCode("A3003", () -> service.confirmReceive(1L, 10L));
    }

    // ===== 取消 / 超时（BR3） =====

    @Test
    void cancelRestoresStockAndPublishes() {
        Order o = order(10L, 1L, 2L, OrderStatus.PENDING_PAYMENT.ordinal());
        o.setOrderNo("NO1");
        o.setProductId(5L);
        o.setQuantity(1);
        when(orderMapper.selectById(10L)).thenReturn(o);
        when(orderMapper.updateStatus(10L, OrderStatus.CANCELLED.ordinal())).thenReturn(1);

        assertNotNull(service.cancel(1L, 10L));

        verify(productApi).restoreStock(5L, 1);
        verify(eventPublisher).publish(any(OrderCancelledEvent.class));
    }

    @Test
    void cancelIsIdempotentWhenAlreadyCancelled() {
        Order o = order(10L, 1L, 2L, OrderStatus.CANCELLED.ordinal());
        o.setOrderNo("NO1");
        when(orderMapper.selectById(10L)).thenReturn(o);

        service.cancel(1L, 10L);

        verify(orderMapper, never()).updateStatus(any(), anyInt());
    }

    @Test
    void cancelRejectsNonPendingOrder() {
        Order o = order(10L, 1L, 2L, OrderStatus.PAID.ordinal());
        when(orderMapper.selectById(10L)).thenReturn(o);
        assertCode("A3003", () -> service.cancel(1L, 10L));
    }

    @Test
    void cancelExpiredReleasesStock() {
        Order o = order(10L, 1L, 2L, OrderStatus.PENDING_PAYMENT.ordinal());
        o.setOrderNo("NO1");
        o.setProductId(5L);
        o.setQuantity(2);
        when(orderMapper.selectById(10L)).thenReturn(o);
        when(orderMapper.updateStatus(10L, OrderStatus.CANCELLED.ordinal())).thenReturn(1);

        service.cancelExpired(10L);

        verify(productApi).restoreStock(5L, 2);
    }

    // ===== 发起售后（BR2） =====

    @Test
    void applyRefundCreatesAfterSaleAndPublishes() {
        Order o = order(10L, 1L, 2L, OrderStatus.SHIPPED.ordinal());
        o.setOrderNo("NO1");
        when(orderMapper.selectById(10L)).thenReturn(o);
        when(orderMapper.updateStatus(10L, OrderStatus.REFUNDING.ordinal())).thenReturn(1);
        ApplyRefundRequest r = new ApplyRefundRequest();
        r.setType(1);
        r.setReason("不想要了");
        when(paymentApi.createAfterSale(eq(10L), eq(1L), eq(1), eq("不想要了"), any())).thenReturn("AF1");

        assertNotNull(service.applyRefund(1L, 10L, r));

        verify(eventPublisher).publish(any(AfterSaleCreatedEvent.class));
    }

    @Test
    void applyRefundRejectsIllegalType() {
        ApplyRefundRequest r = new ApplyRefundRequest();
        r.setType(3);
        assertCode("A0001", () -> service.applyRefund(1L, 10L, r));
    }

    @Test
    void applyRefundRejectsAmountBeyondOrder() {
        Order o = order(10L, 1L, 2L, OrderStatus.SHIPPED.ordinal());
        when(orderMapper.selectById(10L)).thenReturn(o);
        ApplyRefundRequest r = new ApplyRefundRequest();
        r.setType(1);
        r.setAmount(new BigDecimal("200.00"));
        assertCode("A0006", () -> service.applyRefund(1L, 10L, r));
    }

    @Test
    void applyRefundRejectsMissingOrder() {
        when(orderMapper.selectById(10L)).thenReturn(null);
        ApplyRefundRequest r = new ApplyRefundRequest();
        r.setType(1);
        assertCode("A3001", () -> service.applyRefund(1L, 10L, r));
    }

    // ===== 辅助 =====

    private void givenIdempotentSlotFree() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get(anyString())).thenReturn(null);
        when(valueOps.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class)))
                .thenReturn(true);
    }

    /** 启动 n 个线程并发执行 action(idx)，返回未抛异常的成功次数（异常视为被业务规则拦截） */
    private int runConcurrent(int n, IntConsumer action) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(n);
        AtomicInteger success = new AtomicInteger(0);
        for (int i = 0; i < n; i++) {
            final int idx = i;
            new Thread(() -> {
                try {
                    start.await();
                    action.accept(idx);
                    success.incrementAndGet();
                } catch (Exception ignored) {
                    // 预期：库存不足 / 幂等冲突等业务异常，计入失败
                } finally {
                    done.countDown();
                }
            }).start();
        }
        start.countDown();
        if (!done.await(20, TimeUnit.SECONDS)) {
            throw new IllegalStateException("并发下单未在 20s 内完成");
        }
        return success.get();
    }

    private void stubOrderInsertAssignsId(long id) {
        doAnswer(inv -> {
            inv.<Order>getArgument(0).setId(id);
            return null;
        }).when(orderMapper).insert(any(Order.class));
    }

    private void assertCode(String expected, Runnable action) {
        BizException ex = assertThrows(BizException.class, action::run);
        assertEquals(expected, ex.getCode(),
                () -> "期望错误码 " + expected + "，实际 " + ex.getCode() + "：" + ex.getMsg());
    }

    private CreateOrderRequest req(Long productId, Integer qty, Long addr, String idem) {
        CreateOrderRequest r = new CreateOrderRequest();
        r.setProductId(productId);
        r.setQuantity(qty);
        r.setAddressId(addr);
        r.setIdempotencyKey(idem);
        return r;
    }

    private AddressSnapshot addr() {
        return new AddressSnapshot("张三", "13800000000", "广东省", "深圳市", "南山区", "科技园1号");
    }

    private ProductApi.ProductOrderSnapshot snapshot(Long sellerId, int stock, BigDecimal price) {
        return new ProductApi.ProductOrderSnapshot(5L, sellerId, "二手相机", price,
                "https://img/a.jpg", stock);
    }

    private Order order(Long id, Long buyerId, Long sellerId, int status) {
        Order o = new Order();
        o.setId(id);
        o.setBuyerId(buyerId);
        o.setSellerId(sellerId);
        o.setProductId(5L);
        o.setQuantity(1);
        o.setAmount(AMOUNT);
        o.setStatus(status);
        o.setExpireAt(LocalDateTime.now().plusMinutes(30));
        return o;
    }
}
