package com.retrade.product.service;

import com.retrade.product.domain.Product;
import com.retrade.product.state.ProductEvent;

import java.util.List;

/**
 * 商品业务接口。
 *
 * <p>步骤 5 提供持久化骨架 + 状态机驱动的状态变更；列表/详情/发布等接口在步骤 6 补齐。</p>
 */
public interface ProductService {

    Product selectById(Long id);

    /** 卖家自己的商品列表（按 id 倒序） */
    List<Product> listBySellerId(Long sellerId);

    /** 持久化并返回新商品主键 */
    Long create(Product product);

    /** 更新商品内容字段（不含 status） */
    int update(Product product);

    /**
     * 状态变更：经 {@code ProductStateMachine} 校验合法跃迁后落库。
     *
     * @throws com.retrade.common.core.exception.BizException 非法跃迁 → A0006
     */
    int changeStatus(Long id, ProductEvent event);
}
