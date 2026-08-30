package com.retrade.common.api;

import com.retrade.common.api.dto.CreditLogVO;

import java.util.List;

/**
 * 信用分域对外能力（跨模块调用契约，置于 retrade-common）。
 *
 * <p>实现由 {@code retrade-user} 提供（M4 步骤2 落地）。评价、仲裁、违规等场景
 * 通过 {@link #changeCredit} 调整 {@code member.credit_score} 并写 {@code user_credit_log}。</p>
 */
public interface CreditApi {

    /**
     * 调整信用分（BR5）。下限 0，不会扣成负数。
     *
     * @param memberId 会员 id
     * @param delta    变动值，正为加、负为扣
     * @param reason   变更原因（中文摘要，落日志）
     * @param refType  关联业务类型（review/arbitration/violation/...）
     * @param refId    关联业务 id
     */
    void changeCredit(Long memberId, int delta, String reason, String refType, Long refId);

    /**
     * 取单条信用分变动日志。
     */
    CreditLogVO getCreditLog(Long id);

    /**
     * 某会员的信用分变动历史（分页，page 从 1 起）。
     */
    List<CreditLogVO> listCreditLogsByMember(Long memberId, int page, int size);
}
