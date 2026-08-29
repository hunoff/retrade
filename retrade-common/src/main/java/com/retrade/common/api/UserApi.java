package com.retrade.common.api;

import com.retrade.common.api.dto.AddressSnapshot;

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
}
