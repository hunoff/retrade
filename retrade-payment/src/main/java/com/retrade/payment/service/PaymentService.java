package com.retrade.payment.service;

import com.retrade.common.api.PaymentApi;

/**
 * 支付业务接口（同时实现跨模块 {@link PaymentApi} 契约，供交易域下单创建支付单）。
 */
public interface PaymentService extends PaymentApi {
}
