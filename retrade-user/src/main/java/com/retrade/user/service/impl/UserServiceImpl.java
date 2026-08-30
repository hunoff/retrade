package com.retrade.user.service.impl;

import com.retrade.common.api.dto.AddressSnapshot;
import com.retrade.common.api.dto.SellerBrief;
import com.retrade.common.core.domain.PageVO;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.common.storage.FileStorageService;
import com.retrade.user.domain.Member;
import com.retrade.user.domain.UserAddress;
import com.retrade.user.dto.AddressRequest;
import com.retrade.user.dto.AdminUserVO;
import com.retrade.user.dto.CreditVO;
import com.retrade.user.dto.UpdateProfileRequest;
import com.retrade.user.dto.UserAddressVO;
import com.retrade.user.dto.UserVO;
import com.retrade.user.mapper.MemberMapper;
import com.retrade.user.service.MemberService;
import com.retrade.user.service.UserAddressService;
import com.retrade.user.service.UserService;
import com.retrade.user.util.MaskUtil;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户资料与地址业务实现（步骤 4，头像上传在步骤 6 接入 MinIO）。
 *
 * <p>参数校验一律走显式判空 + {@link BizException}，而不是 {@code @Valid}：
 * RuoYi 的 {@code GlobalExceptionHandler} 已接管 {@code MethodArgumentNotValidException} 并返回 AjaxResult，
 * C2C 接口若用它会导致响应结构与《P0 接口契约》的统一 {@code Result} 不一致。</p>
 */
@Service
public class UserServiceImpl implements UserService {

    /** 头像在对象存储中的目录 */
    private static final String AVATAR_FOLDER = "avatar";

    private final MemberService memberService;
    private final UserAddressService userAddressService;
    private final FileStorageService fileStorageService;
    private final MemberMapper memberMapper;

    public UserServiceImpl(MemberService memberService,
                           UserAddressService userAddressService,
                           FileStorageService fileStorageService,
                           MemberMapper memberMapper) {
        this.memberService = memberService;
        this.userAddressService = userAddressService;
        this.fileStorageService = fileStorageService;
        this.memberMapper = memberMapper;
    }

    @Override
    public UserVO getProfile(Long memberId) {
        return toVO(requireMember(memberId));
    }

    @Override
    public UserVO updateProfile(Long memberId, UpdateProfileRequest request) {
        requireMember(memberId);
        if (request == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }

        String nickname = trimToNull(request.getNickname());
        String intro = trimToNull(request.getIntro());
        String avatar = trimToNull(request.getAvatar());

        if (nickname != null && nickname.length() > 50) {
            throw new BizException(ErrorCode.PARAM_INVALID, "昵称不能超过50字");
        }
        if (intro != null && intro.length() > 200) {
            throw new BizException(ErrorCode.PARAM_INVALID, "简介不能超过200字");
        }
        if (avatar != null && avatar.length() > 255) {
            throw new BizException(ErrorCode.PARAM_INVALID, "头像地址不能超过255字符");
        }

        memberService.updateProfile(memberId, nickname, intro, avatar);
        return toVO(memberService.selectById(memberId));
    }

    @Override
    public String uploadAvatar(Long memberId, MultipartFile file) {
        requireMember(memberId);
        // 图片类型（jpg/png/webp/gif）与大小（≤5MB）由 FileStorageService 统一校验
        String url = fileStorageService.uploadImage(file, AVATAR_FOLDER);
        memberService.updateProfile(memberId, null, null, url);
        return url;
    }

    @Override
    public List<UserAddressVO> listAddresses(Long memberId) {
        return userAddressService.listByUserId(memberId).stream().map(this::toAddressVO).toList();
    }

    @Override
    public UserAddressVO getAddressDetail(Long memberId, Long id) {
        return toAddressVO(requireOwnAddress(memberId, id));
    }

