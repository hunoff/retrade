package com.retrade.product.service;

import java.util.List;

/**
 * 商品收藏业务接口（《P0 接口契约》§4.7）。
 *
 * <p>收藏幂等：重复收藏返回成功且不重复计数。</p>
 */
public interface ProductFavoriteService {

    /** 收藏（幂等）。已收藏时不重复累加 fav_count */
    void favorite(Long userId, Long productId);

    /** 取消收藏（幂等）。未收藏时不减 fav_count */
    void unfavorite(Long userId, Long productId);

    boolean isFavorited(Long userId, Long productId);

    int countByProduct(Long productId);

    /** 某用户已收藏的商品 id 列表 */
    List<Long> listProductIds(Long userId);
}
