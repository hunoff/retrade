package com.retrade.user.service;

import com.retrade.user.domain.Member;

/**
 * 平台用户业务接口。
 *
 * <p>步骤 2 仅提供持久化骨架，供步骤 3 认证接口（注册/登录/资料）消费。</p>
 */
public interface MemberService {

    Member selectById(Long id);

    Member selectByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByPhone(String phone);

    boolean existsByEmail(String email);

    /** 持久化并返回新用户主键 */
    Long create(Member member);

    int update(Member member);

    int updateStatus(Long id, Integer status);

    /** 更新最近登录时间（供登录成功时调用） */
    int touchLastLogin(Long id);
}