    @Override
    public Long createAddress(Long memberId, AddressRequest request) {
        requireMember(memberId);
        validateAddressRequest(request);

        int isDefault = request.getIsDefault() != null && request.getIsDefault() == 1 ? 1 : 0;
        if (isDefault == 1) {
            userAddressService.clearDefault(memberId);
        }

        LocalDateTime now = LocalDateTime.now();
        UserAddress address = new UserAddress();
        address.setUserId(memberId);
        address.setReceiver(request.getReceiver().trim());
        address.setPhone(request.getPhone().trim());
        address.setProvince(request.getProvince().trim());
        address.setCity(request.getCity().trim());
        address.setDistrict(request.getDistrict().trim());
        address.setDetail(request.getDetail().trim());
        address.setIsDefault(isDefault);
        address.setDeleted(0);
        address.setCreatedAt(now);
        address.setUpdatedAt(now);

        return userAddressService.create(address);
    }

    @Override
    public UserAddressVO updateAddress(Long memberId, Long id, AddressRequest request) {
        UserAddress existing = requireOwnAddress(memberId, id);
        validateAddressRequest(request);

        int isDefault = request.getIsDefault() != null
                ? (request.getIsDefault() == 1 ? 1 : 0)
                : (existing.getIsDefault() == null ? 0 : existing.getIsDefault());
        // 由非默认改为默认时，先清掉其余默认地址，保证同一用户至多一个默认
        if (isDefault == 1 && !Objects.equals(existing.getIsDefault(), 1)) {
            userAddressService.clearDefault(memberId);
        }

        existing.setReceiver(request.getReceiver().trim());
        existing.setPhone(request.getPhone().trim());
        existing.setProvince(request.getProvince().trim());
        existing.setCity(request.getCity().trim());
        existing.setDistrict(request.getDistrict().trim());
        existing.setDetail(request.getDetail().trim());
        existing.setIsDefault(isDefault);
        existing.setUpdatedAt(LocalDateTime.now());

        userAddressService.update(existing);
        return toAddressVO(userAddressService.selectById(id, memberId));
    }

    @Override
    public void deleteAddress(Long memberId, Long id) {
        requireOwnAddress(memberId, id);
        if (userAddressService.remove(id, memberId) == 0) {
            throw new BizException(ErrorCode.NOT_FOUND, "地址不存在");
        }
    }

    @Override
    public void setDefaultAddress(Long memberId, Long id) {
        requireOwnAddress(memberId, id);
        userAddressService.clearDefault(memberId);
        if (userAddressService.setDefault(id, memberId) == 0) {
            throw new BizException(ErrorCode.NOT_FOUND, "地址不存在");
        }
    }

    @Override
    public CreditVO getCredit(Long memberId) {
        Member member = requireMember(memberId);
        // user_credit_log 在 P1 才流水化，M1 固定返回空列表
        return new CreditVO(member.getCreditScore(), Collections.emptyList());
    }

    // ===== 后台管理员接口（步骤 7） =====

    @Override
    public PageVO<AdminUserVO> listUsers(Long adminId, int page, int size, String keyword, Integer status) {
        if (page < 1) {
            page = 1;
        }
        if (size < 1) {
            size = 20;
        }
        if (size > 100) {
            size = 100;
        }
        long total = memberService.countByCondition(keyword, status);
        List<Member> rows = memberService.selectPage((page - 1) * size, size, keyword, status);
        return new PageVO<>(rows.stream().map(this::toAdminVO).toList(), total, page, size);
    }

    @Override
    public void updateUserStatus(Long adminId, Long userId, int status) {
        if (status != 0 && status != 1) {
            throw new BizException(ErrorCode.USER_STATUS_INVALID);
        }
        // 防止管理员误操作自己账号（M1 操作者即 memberId）
        if (Objects.equals(adminId, userId)) {
            throw new BizException(ErrorCode.BIZ_REJECTED, "不能操作自己账号的状态");
        }
        Member member = requireMember(userId);
        // 幂等：状态相同直接返回，不产生无效写
        if (Objects.equals(member.getStatus(), status)) {
            return;
        }
        memberService.updateStatus(userId, status);
    }

    // ===== 跨模块契约（交易域下单取地址快照） =====

    @Override
    public AddressSnapshot getAddress(Long addressId, Long userId) {
        UserAddress address = userAddressService.selectById(addressId, userId);
        if (address == null) {
            throw new BizException(ErrorCode.ADDRESS_MISSING);
        }
        if (!Objects.equals(address.getUserId(), userId)) {
            throw new BizException(ErrorCode.ADDRESS_MISSING);
        }
        return new AddressSnapshot(address.getReceiver(), address.getPhone(), address.getProvince(),
                address.getCity(), address.getDistrict(), address.getDetail());
    }

