package com.retrade.trade.service;

import com.retrade.trade.dto.ConfirmReceiveResultVO;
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

    /**
     * 买家确认收货（步骤 5）。
     *
     * <p>仅 {@code SHIPPED(2)} 态可确认：经状态机校验 {@code SHIPPED --CONFIRM_RECEIVE--> COMPLETED(3)}，
     * 写订单状态日志并置 finished_at，随后触发担保打款（{@code PaymentApi.settle} 把托管资金结算给卖家、
     * 写 wallet_transactions 账本，BR1）。非买家本人 / 状态非法均抛错。</p>
     *
     * @param memberId 当前登录买家 member.id
     * @param orderId  订单主键
     */
    ConfirmReceiveResultVO confirmReceive(Long memberId, Long orderId);
}
