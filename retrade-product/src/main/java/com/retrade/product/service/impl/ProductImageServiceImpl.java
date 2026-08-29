package com.retrade.product.service.impl;

import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.product.domain.ProductImage;
import com.retrade.product.mapper.ProductImageMapper;
import com.retrade.product.service.ProductImageService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 商品图片业务实现。
 */
@Service
public class ProductImageServiceImpl implements ProductImageService {

    /** BR4：单商品图片上限 9 张 */
    private static final int MAX_IMAGES = 9;

    private final ProductImageMapper productImageMapper;

    public ProductImageServiceImpl(ProductImageMapper productImageMapper) {
        this.productImageMapper = productImageMapper;
    }

    @Override
    public List<ProductImage> listByProductId(Long productId) {
        return productImageMapper.selectByProductId(productId);
    }

    @Override
    public List<String> listUrls(Long productId) {
        return productImageMapper.selectByProductId(productId).stream()
                .map(ProductImage::getUrl)
                .toList();
    }

    @Override
    public int countByProductId(Long productId) {
        return productImageMapper.countByProductId(productId);
    }

    @Override
    public Long add(Long productId, String url) {
        if (countByProductId(productId) >= MAX_IMAGES) {
            throw new BizException(ErrorCode.PRODUCT_IMAGES_EXCEED);
        }
        LocalDateTime now = LocalDateTime.now();
        ProductImage image = new ProductImage();
        image.setProductId(productId);
        image.setUrl(url);
        image.setSort(productImageMapper.selectMaxSort(productId) + 1);
        image.setDeleted(0);
        image.setCreatedAt(now);
        image.setUpdatedAt(now);

        productImageMapper.insert(image);
        return image.getId();
    }

    @Override
    public int removeByProductId(Long productId) {
        return productImageMapper.deleteByProductId(productId);
    }
}
