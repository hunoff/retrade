package com.retrade.product.service.impl;

import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.product.domain.Product;
import com.retrade.product.domain.ProductFavorite;
import com.retrade.product.mapper.ProductFavoriteMapper;
import com.retrade.product.mapper.ProductMapper;
import com.retrade.product.service.ProductFavoriteService;
import com.retrade.product.state.ProductStateMachine;
import com.retrade.product.state.ProductStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 商品收藏业务实现。
 *
 * <p>幂等由数据库唯一键 {@code uk_user_product} + {@code INSERT IGNORE} 保证：
 * 影响行数为 1 表示新收藏（此时才 {@code fav_count + 1}），为 0 表示已收藏。</p>
 */
@Service
public class ProductFavoriteServiceImpl implements ProductFavoriteService {

    private final ProductFavoriteMapper favoriteMapper;
    private final ProductMapper productMapper;

    public ProductFavoriteServiceImpl(ProductFavoriteMapper favoriteMapper, ProductMapper productMapper) {
        this.favoriteMapper = favoriteMapper;
        this.productMapper = productMapper;
    }

    @Override
    public void favorite(Long userId, Long productId) {
        requireFavoriteableProduct(productId);

        ProductFavorite favorite = new ProductFavorite();
        favorite.setUserId(userId);
        favorite.setProductId(productId);
        favorite.setDeleted(0);
        LocalDateTime now = LocalDateTime.now();
        favorite.setCreatedAt(now);
        favorite.setUpdatedAt(now);

        if (favoriteMapper.insertIgnore(favorite) > 0) {
            productMapper.incrFavCount(productId);
        }
    }

    @Override
    public void unfavorite(Long userId, Long productId) {
        if (favoriteMapper.deleteByUserAndProduct(userId, productId) > 0) {
            productMapper.decrFavCount(productId);
        }
    }

    @Override
    public boolean isFavorited(Long userId, Long productId) {
        return favoriteMapper.selectByUserAndProduct(userId, productId) != null;
    }

    @Override
    public int countByProduct(Long productId) {
        return favoriteMapper.countByProductId(productId);
    }

    @Override
    public List<Long> listProductIds(Long userId) {
        return favoriteMapper.selectProductIdsByUser(userId);
    }

    /** 只能收藏已上架商品（BR4：买家仅对 status=2 可见） */
    private void requireFavoriteableProduct(Long productId) {
        Product product = productId == null ? null : productMapper.selectById(productId);
        if (product == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        if (!ProductStateMachine.isVisibleToBuyer(ProductStatus.fromCode(product.getStatus()))) {
            throw new BizException(ErrorCode.PRODUCT_FORBIDDEN);
        }
    }
}
