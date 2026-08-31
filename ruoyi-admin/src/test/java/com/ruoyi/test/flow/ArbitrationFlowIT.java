package com.ruoyi.test.flow;

import com.retrade.admin.dto.ArbitrateResultVO;
import com.retrade.payment.domain.Payment;
import com.retrade.trade.dto.ApplyRefundRequest;
import com.ruoyi.test.IntegrationTestSupport;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * M4 步骤6：平台仲裁判买家胜 → 退款关单 + 信用调整 + 后台留痕。
 * 覆盖 BR7(退款执行) 与 BR6(后台审计) 在纠纷场景的协同。
 */
class ArbitrationFlowIT extends IntegrationTestSupport {

    @Test
    void platformArbitrationRefundsBuyer() {
        Long seller = newMember("arb_seller", 0);
        Long buyer = newMember("arb_buyer", 0);
        Long admin = newMember("arb_admin", 2); // 平台管理员
        Long productId = newOnSaleProduct(seller, 1);
        Long orderId = newOrder(buyer, seller, productId, new BigDecimal("10.00"), 2); // SHIPPED
        newPayment(orderId, "RT" + System.nanoTime(), buyer, new BigDecimal("10.00"));

        ApplyRefundRequest ar = new ApplyRefundRequest();
        ar.setType(1);
        ar.setReason("质量问题");
        ar.setAmount(new BigDecimal("10.00"));
        orderService.applyRefund(buyer, orderId, ar); // -> REFUNDING + 售后单
        assertEquals(5, orderApi.getStatus(orderId));

        asAdmin(admin, () -> {
            ArbitrateResultVO vo = adminService.arbitrateOrder(admin, orderId, "buyer_wins", "支持买家", 5, -5);
            assertTrue(vo.isBuyerWins());
            assertTrue(vo.isRefunded());
        });

        assertEquals(6, orderApi.getStatus(orderId)); // CLOSED
        Payment p = paymentMapper.selectByOrderId(orderId);
        assertEquals(4, p.getStatus()); // 已退款
        assertEquals(1, countWallet(orderId, 2, "REFUND"));

        // 信用调整：买家 +5、卖家 -5（初始 100）
        assertEquals(105, memberMapper.selectById(buyer).getCreditScore());
        assertEquals(95, memberMapper.selectById(seller).getCreditScore());
        assertEquals(1, countOpLog(admin, orderId, "arbitrate_order"));
    }
}
