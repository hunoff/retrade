package com.retrade.trade.service.impl;

import com.retrade.common.api.ProductApi;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.trade.domain.CartItem;
import com.retrade.trade.dto.CartAddRequest;
import com.retrade.trade.dto.CartItemVO;
import com.retrade.trade.mapper.CartItemMapper;
import com.retrade.trade.service.CartService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 购物车业务实现（步骤 3）。
 *
 * <p>跨模块取商品概要走 {@link ProductApi}（不直接持有 product 的 DB mapper）。
 * 加购时若同一商品已存在购物车（{@code uk_user_product}）则累加数量，避免重复行。</p>
 */
@Service
public class CartServiceImpl implements CartService {

    private final CartItemMapper cartItemMapper;
    private final ProductApi productApi;

    public CartServiceImpl(CartItemMapper cartItemMapper, ProductApi productApi) {
        this.cartItemMapper = cartItemMapper;
        this.productApi = productApi;
    }

    @Override
    public void addToCart(Long memberId, CartAddRequest req) {
        if (req == null || req.getProductId() == null
                || req.getQuantity() == null || req.getQuantity() <= 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "商品或数量非法");
        }
        if (productApi.getSummary(req.getProductId()) == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        CartItem existing = cartItemMapper.selectByUserAndProduct(memberId, req.getProductId());
        if (existing != null) {
            cartItemMapper.updateQuantity(existing.getId(), existing.getQuantity() + req.getQuantity());
        } else {
            CartItem item = new CartItem();
            item.setUserId(memberId);
            item.setProductId(req.getProductId());
            item.setQuantity(req.getQuantity());
            item.setDeleted(0);
            item.setCreatedAt(LocalDateTime.now());
            item.setUpdatedAt(LocalDateTime.now());
            cartItemMapper.insert(item);
        }
    }

    @Override
    public List<CartItemVO> listCart(Long memberId) {
        List<CartItem> items = cartItemMapper.selectByUser(memberId);
        if (items.isEmpty()) {
            return Collections.emptyList();
        }
        List<CartItemVO> vos = new ArrayList<>(items.size());
        for (CartItem it : items) {
            vos.add(CartItemVO.from(productApi.getSummary(it.getProductId()), it.getId(), it.getQuantity()));
        }
        return vos;
    }

    @Override
    public void updateQuantity(Long memberId, Long cartId, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "数量须大于 0");
        }
        CartItem item = requireOwned(memberId, cartId);
        cartItemMapper.updateQuantity(cartId, quantity);
    }

    @Override
    public void remove(Long memberId, Long cartId) {
        int rows = cartItemMapper.deleteById(cartId, memberId);
        if (rows <= 0) {
            throw new BizException(ErrorCode.NOT_FOUND, "购物车项不存在");
        }
    }

    private CartItem requireOwned(Long memberId, Long cartId) {
        CartItem item = cartItemMapper.selectById(cartId);
        if (item == null || Objects.equals(item.getDeleted(), 1)) {
            throw new BizException(ErrorCode.NOT_FOUND, "购物车项不存在");
        }
        if (!Objects.equals(item.getUserId(), memberId)) {
            throw new BizException(ErrorCode.ORDER_NOT_OWNER, "非本人购物车项");
        }
        return item;
    }
}
