package com.retrade.trade.service;

import com.retrade.trade.dto.CartAddRequest;
import com.retrade.trade.dto.CartItemVO;

import java.util.List;

/**
 * 购物车业务接口。
 *
 * <p>所有方法以 {@code memberId} 为调用方身份，写操作强制校验购物车项归属。</p>
 */
public interface CartService {

    /** 加入购物车：已存在则累加数量，否则插入一行 */
    void addToCart(Long memberId, CartAddRequest req);

    /** 当前用户购物车列表（内嵌商品概要） */
    List<CartItemVO> listCart(Long memberId);

    /** 修改数量（归属校验） */
    void updateQuantity(Long memberId, Long cartId, Integer quantity);

    /** 移除（归属校验） */
    void remove(Long memberId, Long cartId);
}
