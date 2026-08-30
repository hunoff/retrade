package com.retrade.common.api;

import java.math.BigDecimal;

/**
 * 支付域对外能力（跨模块调用契约，置于 retrade-common）。
 *
 * <p>交易域（retrade-trade）下单时通过本接口创建支付单，<b>不直接持有 payment 的 DB mapper</b>。
 * 实现由 {@code retrade-payment} 提供。本期 channel 固定 {@code sandbox}（见 M2 设计 §4 支付沙箱）。</p>
 */
public interface PaymentApi {

    /**
     * 创建支付单。
     *
     * @param orderId  订单主键
     * @param orderNo  业务订单号
     * @param buyerId  付款人 member.id
     * @param amount   支付金额
     * @return 支付流水号 payment_no（唯一键，供渠道回调查重 BR7）
     * @throws com.retrade.common.core.exception.BizException 创建失败 → A4001
     */
    String createPayment(Long orderId, String orderNo, Long buyerId, BigDecimal amount);

    /**
     * 按订单取支付流水号（用于下单幂等返回同单 / 支付结果查询）。
     *
     * @return payment_no；订单无支付单时返回 {@code null}
     */
    String getPaymentNo(Long orderId);

    /**
     * 确认收货后担保打款（BR1）。
     *
     * <p>把托管资金结算给卖家：支付单推进到「已结算」，并写 {@code wallet_transactions}
     * 账本（direction=收入, refType=SETTLE）留痕。交易域在买家确认收货、订单进入
     * {@code COMPLETED} 后调用本方法。幂等：支付单已是「已结算」态时直接返回。</p>
     *
     * @param orderId   订单主键
     * @param sellerId  收款人 member.id（卖家）
     * @param amount    结算金额（恒为正）
     * @throws com.retrade.common.core.exception.BizException 支付单不存在 → A4001；结算失败 → A4002
     */
    void settle(Long orderId, Long sellerId, BigDecimal amount);

    /**
     * 申请售后/退款：创建 {@code after_sale} 记录（status=0 待处理）。
     *
     * <p>交易域在订单进入 {@code REFUNDING} 后调用本方法落售后单。仅创建申请记录，
     * 不做实际退款打款；实际退款（落 {@code payment_refund} + 标记 {@code payment.status=4}）
     * 由后续卖家同意/平台仲裁阶段经 {@code PaymentService.refund} 执行。</p>
     *
     * @param orderId   订单主键
     * @param buyerId   申请人(买家) member.id
     * @param type      1 仅退款 / 2 退货退款
     * @param reason    退款原因
     * @param amount    退款金额（恒为正，调用方须保证 ≤ 订单金额）
     * @return 售后单号 after_no（全局唯一，业务层用它关联后续退款处理）
     * @throws com.retrade.common.core.exception.BizException 参数非法 → A4001
     */
    String createAfterSale(Long orderId, Long buyerId, int type, String reason, BigDecimal amount);

    /**
     * 执行退款（卖家同意 / 平台仲裁判买家胜）。
     *
     * <p>资金动作：落 {@code payment_refund} 退款单（status=成功）+ 标记 {@code payment.status=4(已退款)}
     * + 写 {@code wallet_transactions} 账本（direction=支出, refType=REFUND, 退款给买家）留痕；
     * 并把 {@code after_sale} 推进到 已完成(3)、订单经 {@code OrderApi.refundDone}
     * 由 {@code REFUNDING(5) --REFUND_DONE--> CLOSED(6)} 关闭。若为 退货退款(type=2)，
     * 同步把商品库存归还（{@code ProductApi.restoreStock}）。</p>
     *
     * <p>幂等（BR7）：{@code after_sale} 已是 已完成(3) 或 {@code payment} 已是 已退款(4) 时直接返回，不重复退款。</p>
     *
     * @param afterNo      售后单号
     * @param operatorId   操作者 member.id（operatorType=1 时必须为订单卖家；operatorType=2 为平台管理员）
     * @param operatorType 1 卖家同意 / 2 平台仲裁判买家胜
     * @param remark       操作备注（留痕进账本 remark）
     * @throws com.retrade.common.core.exception.BizException 参数非法 → A0001；售后/支付单不存在 → A4001；
     *      非卖家操作 → A0003；售后已驳回/状态非法 → A0006/A3003；退款超实付 → A0006；退款失败 → A4002
     */
    void refund(String afterNo, Long operatorId, int operatorType, String remark);

    /**
     * 仲裁驳回（平台判卖家胜，关闭纠纷，不做资金动作）。
     *
     * <p>把 {@code after_sale} 推进到 已驳回(4)，订单经 {@code OrderApi.refundDone}
     * 由 {@code REFUNDING(5) --REFUND_DONE--> CLOSED(6)}（纠纷关闭，映射已关闭）。</p>
     *
     * @param afterNo  售后单号
     * @param adminId  平台管理员 member.id
     * @param remark   驳回原因
     * @throws com.retrade.common.core.exception.BizException 售后单不存在 → A4001；已完成不可驳回 → A0006；状态非法 → A3003
     */
    void rejectAfterSale(String afterNo, Long adminId, String remark);

    /**
     * 取订单当前在途售后单号（用于后台纠纷仲裁）。
     *
     * <p>返回该订单状态为「待处理/卖家同意/仲裁中」(0/1/2) 的最新一条 {@code after_sale} 的
     * {@code after_no}；无在途售后单（已全部完成或驳回、或从未发起）时返回 {@code null}。</p>
     *
     * @param orderId 订单主键
     * @return 在途售后单号；无则 {@code null}
     */
    String getActiveAfterNo(Long orderId);
}
