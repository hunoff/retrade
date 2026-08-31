package com.retrade.user.service.impl;

import com.retrade.common.core.exception.BizException;
import com.retrade.common.storage.FileStorageService;
import com.retrade.user.domain.Member;
import com.retrade.user.domain.UserAddress;
import com.retrade.user.dto.AddressRequest;
import com.retrade.user.dto.UpdateProfileRequest;
import com.retrade.user.mapper.MemberMapper;
import com.retrade.user.service.MemberService;
import com.retrade.user.service.UserAddressService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * UserServiceImpl 单元测试：资料/头像/地址 CRUD、后台用户管理与状态变更、跨模块契约（地址快照 / 卖家概要）。
 * 重点是各类归属校验与幂等分支。
 */
@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private MemberService memberService;
    @Mock
    private UserAddressService userAddressService;
    @Mock
    private FileStorageService fileStorageService;
    @Mock
    private MemberMapper memberMapper;

    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserServiceImpl(memberService, userAddressService, fileStorageService, memberMapper);
    }

    // ===== 资料 =====

    @Test
    void getProfileReturnsMaskedContactInfo() {
        when(memberService.selectById(1L)).thenReturn(member(1L));

        var vo = service.getProfile(1L);

        assertEquals(1L, vo.getId());
        assertEquals("138****0000", vo.getPhone());
    }

    @Test
    void getProfileRejectsMissingMember() {
        when(memberService.selectById(9L)).thenReturn(null);
        assertCode("A0004", () -> service.getProfile(9L));
    }

    @Test
    void updateProfileAppliesTrimmedValues() {
        when(memberService.selectById(1L)).thenReturn(member(1L));
        UpdateProfileRequest req = new UpdateProfileRequest();
        req.setNickname("  新昵称  ");
        req.setIntro("  简介  ");

        service.updateProfile(1L, req);

        verify(memberService).updateProfile(1L, "新昵称", "简介", null);
    }

    @Test
    void updateProfileRejectsBlankRequestOrOversizeFields() {
        when(memberService.selectById(1L)).thenReturn(member(1L));

        assertCode("A0001", () -> service.updateProfile(1L, null));

        UpdateProfileRequest longNick = new UpdateProfileRequest();
        longNick.setNickname("x".repeat(51));
        assertCode("A0001", () -> service.updateProfile(1L, longNick));

        UpdateProfileRequest longIntro = new UpdateProfileRequest();
        longIntro.setIntro("x".repeat(201));
        assertCode("A0001", () -> service.updateProfile(1L, longIntro));

        UpdateProfileRequest longAvatar = new UpdateProfileRequest();
        longAvatar.setAvatar("x".repeat(256));
        assertCode("A0001", () -> service.updateProfile(1L, longAvatar));
    }

    @Test
    void uploadAvatarStoresUrlAndUpdatesProfile() {
        when(memberService.selectById(1L)).thenReturn(member(1L));
        MultipartFile file = org.mockito.Mockito.mock(MultipartFile.class);
        when(fileStorageService.uploadImage(file, "avatar")).thenReturn("https://img/a.png");

        String url = service.uploadAvatar(1L, file);

        assertEquals("https://img/a.png", url);
        verify(memberService).updateProfile(eq(1L), isNull(), isNull(), eq("https://img/a.png"));
    }

    // ===== 地址 =====

    @Test
    void listAddressesMapsToVos() {
        when(userAddressService.listByUserId(1L)).thenReturn(List.of(address(7L, 1L)));
        assertEquals(1, service.listAddresses(1L).size());
    }

    @Test
    void getAddressDetailRejectsMissingOrForeignAddress() {
        when(userAddressService.selectById(7L, 1L)).thenReturn(null);
        assertCode("A0004", () -> service.getAddressDetail(1L, 7L));

        when(userAddressService.selectById(7L, 1L)).thenReturn(address(7L, 99L));
        assertCode("A1007", () -> service.getAddressDetail(1L, 7L));
    }

    @Test
    void createAddressClearsPreviousDefaultWhenMarkedDefault() {
        when(memberService.selectById(1L)).thenReturn(member(1L));
        when(userAddressService.create(any(UserAddress.class))).thenReturn(8L);
        AddressRequest req = addressReq();
        req.setIsDefault(1);

        Long id = service.createAddress(1L, req);

        assertEquals(8L, id);
        verify(userAddressService).clearDefault(1L);
    }

    @Test
    void createAddressRejectsIncompleteRequest() {
        when(memberService.selectById(1L)).thenReturn(member(1L));
        AddressRequest req = addressReq();
        req.setReceiver("  ");
        assertCode("A0001", () -> service.createAddress(1L, req));
    }

    @Test
    void updateAddressClearsDefaultOnlyWhenPromoting() {
        UserAddress existing = address(7L, 1L);
        existing.setIsDefault(0);
        when(userAddressService.selectById(7L, 1L)).thenReturn(existing);
        when(userAddressService.update(existing)).thenReturn(1);
        when(userAddressService.selectById(7L, 1L)).thenReturn(existing);
        AddressRequest req = addressReq();
        req.setIsDefault(1);

        service.updateAddress(1L, 7L, req);

        verify(userAddressService).clearDefault(1L);
    }

    @Test
    void deleteAddressRejectsWhenNothingRemoved() {
        when(userAddressService.selectById(7L, 1L)).thenReturn(address(7L, 1L));
        when(userAddressService.remove(7L, 1L)).thenReturn(0);
        assertCode("A0004", () -> service.deleteAddress(1L, 7L));
    }

    @Test
    void setDefaultAddressRejectsWhenNothingUpdated() {
        when(userAddressService.selectById(7L, 1L)).thenReturn(address(7L, 1L));
        when(userAddressService.setDefault(7L, 1L)).thenReturn(0);
        assertCode("A0004", () -> service.setDefaultAddress(1L, 7L));
    }

    // ===== 后台管理 =====

    @Test
    void listUsersClampsPagingBounds() {
        when(memberService.countByCondition("tom", null)).thenReturn(1L);
        when(memberService.selectPage(0, 20, "tom", null)).thenReturn(List.of(member(1L)));

        var page = service.listUsers(2L, 0, 0, "tom", null);

        assertEquals(1L, page.getTotal());
        assertEquals(1, page.getPage());
        assertEquals(20, page.getSize());
    }

    @Test
    void listUsersCapsSizeAt100() {
        when(memberService.countByCondition(null, null)).thenReturn(0L);
        when(memberService.selectPage(0, 100, null, null)).thenReturn(List.of());

        assertEquals(100, service.listUsers(2L, 1, 999, null, null).getSize());
    }

    @Test
    void updateUserStatusRejectsIllegalStatusAndSelfOperation() {
        assertCode("A1008", () -> service.updateUserStatus(2L, 3L, 2));
        assertCode("A0006", () -> service.updateUserStatus(2L, 2L, 0));
    }

    @Test
    void updateUserStatusSkipsWriteWhenUnchanged() {
        Member m = member(3L);
        m.setStatus(0);
        when(memberService.selectById(3L)).thenReturn(m);

        service.updateUserStatus(2L, 3L, 0);

        verify(memberService, never()).updateStatus(any(), any());
    }

    @Test
    void updateUserStatusAppliesChange() {
        Member m = member(3L);
        m.setStatus(1);
        when(memberService.selectById(3L)).thenReturn(m);

        service.updateUserStatus(2L, 3L, 0);

        verify(memberService).updateStatus(3L, 0);
    }

    // ===== 跨模块契约 =====

    @Test
    void getAddressSnapshotRejectsMissingOrForeignAddress() {
        when(userAddressService.selectById(7L, 1L)).thenReturn(null);
        assertCode("A3007", () -> service.getAddress(7L, 1L));

        when(userAddressService.selectById(7L, 1L)).thenReturn(address(7L, 99L));
        assertCode("A3007", () -> service.getAddress(7L, 1L));
    }

    @Test
    void getAddressSnapshotReturnsSnapshot() {
        when(userAddressService.selectById(7L, 1L)).thenReturn(address(7L, 1L));

        var snapshot = service.getAddress(7L, 1L);

        assertEquals("张三", snapshot.getReceiver());
        assertEquals("科技园1号", snapshot.getDetail());
    }

    @Test
    void getSellerBriefsHandlesEmptyAndPopulates() {
        assertTrue(service.getSellerBriefs(Set.of()).isEmpty());
        assertTrue(service.getSellerBriefs(null).isEmpty());

        when(memberMapper.selectByIds(Set.of(2L))).thenReturn(List.of(member(2L)));

        Map<Long, ?> briefs = service.getSellerBriefs(Set.of(2L));

        assertEquals(1, briefs.size());
        assertTrue(briefs.containsKey(2L));
    }

    @Test
    void getMemberRoleReturnsRole() {
        when(memberService.selectById(2L)).thenReturn(member(2L));
        assertEquals(0, service.getMemberRole(2L));

        when(memberService.selectById(9L)).thenReturn(null);
        assertCode("A0004", () -> service.getMemberRole(9L));
    }

    @Test
    void getCreditReturnsScoreWithEmptyLog() {
        when(memberService.selectById(1L)).thenReturn(member(1L));

        var credit = service.getCredit(1L);

        assertEquals(100, credit.getCreditScore());
        assertTrue(credit.getLogs().isEmpty());
    }

    // ===== 辅助 =====

    private void assertCode(String expected, Runnable action) {
        BizException ex = assertThrows(BizException.class, action::run);
        assertEquals(expected, ex.getCode(),
                () -> "期望错误码 " + expected + "，实际 " + ex.getCode() + "：" + ex.getMsg());
    }

    private Member member(Long id) {
        Member m = new Member();
        m.setId(id);
        m.setUsername("user" + id);
        m.setNickname("用户" + id);
        m.setPhone("13800000000");
        m.setEmail("user@example.com");
        m.setCreditScore(100);
        m.setRole(0);
        m.setStatus(1);
        return m;
    }

    private UserAddress address(Long id, Long userId) {
        UserAddress a = new UserAddress();
        a.setId(id);
        a.setUserId(userId);
        a.setReceiver("张三");
        a.setPhone("13800000000");
        a.setProvince("广东省");
        a.setCity("深圳市");
        a.setDistrict("南山区");
        a.setDetail("科技园1号");
        a.setIsDefault(0);
        return a;
    }

    private AddressRequest addressReq() {
        AddressRequest r = new AddressRequest();
        r.setReceiver("张三");
        r.setPhone("13800000000");
        r.setProvince("广东省");
        r.setCity("深圳市");
        r.setDistrict("南山区");
        r.setDetail("科技园1号");
        r.setIsDefault(0);
        return r;
    }
}
