package com.retrade.common.api;

import com.retrade.common.api.dto.AddressSnapshot;
import com.retrade.common.api.dto.SellerBrief;

import java.util.Map;
import java.util.Set;

/**
 * 用户域对外能力（跨模块调用契约，置于 retrade-common）。
 *
 * <p>交易域（retrade-trade）下单时通过本接口取本人收货地址快照，<b>不直接持有 user 的 DB mapper</b>。
 * 实现由 {@code retrade-user} 提供。</p>
 */
public interface UserApi {

    /**
     * 取本人收货地址快照（用于写入订单 address_snapshot）。
     *
     * @param addressId 地址 id
     * @param userId    当前用户 member.id
     * @return 地址快照
     * @throws com.retrade.common.core.exception.BizException 地址不存在或非本人 → A3007
     */
    AddressSnapshot getAddress(Long addressId, Long userId);

    /**
     * 批量取卖家公开概要（搜索 / 订单列表补全卖家昵称头像信用分用）。
     *
     * @param sellerIds 卖家 member.id 集合
     * @return member.id → 卖家公开概要（不存在的 id 不出现在 map 中）
     */
    Map<Long, SellerBrief> getSellerBriefs(Set<Long> sellerIds);

    /**
     * 取会员角色码（RBAC 校验用，retrade-common 的 {@code RequireAdmin} 切面调用）。
     *
     * @param memberId member.id
     * @return 角色码（0 普通 / 1 认证商家 / 2 平台管理员）；会员不存在返回 null
     */
    Integer getMemberRole(Long memberId);

    /**
     * 封禁 / 解禁用户（后台 RBAC 端点调用）。
     *
     * @param adminId 操作者 member.id（平台管理员 role=2）
     * @param userId  目标用户 member.id
     * @param status  0 禁用 / 1 正常
     * @throws com.retrade.common.core.exception.BizException 用户不存在 → A0004；
     *         状态非法 → A1008；操作自己 → A0006
     */
    void updateUserStatus(Long adminId, Long userId, int status);
}
