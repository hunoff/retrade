package com.retrade.user.service.impl;

import com.retrade.user.domain.Member;
import com.retrade.user.mapper.MemberMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

/**
 * MemberServiceImpl 单元测试：查询/存在性判定/写入均委托 MemberMapper，
 * 重点校验存在性判定把 count 转为布尔、create 回填自增 id。
 */
@ExtendWith(MockitoExtension.class)
class MemberServiceImplTest {

    @Mock
    private MemberMapper memberMapper;

    private MemberServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new MemberServiceImpl(memberMapper);
    }

    @Test
    void lookupsDelegateToMapper() {
        Member m = new Member();
        m.setId(1L);
        when(memberMapper.selectById(1L)).thenReturn(m);
        when(memberMapper.selectByUsername("tom")).thenReturn(m);
        when(memberMapper.selectByPhone("13800000000")).thenReturn(m);
        when(memberMapper.selectByEmail("a@b.com")).thenReturn(m);

        assertSame(m, service.selectById(1L));
        assertSame(m, service.selectByUsername("tom"));
        assertSame(m, service.selectByPhone("13800000000"));
        assertSame(m, service.selectByEmail("a@b.com"));
    }

    @Test
    void existenceConvertsCountToBoolean() {
        when(memberMapper.countByUsername("tom")).thenReturn(1);
        when(memberMapper.countByUsername("none")).thenReturn(0);
        when(memberMapper.countByPhone("13800000000")).thenReturn(2);
        when(memberMapper.countByEmail("a@b.com")).thenReturn(0);

        assertTrue(service.existsByUsername("tom"));
        assertFalse(service.existsByUsername("none"));
        assertTrue(service.existsByPhone("13800000000"));
        assertFalse(service.existsByEmail("a@b.com"));
    }

    @Test
    void createReturnsGeneratedId() {
        doAnswer(inv -> {
            inv.<Member>getArgument(0).setId(55L);
            return null;
        }).when(memberMapper).insert(any(Member.class));

        assertEquals(55L, service.create(new Member()));
    }

    @Test
    void writesDelegateToMapper() {
        Member m = new Member();
        m.setId(1L);
        when(memberMapper.updateById(m)).thenReturn(1);
        when(memberMapper.updateProfile(1L, "昵称", "简介", "avatar.png")).thenReturn(1);
        when(memberMapper.updateStatus(1L, 0)).thenReturn(1);
        when(memberMapper.touchLastLogin(1L)).thenReturn(1);
        when(memberMapper.selectPage(0, 10, "tom", 1)).thenReturn(List.of(m));
        when(memberMapper.countByCondition("tom", 1)).thenReturn(1L);

        assertEquals(1, service.update(m));
        assertEquals(1, service.updateProfile(1L, "昵称", "简介", "avatar.png"));
        assertEquals(1, service.updateStatus(1L, 0));
        assertEquals(1, service.touchLastLogin(1L));
        assertEquals(List.of(m), service.selectPage(0, 10, "tom", 1));
        assertEquals(1L, service.countByCondition("tom", 1));
    }
}
