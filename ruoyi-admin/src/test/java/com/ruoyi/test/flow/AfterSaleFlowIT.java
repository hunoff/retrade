package com.ruoyi.test.flow;

import com.retrade.payment.domain.AfterSale;
import com.retrade.trade.dto.ApplyRefundRequest;
import com.retrade.trade.dto.ApplyRefundResultVO;
import com.ruoyi.test.IntegrationTestSupport;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * BR2：买家发起售后 → 创建 {@code after_sale} 记录（待处理）且订单进入退款中(REFUNDING=5)。
 */
class AfterSaleFlowIT extends IntegrationTestSupport {

    @Test
    void applyRefundCreatesAfterSale() {
        Long seller = newMember("as_seller", 0);
        Long buyer = newMember("as_buyer", 0);
        Long productId = newOnSaleProduct(seller, 1);
        Long orderId = newOrder(buyer, seller, productId, new BigDecimal("10.00"), 3); // COMPLETED

        ApplyRefundRequest ar = new ApplyRefundRequest();
        ar.setType(2); // 退货退款
        ar.setReason("商品不符");
        ar.setAmount(new BigDecimal("10.00"));
        ApplyRefundResultVO r = orderService.applyRefund(buyer, orderId, ar);

        assertNotNull(r.getAfterNo());
        assertEquals(5, orderApi.getStatus(orderId)); // REFUNDING

        AfterSale as = afterSaleMapper.selectByAfterNo(r.getAfterNo());
        assertNotNull(as);
        assertEquals(0, as.getStatus()); // 待处理
        assertEquals(2, as.getType()); // 退货退款
    }
}