    // ===== 跨模块契约（搜索/订单补全卖家公开概要） =====

    @Override
    public Map<Long, SellerBrief> getSellerBriefs(Set<Long> sellerIds) {
        if (sellerIds == null || sellerIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Member> members = memberMapper.selectByIds(sellerIds);
        if (members.isEmpty()) {
            return Collections.emptyMap();
        }
        // 不存在的 id 自然不出现在 map 中，调用方按 id 取用即可
        return members.stream()
                .collect(Collectors.toMap(
                        Member::getId,
                        m -> new SellerBrief(m.getId(), m.getNickname(), m.getAvatar(), m.getCreditScore()),
                        (a, b) -> b));
    }

    private AdminUserVO toAdminVO(Member member) {
        AdminUserVO vo = new AdminUserVO();
        vo.setId(member.getId());
        vo.setUsername(member.getUsername());
        vo.setNickname(member.getNickname());
        vo.setPhone(MaskUtil.maskPhone(member.getPhone()));
        vo.setEmail(MaskUtil.maskEmail(member.getEmail()));
        vo.setRole(member.getRole());
        vo.setRoleText(member.getRole() != null && member.getRole() == 1 ? "认证商家" : "普通用户");
        vo.setStatus(member.getStatus());
        vo.setStatusText(member.getStatus() != null && member.getStatus() == 1 ? "正常" : "禁用");
        vo.setCreditScore(member.getCreditScore());
        vo.setCreatedAt(member.getCreatedAt());
        return vo;
    }

    // ===== 私有辅助 =====

    private Member requireMember(Long memberId) {
        Member member = memberId == null ? null : memberService.selectById(memberId);
        if (member == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return member;
    }

    @Override
    public Integer getMemberRole(Long memberId) {
        Member member = requireMember(memberId);
        return member.getRole();
    }

    /** 取地址并强制校验归属（mapper 的 selectById 未带 userId 条件，必须在此兜底） */
    private UserAddress requireOwnAddress(Long memberId, Long id) {
        UserAddress address = userAddressService.selectById(id, memberId);
        if (address == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "地址不存在");
        }
        if (!Objects.equals(address.getUserId(), memberId)) {
            throw new BizException(ErrorCode.ADDRESS_INVALID);
        }
        return address;
    }

    private void validateAddressRequest(AddressRequest request) {
        if (request == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        requireText(request.getReceiver(), "收货人", 32);
        requireText(request.getPhone(), "收货电话", 20);
        requireText(request.getProvince(), "省份", 32);
        requireText(request.getCity(), "城市", 32);
        requireText(request.getDistrict(), "区县", 32);
        requireText(request.getDetail(), "详细地址", 255);
    }

    private void requireText(String value, String label, int max) {
        if (value == null || value.trim().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, label + "不能为空");
        }
        if (value.trim().length() > max) {
            throw new BizException(ErrorCode.PARAM_INVALID, label + "不能超过" + max + "字");
        }
    }

    /** null / 空白串统一视为「不更新」 */
    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private UserVO toVO(Member member) {
        UserVO vo = new UserVO();
        vo.setId(member.getId());
        vo.setUsername(member.getUsername());
        vo.setNickname(member.getNickname());
        vo.setAvatar(member.getAvatar());
        vo.setIntro(member.getIntro());
        vo.setCreditScore(member.getCreditScore());
        vo.setRole(member.getRole());
        vo.setStatus(member.getStatus());
        vo.setPhone(MaskUtil.maskPhone(member.getPhone()));
        vo.setEmail(MaskUtil.maskEmail(member.getEmail()));
        vo.setCreatedAt(member.getCreatedAt());
        return vo;
    }

    private UserAddressVO toAddressVO(UserAddress address) {
        UserAddressVO vo = new UserAddressVO();
        vo.setId(address.getId());
        vo.setReceiver(address.getReceiver());
        vo.setPhone(address.getPhone());
        vo.setProvince(address.getProvince());
        vo.setCity(address.getCity());
        vo.setDistrict(address.getDistrict());
        vo.setDetail(address.getDetail());
        vo.setIsDefault(address.getIsDefault());
        vo.setCreatedAt(address.getCreatedAt());
        return vo;
    }
}
