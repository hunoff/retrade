package com.retrade.trade.service.impl;

import com.retrade.common.api.ProductApi;
import com.retrade.common.core.exception.BizException;
import com.retrade.trade.domain.CartItem;
import com.retrade.trade.dto.CartAddRequest;
import com.retrade.trade.dto.CartItemVO;
import com.retrade.trade.mapper.CartItemMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CartServiceImpl 单元测试：加购（合并同款/校验商品存在）、列表、改数量（归属校验）、删除。
 */
@ExtendWith(MockitoExtension.class)
class CartServiceImplTest {

    @Mock
    private CartItemMapper cartItemMapper;
    @Mock
    private ProductApi productApi;

    private CartServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CartServiceImpl(cartItemMapper, productApi);
    }

    @Test
    void addToCartInsertsWhenNotPresent() {
        when(productApi.getSummary(5L)).thenReturn(summary());
        when(cartItemMapper.selectByUserAndProduct(1L, 5L)).thenReturn(null);

        service.addToCart(1L, req(5L, 2));

        verify(cartItemMapper).insert(any(CartItem.class));
    }

    @Test
    void addToCartMergesQuantityWhenAlreadyPresent() {
        when(productApi.getSummary(5L)).thenReturn(summary());
        CartItem existing = new CartItem();
        existing.setId(30L);
        existing.setQuantity(3);
        when(cartItemMapper.selectByUserAndProduct(1L, 5L)).thenReturn(existing);

        service.addToCart(1L, req(5L, 2));

        verify(cartItemMapper).updateQuantity(30L, 5);
        verify(cartItemMapper, never()).insert(any());
    }

    @Test
    void addToCartRejectsIllegalParams() {
        assertCode("A0001", () -> service.addToCart(1L, req(null, 1)));
        assertCode("A0001", () -> service.addToCart(1L, req(5L, 0)));
        assertCode("A0001", () -> service.addToCart(1L, null));
    }

    @Test
    void addToCartRejectsMissingProduct() {
        when(productApi.getSummary(9L)).thenReturn(null);
        assertCode("A2001", () -> service.addToCart(1L, req(9L, 1)));
    }

    @Test
    void listCartReturnsEmptyListWhenNoItems() {
        when(cartItemMapper.selectByUser(1L)).thenReturn(List.of());
        assertTrue(service.listCart(1L).isEmpty());
    }

    @Test
    void listCartMapsItemsToVos() {
        CartItem it = new CartItem();
        it.setId(30L);
        it.setProductId(5L);
        it.setQuantity(2);
        when(cartItemMapper.selectByUser(1L)).thenReturn(List.of(it));
        when(productApi.getSummary(5L)).thenReturn(summary());

        List<CartItemVO> vos = service.listCart(1L);

        assertEquals(1, vos.size());
        assertEquals(30L, vos.get(0).getId());
        assertEquals(2, vos.get(0).getQuantity());
        assertEquals("二手相机", vos.get(0).getTitle());
    }

    @Test
    void updateQuantitySucceedsForOwner() {
        CartItem item = new CartItem();
        item.setId(30L);
        item.setUserId(1L);
        item.setDeleted(0);
        when(cartItemMapper.selectById(30L)).thenReturn(item);

        service.updateQuantity(1L, 30L, 5);

        verify(cartItemMapper).updateQuantity(30L, 5);
    }

    @Test
    void updateQuantityRejectsIllegalQuantity() {
        assertCode("A0001", () -> service.updateQuantity(1L, 30L, 0));
        assertCode("A0001", () -> service.updateQuantity(1L, 30L, null));
    }

    @Test
    void updateQuantityRejectsMissingOrDeletedItem() {
        when(cartItemMapper.selectById(30L)).thenReturn(null);
        assertCode("A0004", () -> service.updateQuantity(1L, 30L, 5));

        CartItem deleted = new CartItem();
        deleted.setId(31L);
        deleted.setUserId(1L);
        deleted.setDeleted(1);
        when(cartItemMapper.selectById(31L)).thenReturn(deleted);
        assertCode("A0004", () -> service.updateQuantity(1L, 31L, 5));
    }

    @Test
    void updateQuantityRejectsForeignItem() {
        CartItem item = new CartItem();
        item.setId(30L);
        item.setUserId(99L);
        item.setDeleted(0);
        when(cartItemMapper.selectById(30L)).thenReturn(item);

        assertCode("A3002", () -> service.updateQuantity(1L, 30L, 5));
    }

    @Test
    void removeSucceedsAndRejectsMissing() {
        when(cartItemMapper.deleteById(30L, 1L)).thenReturn(1);
        service.remove(1L, 30L);

        when(cartItemMapper.deleteById(31L, 1L)).thenReturn(0);
        assertCode("A0004", () -> service.remove(1L, 31L));
    }

    private void assertCode(String expected, Runnable action) {
        BizException ex = assertThrows(BizException.class, action::run);
        assertEquals(expected, ex.getCode(),
                () -> "期望错误码 " + expected + "，实际 " + ex.getCode() + "：" + ex.getMsg());
    }

    private CartAddRequest req(Long productId, Integer quantity) {
        CartAddRequest r = new CartAddRequest();
        r.setProductId(productId);
        r.setQuantity(quantity);
        return r;
    }

    private ProductApi.ProductSummary summary() {
        return new ProductApi.ProductSummary(5L, 2L, "二手相机", new BigDecimal("100.00"),
                "https://img/a.jpg", 2, 10);
    }
}
