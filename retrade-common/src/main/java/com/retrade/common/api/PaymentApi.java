package com.retrade.common.api;

import java.math.BigDecimal;

/**
 * 支付域对外能力（跨模块调用契约，置于 retrade-common）。
 *
 * <p>交易域（retrade-trade）下单时通过本接口创建支付单，<b>不直接持有 payment 的 DB mapper</b>。
 * 实现由 {@code retrade-payment} 提供。本期 channel 固定 {@code sandbox}（见 M2 设计 §4 支付沙箱）。</p>
 */
public interface PaymentApi {

    /**
     * 创建支付单。
     *
     * @param orderId  订单主键
     * @param orderNo  业务订单号
     * @param buyerId  付款人 member.id
     * @param amount   支付金额
     * @return 支付流水号 payment_no（唯一键，供渠道回调查重 BR7）
     * @throws com.retrade.common.core.exception.BizException 创建失败 → A4001
     */
    String createPayment(Long orderId, String orderNo, Long buyerId, BigDecimal amount);

    /**
     * 按订单取支付流水号（用于下单幂等返回同单 / 支付结果查询）。
     *
     * @return payment_no；订单无支付单时返回 {@code null}
     */
    String getPaymentNo(Long orderId);
}
