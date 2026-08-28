package com.retrade.user.service;

import com.retrade.user.domain.UserAddress;

import java.util.List;

/**
 * 收货地址业务接口。
 */
public interface UserAddressService {

    List<UserAddress> listByUserId(Long userId);

    UserAddress selectById(Long id, Long userId);

    /** 持久化并返回新地址主键 */
    Long create(UserAddress address);

    int update(UserAddress address);

    int remove(Long id, Long userId);

    /** 清空某用户所有默认地址标记（设置新默认前调用） */
    int clearDefault(Long userId);

    int countDefault(Long userId);

    /** 将指定地址设为默认（仅本人） */
    int setDefault(Long id, Long userId);
}
