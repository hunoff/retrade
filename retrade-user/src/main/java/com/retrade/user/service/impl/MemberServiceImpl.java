package com.retrade.user.service.impl;

import com.retrade.user.domain.Member;
import com.retrade.user.mapper.MemberMapper;
import com.retrade.user.service.MemberService;
import org.springframework.stereotype.Service;

/**
 * 平台用户业务实现。
 */
@Service
public class MemberServiceImpl implements MemberService {

    private final MemberMapper memberMapper;

    public MemberServiceImpl(MemberMapper memberMapper) {
        this.memberMapper = memberMapper;
    }

    @Override
    public Member selectById(Long id) {
        return memberMapper.selectById(id);
    }

    @Override
    public Member selectByUsername(String username) {
        return memberMapper.selectByUsername(username);
    }

    @Override
    public boolean existsByUsername(String username) {
        return memberMapper.countByUsername(username) > 0;
    }

    @Override
    public boolean existsByPhone(String phone) {
        return memberMapper.countByPhone(phone) > 0;
    }

    @Override
    public boolean existsByEmail(String email) {
        return memberMapper.countByEmail(email) > 0;
    }

    @Override
    public Long create(Member member) {
        memberMapper.insert(member);
        return member.getId();
    }

    @Override
    public int update(Member member) {
        return memberMapper.updateById(member);
    }

    @Override
    public int updateStatus(Long id, Integer status) {
        return memberMapper.updateStatus(id, status);
    }

    @Override
    public int touchLastLogin(Long id) {
        return memberMapper.touchLastLogin(id);
    }
}
