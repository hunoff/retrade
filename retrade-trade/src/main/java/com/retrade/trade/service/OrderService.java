package com.retrade.trade.service;

import com.retrade.trade.dto.ApplyRefundRequest;
import com.retrade.trade.dto.ApplyRefundResultVO;
import com.retrade.trade.dto.CancelOrderResultVO;
import com.retrade.trade.dto.ConfirmReceiveResultVO;
import com.retrade.trade.dto.CreateOrderRequest;
import com.retrade.trade.dto.CreateOrderResultVO;
import com.retrade.trade.dto.OrderListVO;
import com.retrade.trade.dto.OrderQuery;
import com.retrade.trade.dto.ShipRequest;
import com.retrade.trade.dto.ShipResultVO;

/**
 * 订单业务接口。
 */
public interface OrderService {

    /**
     * 创建订单（下单主链路）。
     *
     * <p>幂等：同一 {@code idempotencyKey} 重复提交返回同一笔订单（BR7）。</p>
     */
    CreateOrderResultVO createOrder(Long memberId, CreateOrderRequest req);

    /**
     * 买家确认收货（步骤 5）。
     *
     * <p>仅 {@code SHIPPED(2)} 态可确认：经状态机校验 {@code SHIPPED --CONFIRM_RECEIVE--> COMPLETED(3)}，
     * 写订单状态日志并置 finished_at，随后触发担保打款（{@code PaymentApi.settle} 把托管资金结算给卖家、
     * 写 wallet_transactions 账本，BR1）。非买家本人 / 状态非法均抛错。</p>
     *
     * @param memberId 当前登录买家 member.id
     * @param orderId  订单主键
     */
    ConfirmReceiveResultVO confirmReceive(Long memberId, Long orderId);

    /**
     * 卖家发货（担保交易：PAID(1) → SHIPPED(2)）。
     *
     * <p>仅 {@code PAID(1)} 态可发货：经状态机校验 {@code PAID --SHIP--> SHIPPED(2)}，
     * 写订单状态日志，并写入 {@code order_logistics}（company / trackingNo）。
     * 非卖家本人 / 状态非法均抛错。发货后发布 {@code OrderShippedEvent} 驱动通知模块生成「卖家已发货」站内信。</p>
     *
     * @param memberId 当前登录卖家 member.id
     * @param orderId  订单主键
     * @param req      物流信息（company / trackingNo）
     */
    ShipResultVO ship(Long memberId, Long orderId, ShipRequest req);

    /**
     * 买家取消本人待付款订单（步骤 6）。
     *
     * <p>仅 {@code PENDING_PAYMENT(0)} 态可取消：经状态机校验 {@code PENDING_PAYMENT --CANCEL--> CANCELLED(4)}，
     * 写订单状态日志，并调用 {@code ProductApi.restoreStock} 释放先前扣减的库存（BR3）。
     * 非买家本人 / 非待付款态均抛错。已取消订单重复取消幂等返回。</p>
     *
     * @param memberId 当前登录买家 member.id
     * @param orderId  订单主键
     */
    CancelOrderResultVO cancel(Long memberId, Long orderId);

    /**
     * 系统超时取消（步骤 6，供 {@code @Scheduled} 调度器调用）。
     *
     * <p>不校验归属：扫描到的待付款且已过期的订单由系统自动取消，逻辑同 {@link #cancel}。
     * 幂等：已取消订单直接跳过。</p>
     *
     * @param orderId 订单主键
     */
    void cancelExpired(Long orderId);

    /**
     * 买家申请售后/退款（步骤 7，BR2）。
     *
     * <p>仅 {@code SHIPPED(2)} 或 {@code COMPLETED(3)} 态可申请：经状态机校验
     * {@code * --APPLY_REFUND--> REFUNDING(5)}，写订单状态日志，并调用
     * {@code PaymentApi.createAfterSale} 落 {@code after_sale} 记录（status=0 待处理）。
     * 退款金额须 ≤ 订单金额。非买家本人 / 状态非法均抛错。</p>
     *
     * @param memberId 当前登录买家 member.id
     * @param orderId  订单主键
     * @param req      售后申请入参（type / reason / amount?）
     * @return 售后单号与申请后订单状态
     */
    ApplyRefundResultVO applyRefund(Long memberId, Long orderId, ApplyRefundRequest req);

    /**
     * 我的订单列表（买家/卖家均可，分页 + 状态/角色筛选）。
     *
     * @param memberId 当前登录用户 member.id
     * @param query    分页/筛选条件
     * @return 分页订单视图（含 order_item 快照与相对角色）
     */
    com.retrade.common.core.domain.PageVO<OrderListVO> myOrders(Long memberId, OrderQuery query);
}
