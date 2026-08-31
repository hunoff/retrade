package com.retrade.product.service.impl;

import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.product.domain.ProductImage;
import com.retrade.product.mapper.ProductImageMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * ProductImageServiceImpl 单元测试：图片列表/计数/追加（含 9 张上限校验）/整组删除。
 */
@ExtendWith(MockitoExtension.class)
class ProductImageServiceImplTest {

    @Mock
    private ProductImageMapper productImageMapper;

    private ProductImageServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ProductImageServiceImpl(productImageMapper);
    }

    @Test
    void listByProductIdDelegates() {
        ProductImage img = new ProductImage();
        when(productImageMapper.selectByProductId(1L)).thenReturn(List.of(img));
        assertEquals(List.of(img), service.listByProductId(1L));
    }

    @Test
    void listUrlsMapsUrl() {
        ProductImage img = new ProductImage();
        img.setUrl("u1");
        when(productImageMapper.selectByProductId(1L)).thenReturn(List.of(img));
        assertEquals(List.of("u1"), service.listUrls(1L));
    }

    @Test
    void countDelegates() {
        when(productImageMapper.countByProductId(1L)).thenReturn(3);
        assertEquals(3, service.countByProductId(1L));
    }

    @Test
    void addAssignsSortAndReturnsId() {
        ProductImage img = new ProductImage();
        img.setId(5L);
        when(productImageMapper.countByProductId(1L)).thenReturn(2);
        when(productImageMapper.selectMaxSort(1L)).thenReturn(2);
        doAnswer(inv -> {
            inv.<ProductImage>getArgument(0).setId(5L);
            return 1;
        }).when(productImageMapper).insert(any(ProductImage.class));

        assertEquals(5L, service.add(1L, "u1"));
        verify(productImageMapper).insert(any(ProductImage.class));
    }

    @Test
    void addRejectsWhenAtLimit() {
        when(productImageMapper.countByProductId(1L)).thenReturn(9);
        BizException ex = assertThrows(BizException.class, () -> service.add(1L, "u1"));
        assertEquals(ErrorCode.PRODUCT_IMAGES_EXCEED.getCode(), ex.getCode());
    }

    @Test
    void removeByProductIdDelegates() {
        when(productImageMapper.deleteByProductId(1L)).thenReturn(1);
        assertEquals(1, service.removeByProductId(1L));
    }
}
