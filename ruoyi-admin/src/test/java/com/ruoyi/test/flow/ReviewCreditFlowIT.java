package com.ruoyi.test.flow;

import com.retrade.common.api.dto.ReviewVO;
import com.retrade.user.domain.UserCreditLog;
import com.ruoyi.test.IntegrationTestSupport;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * BR5：完成订单后评价(≥4星) → 卖家信用分 +5，并写信用分流水(user_credit_log)。
 */
class ReviewCreditFlowIT extends IntegrationTestSupport {

    @Test
    void reviewBoostsSellerCredit() {
        Long seller = newMember("rv_seller", 0);
        Long buyer = newMember("rv_buyer", 0);
        Long productId = newOnSaleProduct(seller, 1);
        Long orderId = newOrder(buyer, seller, productId, new BigDecimal("10.00"), 3); // COMPLETED

        int before = memberMapper.selectById(seller).getCreditScore();
        ReviewVO vo = reviewApi.createReview(buyer, orderId, 5, "成色很好", null);
        assertNotNull(vo);

        int after = memberMapper.selectById(seller).getCreditScore();
        assertEquals(before + 5, after); // BR5: ≥4 星 +5

        // selectByUserId(userId, offset, size)：offset 为 0 基，第 1 页传 0
        List<UserCreditLog> logs = userCreditLogMapper.selectByUserId(seller, 0, 10);
        assertTrue(logs.stream().anyMatch(l -> l.getChange() == 5));
    }
}
