package com.retrade.user.service.impl;

import com.retrade.user.domain.UserAddress;
import com.retrade.user.mapper.UserAddressMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

/**
 * UserAddressServiceImpl 单元测试：收货地址 CRUD 与默认地址维护，均为 Mapper 委托。
 */
@ExtendWith(MockitoExtension.class)
class UserAddressServiceImplTest {

    @Mock
    private UserAddressMapper userAddressMapper;

    private UserAddressServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserAddressServiceImpl(userAddressMapper);
    }

    @Test
    void listAndReadDelegateToMapper() {
        UserAddress addr = new UserAddress();
        addr.setId(7L);
        when(userAddressMapper.selectByUserId(1L)).thenReturn(List.of(addr));
        when(userAddressMapper.selectById(7L)).thenReturn(addr);

        assertEquals(List.of(addr), service.listByUserId(1L));
        assertSame(addr, service.selectById(7L, 1L));
    }

    @Test
    void createReturnsGeneratedId() {
        doAnswer(inv -> {
            inv.<UserAddress>getArgument(0).setId(9L);
            return null;
        }).when(userAddressMapper).insert(any(UserAddress.class));

        assertEquals(9L, service.create(new UserAddress()));
    }

    @Test
    void writeOperationsDelegateToMapper() {
        UserAddress addr = new UserAddress();
        addr.setId(7L);
        when(userAddressMapper.update(addr)).thenReturn(1);
        when(userAddressMapper.deleteById(7L, 1L)).thenReturn(1);
        when(userAddressMapper.clearDefault(1L)).thenReturn(2);
        when(userAddressMapper.countDefault(1L)).thenReturn(0);
        when(userAddressMapper.setDefault(7L, 1L)).thenReturn(1);

        assertEquals(1, service.update(addr));
        assertEquals(1, service.remove(7L, 1L));
        assertEquals(2, service.clearDefault(1L));
        assertEquals(0, service.countDefault(1L));
        assertEquals(1, service.setDefault(7L, 1L));
    }
}
