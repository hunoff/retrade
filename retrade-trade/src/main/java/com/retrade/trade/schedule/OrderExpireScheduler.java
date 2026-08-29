package com.retrade.trade.schedule;

import com.retrade.common.core.exception.BizException;
import com.retrade.trade.domain.Order;
import com.retrade.trade.mapper.OrderMapper;
import com.retrade.trade.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 订单超时取消调度器（步骤 6，BR3）。
 *
 * <p>每分钟扫描 {@code orders.status=0 且 expire_at < now} 的待付款订单，逐单调用
 * {@link OrderService#cancelExpired(Long)} 触发系统自动取消 + 库存释放。
 * 每单在各自事务（{@code REQUIRES_NEW}）中处理，单笔失败不影响其余订单；
 * 已取消订单在 {@code OrderServiceImpl.doCancel} 内部幂等跳过，重复扫描安全。</p>
 */
@Component
public class OrderExpireScheduler {

    private static final Logger log = LoggerFactory.getLogger(OrderExpireScheduler.class);

    private final OrderMapper orderMapper;
    private final OrderService orderService;

    public OrderExpireScheduler(OrderMapper orderMapper, OrderService orderService) {
        this.orderMapper = orderMapper;
        this.orderService = orderService;
    }

    @Scheduled(cron = "0 * * * * ?")
    public void scanExpiredPending() {
        List<Order> expired = orderMapper.selectExpiredPending();
        if (expired.isEmpty()) {
            return;
        }
        log.info("[order-expire] 扫描到 {} 笔超时待付款订单", expired.size());
        for (Order order : expired) {
            try {
                orderService.cancelExpired(order.getId());
            } catch (BizException e) {
                // 状态已变更（如并发已被处理）→ 跳过，下个周期不再命中（selectExpiredPending 只取 status=0）
                log.warn("[order-expire] 订单 {} 取消跳过: {}", order.getId(), e.getMessage());
            } catch (Exception e) {
                log.error("[order-expire] 订单 {} 取消异常", order.getId(), e);
            }
        }
    }
}
