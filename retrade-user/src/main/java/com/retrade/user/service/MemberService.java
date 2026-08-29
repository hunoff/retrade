package com.retrade.user.service;

import com.retrade.user.domain.Member;

import java.util.List;

/**
 * 平台用户业务接口。
 *
 * <p>步骤 2 仅提供持久化骨架，供步骤 3 认证接口（注册/登录/资料）消费。</p>
 */
public interface MemberService {

    Member selectById(Long id);

    Member selectByUsername(String username);

    Member selectByPhone(String phone);

    Member selectByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByPhone(String phone);

    boolean existsByEmail(String email);

    /** 持久化并返回新用户主键 */
    Long create(Member member);

    int update(Member member);

    /** 资料更新：仅更新非空字段（nickname/intro/avatar） */
    int updateProfile(Long id, String nickname, String intro, String avatar);

    int updateStatus(Long id, Integer status);

    /** 更新最近登录时间（供登录成功时调用） */
    int touchLastLogin(Long id);

    /** 后台用户分页（步骤 7）：按 id 倒序，关键字/状态可空 */
    List<Member> selectPage(int offset, int size, String keyword, Integer status);

    /** 后台用户分页计数（步骤 7） */
    long countByCondition(String keyword, Integer status);
}
