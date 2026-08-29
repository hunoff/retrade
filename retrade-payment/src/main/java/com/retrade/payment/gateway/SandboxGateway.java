package com.retrade.payment.gateway;

import com.retrade.payment.domain.Payment;
import org.springframework.stereotype.Component;

/**
 * 支付沙箱网关（M2 设计 §4 支付沙箱）。
 *
 * <p>不进行任何真实三方交互：{@link #pay(Payment)} 与 {@link #handleCallback(String, String)}
 * 一律返回 {@code true}，直接把支付单推进到「已支付」，供本地开发与
 * 下单 → 支付 → 担保托管（订单 0→1）闭环联调。
 * 真实渠道（alipay / wechat / stripe）在后续阶段实现本接口替换即可。</p>
 */
@Component
public class SandboxGateway implements PaymentGateway {

    @Override
    public boolean pay(Payment payment) {
        return true;
    }

    @Override
    public boolean handleCallback(String paymentNo, String callbackBody) {
        return true;
    }
}
