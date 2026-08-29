package com.retrade.payment.gateway;

import com.retrade.payment.domain.Payment;

/**
 * 支付渠道网关抽象层（策略模式）。
 *
 * <p>不同渠道（sandbox / alipay / wechat / stripe）实现本接口；业务层只依赖本接口，
 * 不耦合具体渠道，便于沙箱联调与后续真实渠道接入（M2 步骤 5+）。</p>
 */
public interface PaymentGateway {

    /**
     * 向渠道发起支付。
     *
     * @param payment 已落库的支付单（含 orderId / amount / channel）
     * @return 渠道是否受理成功（沙箱恒 true）
     */
    boolean pay(Payment payment);

    /**
     * 校验并接收渠道异步回调。
     *
     * @param paymentNo   支付流水号（BR7 幂等去重键）
     * @param callbackBody 渠道回调原文（留存备查）
     * @return 回调是否合法且成功（沙箱恒 true）
     */
    boolean handleCallback(String paymentNo, String callbackBody);
}
