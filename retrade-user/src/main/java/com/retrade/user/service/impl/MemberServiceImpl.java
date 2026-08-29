package com.retrade.user.service.impl;

import com.retrade.user.domain.Member;
import com.retrade.user.mapper.MemberMapper;
import com.retrade.user.service.MemberService;
import org.springframework.stereotype.Service;

import java.util.List;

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
    public Member selectByPhone(String phone) {
        return memberMapper.selectByPhone(phone);
    }

    @Override
    public Member selectByEmail(String email) {
        return memberMapper.selectByEmail(email);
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
    public int updateProfile(Long id, String nickname, String intro, String avatar) {
        return memberMapper.updateProfile(id, nickname, intro, avatar);
    }

    @Override
    public int updateStatus(Long id, Integer status) {
        return memberMapper.updateStatus(id, status);
    }

    @Override
    public int touchLastLogin(Long id) {
        return memberMapper.touchLastLogin(id);
    }

    @Override
    public List<Member> selectPage(int offset, int size, String keyword, Integer status) {
        return memberMapper.selectPage(offset, size, keyword, status);
    }

    @Override
    public long countByCondition(String keyword, Integer status) {
        return memberMapper.countByCondition(keyword, status);
    }
}
