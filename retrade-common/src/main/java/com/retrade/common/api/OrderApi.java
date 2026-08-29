package com.retrade.common.api;

import com.retrade.common.api.dto.OrderSnapshot;

/**
 * 订单域对外能力（跨模块调用契约，置于 retrade-common）。
 *
 * <p>支付域（retrade-payment）在支付成功回调时通过本接口触发订单状态跃迁
 * （担保托管：支付成功 → 订单 {@code PENDING_PAYMENT(0) --PAY--> PAID(1)}）。
 * 实现由 {@code retrade-trade} 提供。接口置于 common 以避免 payment↔trade 的 Maven 循环依赖。</p>
 */
public interface OrderApi {

    /**
     * 确认付款：把订单 {@code PENDING_PAYMENT(0) --PAY--> PAID(1)}（担保托管中，待卖家发货）。
     *
     * <p>幂等：订单已处于 {@code PAID} 及以后状态时直接返回，不报错（重复回调安全）。</p>
     *
     * @param orderId 订单主键
     * @param buyerId 买家 member.id（用于归属校验）
     * @throws com.retrade.common.core.exception.BizException 订单不存在 → A3001 / 非本人 → A3002 / 状态非法 → A3003
     */
    void confirmPaid(Long orderId, Long buyerId);

    /**
     * 查询订单状态（{@code orders.status} 序数，对齐 {@code OrderStatus}），无订单返回 {@code null}。
     */
    Integer getStatus(Long orderId);

    /**
     * 退款完成：把订单 {@code REFUNDING(5) --REFUND_DONE--> CLOSED(6)}（退款完成 / 纠纷关闭），写状态日志。
     *
     * <p>幂等：订单已是 {@code CLOSED(6)} 直接返回。仅 {@code REFUNDING(5)} 可经本方法关闭，
     * 否则抛 {@code A3003}（非法跃迁）。</p>
     *
     * @param orderId 订单主键
     * @throws com.retrade.common.core.exception.BizException 订单不存在 → A3001 / 状态非法 → A3003
     */
    void refundDone(Long orderId);

    /**
     * 订单快照（退款执行时供支付域校验卖家与归还库存）。
     *
     * @param orderId 订单主键
     * @return 含 productId/quantity/buyerId/sellerId/orderNo 的快照；订单不存在返回 {@code null}
     */
    OrderSnapshot getSnapshot(Long orderId);
}
