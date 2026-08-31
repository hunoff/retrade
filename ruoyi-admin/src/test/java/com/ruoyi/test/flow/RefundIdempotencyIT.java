package com.ruoyi.test.flow;

import com.retrade.payment.domain.AfterSale;
import com.retrade.payment.domain.Payment;
import com.retrade.trade.dto.ApplyRefundRequest;
import com.retrade.trade.dto.ApplyRefundResultVO;
import com.ruoyi.test.IntegrationTestSupport;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * BR7：退款幂等 —— 首次退款落地（支付单已退款、售后单已完成、订单关闭、钱包支出留痕），
 * 重复退款直接返回且不产生第二条账本 / 不改变状态。
 */
class RefundIdempotencyIT extends IntegrationTestSupport {

    @Test
    void refundIsIdempotent() {
        Long seller = newMember("rf_seller", 0);
        Long buyer = newMember("rf_buyer", 0);
        Long productId = newOnSaleProduct(seller, 1);
        Long orderId = newOrder(buyer, seller, productId, new BigDecimal("10.00"), 2); // SHIPPED
        newPayment(orderId, "RT" + System.nanoTime(), buyer, new BigDecimal("10.00"));

        ApplyRefundRequest ar = new ApplyRefundRequest();
        ar.setType(1); // 仅退款
        ar.setReason("不想要了");
        ar.setAmount(new BigDecimal("10.00"));
        ApplyRefundResultVO refund = orderService.applyRefund(buyer, orderId, ar);
        String afterNo = refund.getAfterNo();
        assertEquals(5, orderApi.getStatus(orderId)); // REFUNDING

        // 首次退款（卖家同意，operatorType=1）
        paymentApi.refund(afterNo, seller, 1, "卖家同意退款");
        Payment p = paymentMapper.selectByOrderId(orderId);
        assertEquals(4, p.getStatus()); // 已退款
        AfterSale as = afterSaleMapper.selectByAfterNo(afterNo);
        assertEquals(3, as.getStatus()); // 已完成
        assertEquals(6, orderApi.getStatus(orderId)); // CLOSED
        assertEquals(1, countWallet(orderId, 2, "REFUND"));

        // 第二次退款：BR7 幂等，不应抛错，也不产生第二条退款账本
        paymentApi.refund(afterNo, seller, 1, "重复退款请求");
        assertEquals(4, paymentMapper.selectByOrderId(orderId).getStatus());
        assertEquals(1, countWallet(orderId, 2, "REFUND"));
    }
}
