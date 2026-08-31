package com.ruoyi.test.flow;

import com.retrade.common.api.dto.AuditResultVO;
import com.retrade.product.domain.Product;
import com.retrade.product.domain.ProductAuditLog;
import com.ruoyi.test.IntegrationTestSupport;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * BR6：管理员审核通过 → 商品上架(ON_SALE=2) + 审核留痕(product_audit_log) + 后台操作留痕(admin_operation_log)。
 * （「发布」环节由单测覆盖；集成测试聚焦管理员审核这条可审计链路。）
 */
class ProductAuditFlowIT extends IntegrationTestSupport {

    @Test
    void adminAuditApprovesPendingProduct() {
        Long seller = newMember("audit_seller", 1);
        Long admin = newMember("audit_admin", 2); // 平台管理员 role=2
        Long productId = newPendingProduct(seller);

        asAdmin(admin, () -> {
            AuditResultVO vo = adminService.auditProduct(admin, productId, "approve", "审核通过");
            assertEquals(2, vo.getNewStatus()); // ON_SALE
        });

        Product p = productMapper.selectById(productId);
        assertEquals(2, p.getStatus());

        List<ProductAuditLog> logs = productAuditLogMapper.selectByProductId(productId);
        assertEquals(1, logs.size());
        assertEquals("approve", logs.get(0).getAction());

        assertEquals(1, countOpLog(admin, productId, "audit_product"));
    }
}
