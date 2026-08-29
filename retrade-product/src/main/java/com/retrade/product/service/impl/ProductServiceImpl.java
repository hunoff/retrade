package com.retrade.product.service.impl;

import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.product.domain.Product;
import com.retrade.product.mapper.ProductMapper;
import com.retrade.product.service.ProductService;
import com.retrade.product.state.ProductEvent;
import com.retrade.product.state.ProductStateMachine;
import com.retrade.product.state.ProductStatus;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 商品业务实现。
 */
@Service
public class ProductServiceImpl implements ProductService {

    private final ProductMapper productMapper;

    public ProductServiceImpl(ProductMapper productMapper) {
        this.productMapper = productMapper;
    }

    @Override
    public Product selectById(Long id) {
        return productMapper.selectById(id);
    }

    @Override
    public List<Product> listBySellerId(Long sellerId) {
        return productMapper.selectBySellerId(sellerId);
    }

    @Override
    public Long create(Product product) {
        productMapper.insert(product);
        return product.getId();
    }

    @Override
    public int update(Product product) {
        return productMapper.updateById(product);
    }

    @Override
    public int changeStatus(Long id, ProductEvent event) {
        Product product = requireProduct(id);
        ProductStatus current = ProductStatus.fromCode(product.getStatus());
        // 非法跃迁由状态机抛 A0006
        ProductStatus next = ProductStateMachine.transition(current, event);
        return productMapper.updateStatus(id, next.getCode());
    }

    private Product requireProduct(Long id) {
        Product product = id == null ? null : productMapper.selectById(id);
        if (product == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        return product;
    }
}
