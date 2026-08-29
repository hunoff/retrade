package com.retrade.trade.service;

import com.retrade.trade.dto.CreateOrderRequest;
import com.retrade.trade.dto.CreateOrderResultVO;

/**
 * 订单业务接口。
 */
public interface OrderService {

    /**
     * 创建订单（下单主链路）。
     *
     * <p>幂等：同一 {@code idempotencyKey} 重复提交返回同一笔订单（BR7）。</p>
     */
    CreateOrderResultVO createOrder(Long memberId, CreateOrderRequest req);
}
