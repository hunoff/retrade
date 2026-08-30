package com.retrade.trade.service.impl;

import com.retrade.common.api.CreditApi;
import com.retrade.common.api.UserApi;
import com.retrade.common.api.dto.SellerBrief;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.common.event.ReviewCreatedEvent;
import com.retrade.common.event.RetradeEventPublisher;
import com.retrade.common.order.OrderStatus;
import com.retrade.common.util.SensitiveWordFilter;
import com.retrade.trade.domain.Order;
import com.retrade.trade.domain.Review;
import com.retrade.trade.mapper.OrderMapper;
import com.retrade.trade.mapper.ReviewMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * ReviewServiceImpl 单元测试（BR5）：覆盖归属校验、完成态校验、一订单一评价、敏感词、信用分联动与事件发布。
 */
@ExtendWith(MockitoExtension.class)
class ReviewServiceImplTest {

    @Mock
    private OrderMapper orderMapper;
    @Mock
    private ReviewMapper reviewMapper;
    @Mock
    private CreditApi creditApi;
    @Mock
    private UserApi userApi;
    @Mock
    private RetradeEventPublisher eventPublisher;
    @Mock
    private SensitiveWordFilter sensitiveWordFilter;

    private ReviewServiceImpl service;

    /**
     * 必须在 MockitoExtension 完成 @Mock 注入后再构造服务：
     * 若写成字段初始化器，构造时机早于 Mock 注入，注入的是 null。
     */
    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        service = new ReviewServiceImpl(orderMapper, reviewMapper, creditApi, userApi,
                eventPublisher, sensitiveWordFilter, new com.fasterxml.jackson.databind.ObjectMapper());
    }

    private Order completedOrder(long buyer, long seller) {
        Order o = new Order();
        o.setId(10L);
        o.setBuyerId(buyer);
        o.setSellerId(seller);
        o.setProductId(5L);
        o.setStatus(OrderStatus.COMPLETED.ordinal());
        return o;
    }

    @Test
    void successFiveStarAdjustsSellerCreditAndPublishes() {
        Order o = completedOrder(1L, 2L);
        when(orderMapper.selectById(10L)).thenReturn(o);
        when(reviewMapper.selectByOrderId(10L)).thenReturn(null);
        when(userApi.getSellerBriefs(any())).thenReturn(Collections.emptyMap());
        doAnswer(inv -> {
            inv.<Review>getArgument(0).setId(99L);
            return null;
        }).when(reviewMapper).insert(any(Review.class));

        service.createReview(1L, 10L, 5, "成色很好", null);

        verify(reviewMapper).insert(any(Review.class));
        verify(creditApi).changeCredit(eq(2L), eq(5), eq("订单评价 5 星"), eq("review"), eq(99L));
        verify(eventPublisher).publish(any(ReviewCreatedEvent.class));
    }

    @Test
    void notBuyerThrowsA3002() {
        Order o = completedOrder(99L, 2L);
        when(orderMapper.selectById(10L)).thenReturn(o);
        BizException ex = assertThrows(BizException.class, () -> service.createReview(1L, 10L, 5, "x", null));
        assertCode(ex, "A3002");
    }

    @Test
    void notCompletedThrowsA3003() {
        Order o = completedOrder(1L, 2L);
        o.setStatus(OrderStatus.PAID.ordinal());
        when(orderMapper.selectById(10L)).thenReturn(o);
        BizException ex = assertThrows(BizException.class, () -> service.createReview(1L, 10L, 5, "x", null));
        assertCode(ex, "A3003");
    }

    @Test
    void duplicateReviewThrowsA0005() {
        Order o = completedOrder(1L, 2L);
        when(orderMapper.selectById(10L)).thenReturn(o);
        when(reviewMapper.selectByOrderId(10L)).thenReturn(new Review());
        BizException ex = assertThrows(BizException.class, () -> service.createReview(1L, 10L, 5, "x", null));
        assertCode(ex, "A0005");
    }

    /**
     * 敏感词校验发生在订单查询之前（参数校验阶段），因此不需要 stub 订单/评价相关 mapper。
     */
    @Test
    void sensitiveWordThrowsA0008() {
        doThrow(new BizException(ErrorCode.SENSITIVE_WORD, "命中敏感词"))
                .when(sensitiveWordFilter).assertClean("违禁词");
        BizException ex = assertThrows(BizException.class, () -> service.createReview(1L, 10L, 5, "违禁词", null));
        assertCode(ex, "A0008");
    }

    private void assertCode(BizException ex, String expected) {
        org.junit.jupiter.api.Assertions.assertEquals(expected, ex.getCode(),
                () -> "期望错误码 " + expected + "，实际 " + ex.getCode());
    }
}
