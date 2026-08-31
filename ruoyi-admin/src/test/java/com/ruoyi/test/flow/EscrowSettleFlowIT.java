package com.ruoyi.test.flow;

import com.retrade.payment.domain.Payment;
import com.retrade.trade.dto.CreateOrderRequest;
import com.retrade.trade.dto.CreateOrderResultVO;
import com.retrade.trade.dto.ConfirmReceiveResultVO;
import com.ruoyi.test.IntegrationTestSupport;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * BR1：担保交易主链路 —— 下单 → 支付 →（发货）→ 确认收货 → 担保打款(settle)。
 * 重点断言：确认收货后支付单进入「已结算(5)」且钱包账本产生收入(SETTLE)留痕。
 *
 * <p>注意：当前没有「发货」端点，测试用 {@code orderMapper.updateStatus} 把订单置为
 * SHIPPED(2) 作为夹具（绕过未实现的发货功能），只验证 BR1 的核心——确认收货触发打款。</p>
 */
class EscrowSettleFlowIT extends IntegrationTestSupport {

    @Test
    void escrowSettleOnConfirmReceive() {
        Long seller = newMember("escrow_seller", 0);
        Long buyer = newMember("escrow_buyer", 0);
        Long productId = newOnSaleProduct(seller, 2);
        Long addressId = newAddress(buyer);

        CreateOrderRequest req = new CreateOrderRequest();
        req.setProductId(productId);
        req.setQuantity(1);
        req.setAddressId(addressId);
        req.setIdempotencyKey("idem-" + System.nanoTime());

        CreateOrderResultVO created = orderService.createOrder(buyer, req);
        Long orderId = created.getOrderId();

        // 支付成功 → 订单 PAID(1)
        orderApi.confirmPaid(orderId, buyer);
        assertEquals(1, orderApi.getStatus(orderId));

        // 模拟卖家发货：置为 SHIPPED(2)
        orderMapper.updateStatus(orderId, 2);

        // 买家确认收货 → 订单 COMPLETED(3) 且触发担保打款
        ConfirmReceiveResultVO r = orderService.confirmReceive(buyer, orderId);
        assertEquals(3, r.getStatus());
        assertEquals(3, orderApi.getStatus(orderId));

        // BR1 断言：支付单已结算(5) + 钱包账本收入(SETTLE)留痕
        Payment payment = paymentMapper.selectByOrderId(orderId);
        assertNotNull(payment);
        assertEquals(5, payment.getStatus());
        assertEquals(1, countWallet(orderId, 1, "SETTLE"));
    }
}
