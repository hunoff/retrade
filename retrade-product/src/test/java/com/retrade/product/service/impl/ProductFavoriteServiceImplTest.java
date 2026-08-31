package com.retrade.product.service.impl;

import com.retrade.common.core.exception.BizException;
import com.retrade.product.domain.Product;
import com.retrade.product.domain.ProductFavorite;
import com.retrade.product.mapper.ProductFavoriteMapper;
import com.retrade.product.mapper.ProductMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * ProductFavoriteServiceImpl 单元测试（BR4）：仅已上架商品可收藏，计数随收藏/取消增减。
 */
@ExtendWith(MockitoExtension.class)
class ProductFavoriteServiceImplTest {

    @Mock
    private ProductFavoriteMapper favoriteMapper;
    @Mock
    private ProductMapper productMapper;

    private ProductFavoriteServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ProductFavoriteServiceImpl(favoriteMapper, productMapper);
    }

    @Test
    void favoriteIncrementsCountOnFirstInsert() {
        when(productMapper.selectById(5L)).thenReturn(product(2));
        when(favoriteMapper.insertIgnore(any(ProductFavorite.class))).thenReturn(1);

        service.favorite(1L, 5L);

        verify(productMapper).incrFavCount(5L);
    }

    @Test
    void favoriteSkipsCountWhenAlreadyFavorited() {
        when(productMapper.selectById(5L)).thenReturn(product(2));
        when(favoriteMapper.insertIgnore(any(ProductFavorite.class))).thenReturn(0);

        service.favorite(1L, 5L);

        verify(productMapper, never()).incrFavCount(any());
    }

    @Test
    void favoriteRejectsMissingProduct() {
        when(productMapper.selectById(9L)).thenReturn(null);
        assertCode("A2001", () -> service.favorite(1L, 9L));
    }

    @Test
    void favoriteRejectsProductNotOnSale() {
        when(productMapper.selectById(5L)).thenReturn(product(1));
        assertCode("A2002", () -> service.favorite(1L, 5L));
    }

    @Test
    void unfavoriteDecrementsCountWhenRowDeleted() {
        when(favoriteMapper.deleteByUserAndProduct(1L, 5L)).thenReturn(1);

        service.unfavorite(1L, 5L);

        verify(productMapper).decrFavCount(5L);
    }

    @Test
    void unfavoriteSkipsCountWhenNothingDeleted() {
        when(favoriteMapper.deleteByUserAndProduct(1L, 5L)).thenReturn(0);

        service.unfavorite(1L, 5L);

        verify(productMapper, never()).decrFavCount(any());
    }

    @Test
    void isFavoritedReflectsPresence() {
        when(favoriteMapper.selectByUserAndProduct(1L, 5L)).thenReturn(new ProductFavorite());
        when(favoriteMapper.selectByUserAndProduct(1L, 6L)).thenReturn(null);

        assertTrue(service.isFavorited(1L, 5L));
        assertFalse(service.isFavorited(1L, 6L));
    }

    @Test
    void countAndListDelegateToMapper() {
        when(favoriteMapper.countByProductId(5L)).thenReturn(7);
        when(favoriteMapper.selectProductIdsByUser(1L)).thenReturn(List.of(5L, 6L));

        assertEquals(7, service.countByProduct(5L));
        assertEquals(List.of(5L, 6L), service.listProductIds(1L));
    }

    private void assertCode(String expected, Runnable action) {
        BizException ex = assertThrows(BizException.class, action::run);
        assertEquals(expected, ex.getCode(),
                () -> "期望错误码 " + expected + "，实际 " + ex.getCode() + "：" + ex.getMsg());
    }

    private Product product(int status) {
        Product p = new Product();
        p.setId(5L);
        p.setStatus(status);
        return p;
    }
}
