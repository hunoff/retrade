package com.retrade.product.service;

import com.retrade.product.domain.ProductImage;

import java.util.List;

/**
 * 商品图片业务接口。
 *
 * <p>BR4：单商品图片 ≤ 9 张，新增前由实现层用现有数量校验。</p>
 */
public interface ProductImageService {

    List<ProductImage> listByProductId(Long productId);

    /** 图片 URL 列表（按 sort 升序，供详情/列表直接返回） */
    List<String> listUrls(Long productId);

    int countByProductId(Long productId);

    /** 追加一张图（sort = 当前最大 + 1），返回新主键 */
    Long add(Long productId, String url);

    /** 整组软删（重新上传图片列表时用） */
    int removeByProductId(Long productId);
}
