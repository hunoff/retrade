package com.retrade.user.service.impl;

import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.user.domain.Member;
import com.retrade.user.domain.UserAddress;
import com.retrade.user.dto.AddressRequest;
import com.retrade.user.dto.CreditVO;
import com.retrade.user.dto.UpdateProfileRequest;
import com.retrade.user.dto.UserAddressVO;
import com.retrade.user.dto.UserVO;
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
import java.util.UUID;

/**
 * 用户资料与地址业务实现（步骤 4）。
 *
 * <p>参数校验一律走显式判空 + {@link BizException}，而不是 {@code @Valid}：
 * RuoYi 的 {@code GlobalExceptionHandler} 已接管 {@code MethodArgumentNotValidException} 并返回 AjaxResult，
 * C2C 接口若用它会导致响应结构与《P0 接口契约》的统一 {@code Result} 不一致。</p>
 */
@Service
public class UserServiceImpl implements UserService {

    /** 头像大小上限 5MB */
    private static final long MAX_AVATAR_SIZE = 5L * 1024 * 1024;

    private static final Set<String> ALLOWED_IMAGE_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

    private static final Map<String, String> EXT_BY_TYPE = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "image/gif", "gif");

    /** M1 阶段的模拟头像前缀；步骤 6 接入 MinIO 后替换为真实地址 */
    private static final String MOCK_AVATAR_PREFIX = "https://cdn.retrade.local/avatar/";

    private final MemberService memberService;
    private final UserAddressService userAddressService;

    public UserServiceImpl(MemberService memberService, UserAddressService userAddressService) {
        this.memberService = memberService;
        this.userAddressService = userAddressService;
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
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请选择要上传的图片");
        }
        if (file.getSize() > MAX_AVATAR_SIZE) {
            throw new BizException(ErrorCode.PARAM_INVALID, "图片不能超过5MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "仅支持 jpg/png/webp/gif 图片");
        }

        // M1 阶段不落对象存储，仅生成占位地址；步骤 6 接入 MinIO 后此处替换为真实上传
        String url = MOCK_AVATAR_PREFIX + UUID.randomUUID().toString().replace("-", "")
                + "." + EXT_BY_TYPE.get(contentType);
        memberService.updateProfile(memberId, null, null, url);
        return url;
    }

    @Override
    public List<UserAddressVO> listAddresses(Long memberId) {
        return userAddressService.listByUserId(memberId).stream().map(this::toAddressVO).toList();
    }

    @Override
    public UserAddressVO getAddress(Long memberId, Long id) {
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

    // ===== 私有辅助 =====

    private Member requireMember(Long memberId) {
        Member member = memberId == null ? null : memberService.selectById(memberId);
        if (member == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return member;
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
