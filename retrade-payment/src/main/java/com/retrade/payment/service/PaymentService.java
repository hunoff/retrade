package com.retrade.payment.service;

import com.retrade.common.api.PaymentApi;

/**
 * 支付业务接口（同时实现跨模块 {@link PaymentApi} 契约，供交易域下单创建支付单）。
 */
public interface PaymentService extends PaymentApi {

    /**
     * C 端「去支付」：调网关发起支付，成功后把支付单推进到「已支付」并触发担保托管（订单 0→1）。
     * 幂等：支付单已是已支付态时直接返回（不重复处理）。
     *
     * @param memberId 当前登录买家 member.id
     * @param paymentNo 支付流水号
     */
    String pay(Long memberId, String paymentNo);

    /**
     * 渠道异步回调入口（BR7 幂等去重）。
     * 用 payment_no 查重：已处理（已支付）直接返回；首次成功置「已支付」并触发担保托管。
     *
     * @param paymentNo 支付流水号
     * @param callbackBody 渠道回调原文（留存备查）
     */
    void handleCallback(String paymentNo, String callbackBody);

    /**
     * 取订单当前在途售后单号（实现 {@link PaymentApi#getActiveAfterNo}，供后台纠纷仲裁）。
     */
    String getActiveAfterNo(Long orderId);
}
