package com.retrade.product.state;

import com.retrade.common.core.exception.BizException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 商品状态机纯逻辑测试（BR4 / BR6）：验证合法跃迁与非法跃迁抛 A0006。
 */
class ProductStateMachineTest {

    @Test
    void pendingApproveTransitionsToOnSale() {
        assertEquals(ProductStatus.ON_SALE,
                ProductStateMachine.transition(ProductStatus.PENDING, ProductEvent.APPROVE));
    }

    @Test
    void onSaleOffShelfTransitionsToOffShelf() {
        assertEquals(ProductStatus.OFF_SHELF,
                ProductStateMachine.transition(ProductStatus.ON_SALE, ProductEvent.OFF_SHELF));
    }

    @Test
    void bannedMustResubmitBeforeApprove() {
        // 违规封禁不可直接上架，须先 REUBMIT 回待审核
        assertThrows(BizException.class,
                () -> ProductStateMachine.transition(ProductStatus.BANNED, ProductEvent.APPROVE));
        assertEquals(ProductStatus.PENDING,
                ProductStateMachine.transition(ProductStatus.BANNED, ProductEvent.RESUBMIT));
    }

    @Test
    void illegalTransitionThrowsBizRejected() {
        BizException ex = assertThrows(BizException.class,
                () -> ProductStateMachine.transition(ProductStatus.ON_SALE, ProductEvent.APPROVE));
        assertEquals("A0006", ex.getCode());
    }
}
