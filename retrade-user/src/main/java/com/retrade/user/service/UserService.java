package com.retrade.user.service;

import com.retrade.common.api.UserApi;
import com.retrade.common.core.domain.PageVO;
import com.retrade.user.dto.AddressRequest;
import com.retrade.user.dto.AdminUserVO;
import com.retrade.user.dto.CreditVO;
import com.retrade.user.dto.UpdateProfileRequest;
import com.retrade.user.dto.UserAddressVO;
import com.retrade.user.dto.UserVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 用户资料与地址业务接口（步骤 4）。同时实现跨模块 {@link UserApi} 契约，供交易域取收货地址。
 *
 * <p>所有方法以 {@code memberId} 为调用方身份，地址类操作强制校验归属。</p>
 */
public interface UserService extends UserApi {

    /** 获取当前用户资料（phone/email 脱敏） */
    UserVO getProfile(Long memberId);

    /** 更新资料（nickname/intro/avatar 可选） */
    UserVO updateProfile(Long memberId, UpdateProfileRequest request);

    /**
     * 上传头像，返回可访问 URL。
     * M1 阶段为模拟地址（不落 MinIO），步骤 6 替换为真实 MinIO 上传并持久化。
     */
    String uploadAvatar(Long memberId, MultipartFile file);

    /** 收货地址列表（按默认优先、id 升序） */
    List<UserAddressVO> listAddresses(Long memberId);

    /** 单个地址详情（校验归属） */
    UserAddressVO getAddressDetail(Long memberId, Long id);

    /** 新增地址（isDefault=1 时清掉其余默认标记） */
    Long createAddress(Long memberId, AddressRequest request);

    /** 更新地址（仅本人） */
    UserAddressVO updateAddress(Long memberId, Long id, AddressRequest request);

    /** 删除地址（软删，仅本人） */
    void deleteAddress(Long memberId, Long id);

    /** 设为默认地址（仅本人） */
    void setDefaultAddress(Long memberId, Long id);

    /** 当前信用分 + 流水（M1 流水固定为空列表） */
    CreditVO getCredit(Long memberId);

    // ===== 后台管理员接口（步骤 7） =====

    /**
     * 后台用户分页列表（脱敏）。
     *
     * @param adminId 操作者（M1 暂为 memberId，M4 改接 sys_user 管理员）
     * @param page    从 1 开始；size 上限 100
     * @param keyword 用户名/昵称/手机号模糊匹配（可空）
     * @param status  状态过滤 0 禁用 / 1 正常（可空）
     */
    PageVO<AdminUserVO> listUsers(Long adminId, int page, int size, String keyword, Integer status);

    /**
     * 封禁 / 解禁用户（status：0 禁用 / 1 正常）。幂等：状态相同直接返回。禁止操作自己。
     */
    void updateUserStatus(Long adminId, Long userId, int status);

    /**
     * 取会员角色码（RBAC 校验用，retrade-common 的 {@code RequireAdmin} 切面调用）。
     *
     * @param memberId member.id
     * @return 角色码（0 普通 / 1 认证商家 / 2 平台管理员）
     */
    Integer getMemberRole(Long memberId);
}
