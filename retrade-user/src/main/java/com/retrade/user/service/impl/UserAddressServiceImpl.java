package com.retrade.user.service.impl;

import com.retrade.user.domain.UserAddress;
import com.retrade.user.mapper.UserAddressMapper;
import com.retrade.user.service.UserAddressService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 收货地址业务实现。
 */
@Service
public class UserAddressServiceImpl implements UserAddressService {

    private final UserAddressMapper userAddressMapper;

    public UserAddressServiceImpl(UserAddressMapper userAddressMapper) {
        this.userAddressMapper = userAddressMapper;
    }

    @Override
    public List<UserAddress> listByUserId(Long userId) {
        return userAddressMapper.selectByUserId(userId);
    }

    @Override
    public UserAddress selectById(Long id, Long userId) {
        return userAddressMapper.selectById(id);
    }

    @Override
    public Long create(UserAddress address) {
        userAddressMapper.insert(address);
        return address.getId();
    }

    @Override
    public int update(UserAddress address) {
        return userAddressMapper.update(address);
    }

    @Override
    public int remove(Long id, Long userId) {
        return userAddressMapper.deleteById(id, userId);
    }

    @Override
    public int clearDefault(Long userId) {
        return userAddressMapper.clearDefault(userId);
    }

    @Override
    public int countDefault(Long userId) {
        return userAddressMapper.countDefault(userId);
    }

    @Override
    public int setDefault(Long id, Long userId) {
        return userAddressMapper.setDefault(id, userId);
    }
}
