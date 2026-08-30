package com.retrade.trade.service.impl;

import com.retrade.common.api.OrderApi;
import com.retrade.common.api.dto.OrderSnapshot;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.common.event.OrderPaidEvent;
import com.retrade.common.event.RetradeEventPublisher;
import com.retrade.common.order.OrderEvent;
import com.retrade.common.order.OrderStateMachine;
import com.retrade.common.order.OrderStatus;
import com.retrade.trade.domain.Order;
import com.retrade.trade.domain.OrderStatusLog;
import com.retrade.trade.mapper.OrderMapper;
import com.retrade.trade.mapper.OrderStatusLogMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 订单域跨模块能力实现（供支付域回调触发担保托管：订单 0→1）。
 *
 * <p>严格走 {@link OrderStateMachine} 校验跃迁；非法跃迁（如已发货订单再 PAID）转为
 * {@link ErrorCode#ORDER_STATE_ILLEGAL}。订单已处于 {@code PAID} 及以后状态时幂等返回。</p>
 */
@Service
public class OrderApiImpl implements OrderApi {

    private final OrderMapper orderMapper;
    private final OrderStatusLogMapper orderStatusLogMapper;
    private final RetradeEventPublisher eventPublisher;

    public OrderApiImpl(OrderMapper orderMapper, OrderStatusLogMapper orderStatusLogMapper,
                        RetradeEventPublisher eventPublisher) {
        this.orderMapper = orderMapper;
        this.orderStatusLogMapper = orderStatusLogMapper;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmPaid(Long orderId, Long buyerId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (!Objects.equals(order.getBuyerId(), buyerId)) {
            throw new BizException(ErrorCode.ORDER_NOT_OWNER);
        }
        int current = order.getStatus();
        // 幂等：已支付及以后状态（PAID/SHIPPED/...）直接返回
        if (current >= OrderStatus.PAID.ordinal()) {
            return;
        }
        if (current < 0 || current >= OrderStatus.values().length) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, "未知订单状态: " + current);
        }
        OrderStatus target;
        try {
            target = OrderStateMachine.transition(OrderStatus.values()[current], OrderEvent.PAY);
        } catch (IllegalStateException e) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, e.getMessage());
        }
        orderMapper.updateStatus(orderId, target.ordinal());
        orderMapper.updatePaidAt(orderId, LocalDateTime.now());
        writeLog(orderId, current, target.ordinal(), "payment", "支付成功，进入担保托管");
        // 发布订单支付成功事件，驱动通知模块生成「请尽快发货」站内信（M5 补完）
        eventPublisher.publish(new OrderPaidEvent(this, orderId,
                order.getBuyerId(), order.getSellerId()));
    }

    @Override
    public Integer getStatus(Long orderId) {
        if (orderId == null) {
            return null;
        }
        Order order = orderMapper.selectById(orderId);
        return order == null ? null : order.getStatus();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refundDone(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        int current = order.getStatus();
        // 幂等：已关闭直接返回
        if (current == OrderStatus.CLOSED.ordinal()) {
            return;
        }
        if (current != OrderStatus.REFUNDING.ordinal()) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL,
                    "仅退款中(5)订单可经退款完成关闭，当前状态: " + current);
        }
        OrderStatus target;
        try {
            target = OrderStateMachine.transition(OrderStatus.REFUNDING, OrderEvent.REFUND_DONE);
        } catch (IllegalStateException e) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, e.getMessage());
        }
        orderMapper.updateStatus(orderId, target.ordinal());
        writeLog(orderId, current, target.ordinal(), "refund", "退款完成/纠纷关闭，订单关闭");
    }

    @Override
    public OrderSnapshot getSnapshot(Long orderId) {
        if (orderId == null) {
            return null;
        }
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            return null;
        }
        OrderSnapshot snapshot = new OrderSnapshot();
        snapshot.setOrderId(order.getId());
        snapshot.setOrderNo(order.getOrderNo());
        snapshot.setProductId(order.getProductId());
        snapshot.setQuantity(order.getQuantity());
        snapshot.setBuyerId(order.getBuyerId());
        snapshot.setSellerId(order.getSellerId());
        return snapshot;
    }

    private void writeLog(Long orderId, int fromStatus, int toStatus, String operator, String remark) {
        OrderStatusLog log = new OrderStatusLog();
        log.setOrderId(orderId);
        log.setFromStatus(fromStatus);
        log.setToStatus(toStatus);
        log.setOperator(operator);
        log.setRemark(remark);
        log.setDeleted(0);
        log.setCreatedAt(LocalDateTime.now());
        log.setUpdatedAt(LocalDateTime.now());
        orderStatusLogMapper.insert(log);
    }
}
