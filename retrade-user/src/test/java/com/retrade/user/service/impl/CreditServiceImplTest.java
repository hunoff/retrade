package com.retrade.user.service.impl;

import com.retrade.common.core.exception.BizException;
import com.retrade.user.domain.Member;
import com.retrade.user.domain.UserCreditLog;
import com.retrade.user.mapper.MemberMapper;
import com.retrade.user.mapper.UserCreditLogMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CreditServiceImpl 单元测试（BR5）：验证信用分下限 0、流水落库、参数校验。
 */
@ExtendWith(MockitoExtension.class)
class CreditServiceImplTest {

    @Mock
    private MemberMapper memberMapper;
    @Mock
    private UserCreditLogMapper creditLogMapper;

    private CreditServiceImpl service;

    /**
     * 必须在 MockitoExtension 完成 @Mock 注入后再构造服务：
     * 若写成字段初始化器，构造时机早于 Mock 注入，注入的是 null。
     */
    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        service = new CreditServiceImpl(memberMapper, creditLogMapper);
    }

    @Test
    void positiveDeltaIncreasesBalanceAndWritesLog() {
        Member member = new Member();
        member.setId(1L);
        member.setCreditScore(100);
        when(memberMapper.selectById(1L)).thenReturn(member);

        service.changeCredit(1L, 5, "订单评价 5 星", "review", 9L);

        verify(memberMapper).updateCreditScore(1L, 105);
        ArgumentCaptor<UserCreditLog> captor = ArgumentCaptor.forClass(UserCreditLog.class);
        verify(creditLogMapper).insert(captor.capture());
        assertEquals(5, captor.getValue().getChange());
        assertEquals(105, captor.getValue().getBalance());
    }

    @Test
    void negativeOverflowFloorsAtZero() {
        Member member = new Member();
        member.setId(1L);
        member.setCreditScore(50);
        when(memberMapper.selectById(1L)).thenReturn(member);

        service.changeCredit(1L, -200, "违规", "admin", 9L);

        verify(memberMapper).updateCreditScore(eq(1L), eq(0));
        ArgumentCaptor<UserCreditLog> captor = ArgumentCaptor.forClass(UserCreditLog.class);
        verify(creditLogMapper).insert(captor.capture());
        assertEquals(0, captor.getValue().getBalance());
        assertEquals(-200, captor.getValue().getChange());
    }

    @Test
    void nullMemberThrowsNotFound() {
        when(memberMapper.selectById(2L)).thenReturn(null);
        assertThrows(BizException.class, () -> service.changeCredit(2L, 5, "x", "review", 9L));
    }

    @Test
    void nullMemberIdThrows() {
        assertThrows(BizException.class, () -> service.changeCredit(null, 5, "x", "review", 9L));
    }
}
