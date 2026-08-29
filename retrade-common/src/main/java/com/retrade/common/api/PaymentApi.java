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
}
