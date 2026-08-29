package com.retrade.payment.controller;

import com.retrade.common.core.domain.Result;
import com.retrade.payment.service.PaymentService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 支付接口（C 端，须登录）。
 *
 * <p>本期仅暴露沙箱「去支付」入口：触发支付成功并把订单推进到担保托管态（0→1）。
 * 真实渠道的异步回调入口（{@code handleCallback}）由 PaymentService 提供，由网关 HTTP 通知调用。</p>
 */
@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /**
     * 沙箱「去支付」：发起支付并立即成功，触发担保托管（订单 0→1）。
     */
    @PostMapping("/{paymentNo}/pay")
    public Result<String> pay(@AuthenticationPrincipal Long memberId,
                              @PathVariable("paymentNo") String paymentNo) {
        String paidNo = paymentService.pay(memberId, paymentNo);
        return Result.success(paidNo);
    }
}
