package com.retrade.trade.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.retrade.common.api.PaymentApi;
import com.retrade.common.api.ProductApi;
import com.retrade.common.api.UserApi;
import com.retrade.common.api.dto.AddressSnapshot;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.common.event.AfterSaleCreatedEvent;
import com.retrade.common.event.OrderCancelledEvent;
import com.retrade.common.event.OrderConfirmedEvent;
import com.retrade.common.event.OrderShippedEvent;
import com.retrade.common.event.RetradeEventPublisher;
import com.retrade.common.core.domain.PageVO;
import com.retrade.common.order.OrderEvent;
import com.retrade.common.order.OrderStateMachine;
import com.retrade.common.order.OrderStatus;
import com.retrade.common.stock.StockLockManager;
import com.retrade.trade.domain.Order;
import com.retrade.trade.domain.OrderItem;
import com.retrade.trade.domain.OrderLogistics;
import com.retrade.trade.domain.OrderStatusLog;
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
import com.retrade.trade.mapper.OrderItemMapper;
import com.retrade.trade.mapper.OrderLogisticsMapper;
import com.retrade.trade.mapper.OrderMapper;
import com.retrade.trade.mapper.OrderStatusLogMapper;
import com.retrade.trade.service.OrderService;
import com.retrade.trade.util.OrderNoGenerator;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 订单业务实现（步骤 3：下单主链路）。
 *
 * <p>主链路：幂等键 → 地址归属校验 → 商品在售快照 → 防自买 → Redis 库存预占 →
 * DB 乐观扣库存 → 写订单+明细+状态日志 → 建支付单 → 释放 Redis 预占。
 * 真实库存以数据库为准，Redis 预占仅作高并发防超卖闸门（见 {@link StockLockManager}）。</p>
 */
@Service
public class OrderServiceImpl implements OrderService {

    /** BR3：待付款窗口默认 30 分钟 */
    private static final int EXPIRE_MINUTES = 30;
    /** 幂等键存活 1 小时（覆盖并发重提 + 完成后重提返回同单） */
    private static final long IDEM_TTL_SECONDS = 3600L;
    private static final String IDEM_KEY_PREFIX = "retrade:order:idem:";

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderStatusLogMapper orderStatusLogMapper;
    private final OrderLogisticsMapper orderLogisticsMapper;
    private final ProductApi productApi;
    private final UserApi userApi;
    private final PaymentApi paymentApi;
    private final StockLockManager stockLockManager;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final RetradeEventPublisher eventPublisher;

    public OrderServiceImpl(OrderMapper orderMapper, OrderItemMapper orderItemMapper,
                            OrderStatusLogMapper orderStatusLogMapper,
                            OrderLogisticsMapper orderLogisticsMapper, ProductApi productApi,
                            UserApi userApi, PaymentApi paymentApi, StockLockManager stockLockManager,
                            StringRedisTemplate redisTemplate, ObjectMapper objectMapper,
                            RetradeEventPublisher eventPublisher) {
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.orderStatusLogMapper = orderStatusLogMapper;
        this.orderLogisticsMapper = orderLogisticsMapper;
        this.productApi = productApi;
        this.userApi = userApi;
        this.paymentApi = paymentApi;
        this.stockLockManager = stockLockManager;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CreateOrderResultVO createOrder(Long memberId, CreateOrderRequest req) {
        if (req == null || req.getProductId() == null
                || req.getQuantity() == null || req.getQuantity() <= 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "商品或数量非法");
        }
        if (req.getAddressId() == null) {
            throw new BizException(ErrorCode.ADDRESS_MISSING);
        }
        if (req.getIdempotencyKey() == null || req.getIdempotencyKey().isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请携带幂等键 idempotencyKey");
        }

        // 幂等：已完成请求直接返回同一单；进行中请求占用锁
        String idemKey = IDEM_KEY_PREFIX + req.getIdempotencyKey();
        String existing = redisTemplate.opsForValue().get(idemKey);
        if (existing != null && !"PENDING".equals(existing)) {
            Order prior = orderMapper.selectByOrderNo(existing);
            if (prior != null) {
                return toResult(prior, paymentApi.getPaymentNo(prior.getId()));
            }
        }
        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(idemKey, "PENDING", IDEM_TTL_SECONDS, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(acquired)) {
            throw new BizException(ErrorCode.ORDER_DUP);
        }
        try {
            return doCreate(memberId, req, idemKey);
        } catch (Exception e) {
            redisTemplate.delete(idemKey);
            throw e;
        }
    }

    private CreateOrderResultVO doCreate(Long memberId, CreateOrderRequest req, String idemKey) {
        // 1. 地址归属校验（失败抛 A3007）
        AddressSnapshot addr = userApi.getAddress(req.getAddressId(), memberId);
        // 2. 商品在售快照（失败抛 A3004）
        ProductApi.ProductOrderSnapshot snap = productApi.getOnSaleSnapshot(req.getProductId());
        // 3. 防自买
        if (Objects.equals(snap.getSellerId(), memberId)) {
            throw new BizException(ErrorCode.BIZ_REJECTED, "不能购买自己发布的商品");
        }
        // 4. 数量不超库存
        if (req.getQuantity() > snap.getStock()) {
            throw new BizException(ErrorCode.STOCK_NOT_ENOUGH_ORDER);
        }

        String orderNo = OrderNoGenerator.next();
        // 5. Redis 库存预占（高并发闸门）
        stockLockManager.ensureStock(req.getProductId(), snap.getStock());
        boolean locked = stockLockManager.lock(req.getProductId(), req.getQuantity(), orderNo, EXPIRE_MINUTES * 60L);
        if (!locked) {
            throw new BizException(ErrorCode.STOCK_NOT_ENOUGH_ORDER);
        }
        // 6. DB 乐观扣库存（真实占用）
        int rows = productApi.decrementStock(req.getProductId(), req.getQuantity());
        if (rows <= 0) {
            stockLockManager.unlock(req.getProductId(), orderNo); // 还原 Redis 镜像
            throw new BizException(ErrorCode.STOCK_NOT_ENOUGH_ORDER);
        }

        // 7. 写订单 + 明细 + 状态日志
        BigDecimal amount = snap.getPrice().multiply(BigDecimal.valueOf(req.getQuantity()))
                .setScale(2, RoundingMode.HALF_UP);
        LocalDateTime now = LocalDateTime.now();
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setBuyerId(memberId);
        order.setSellerId(snap.getSellerId());
        order.setProductId(req.getProductId());
        order.setQuantity(req.getQuantity());
        order.setAmount(amount);
        order.setStatus(0); // 0 待付款
        order.setAddressSnapshot(toJson(addr));
        order.setPaidAt(null);
        order.setExpireAt(now.plusMinutes(EXPIRE_MINUTES));
        order.setFinishedAt(null);
        order.setDeleted(0);
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        orderMapper.insert(order);

        OrderItem item = new OrderItem();
        item.setOrderId(order.getId());
        item.setProductId(req.getProductId());
        item.setTitle(snap.getTitle());
        item.setPrice(snap.getPrice());
        item.setQuantity(req.getQuantity());
        item.setCoverImage(snap.getCoverImage());
        item.setDeleted(0);
        item.setCreatedAt(now);
        item.setUpdatedAt(now);
        orderItemMapper.insert(item);

        OrderStatusLog log = new OrderStatusLog();
        log.setOrderId(order.getId());
        log.setFromStatus(null);
        log.setToStatus(0);
        log.setOperator("buyer");
        log.setRemark("创建订单");
        log.setDeleted(0);
        log.setCreatedAt(now);
        log.setUpdatedAt(now);
        orderStatusLogMapper.insert(log);

        // 8. 建支付单（channel=sandbox）
        String paymentNo = paymentApi.createPayment(order.getId(), orderNo, memberId, amount);

        // 9. 订单成功：仅清理本单的 Redis 占用标记（库存已由 DB 条件扣减真实占用，
        //    闸门 STOCK_KEY 保持扣减后的值以反映真实可用库存；若误用 unlock 会把库存加回导致闸门漂移）
        stockLockManager.releaseLock(req.getProductId(), orderNo);

        // 10. 标记幂等键为已完成
        redisTemplate.opsForValue().set(idemKey, orderNo, IDEM_TTL_SECONDS, TimeUnit.SECONDS);

        return new CreateOrderResultVO(order.getId(), orderNo, amount, paymentNo, order.getExpireAt());
    }

    private String toJson(AddressSnapshot addr) {
        try {
            return objectMapper.writeValueAsString(addr);
        } catch (JsonProcessingException e) {
            throw new BizException(ErrorCode.SERVER_ERROR, "地址快照序列化失败");
        }
    }

    private CreateOrderResultVO toResult(Order order, String paymentNo) {
        return new CreateOrderResultVO(order.getId(), order.getOrderNo(), order.getAmount(),
                paymentNo, order.getExpireAt());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ConfirmReceiveResultVO confirmReceive(Long memberId, Long orderId) {
        if (orderId == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "orderId 必填");
        }
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (!Objects.equals(order.getBuyerId(), memberId)) {
            throw new BizException(ErrorCode.ORDER_NOT_OWNER);
        }
        int current = order.getStatus();
        if (current < 0 || current >= OrderStatus.values().length) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, "未知订单状态: " + current);
        }
        // 状态机校验：仅 SHIPPED(2) 可确认收货 → COMPLETED(3)
        int target;
        try {
            target = OrderStateMachine.transition(
                    OrderStatus.values()[current], OrderEvent.CONFIRM_RECEIVE).ordinal();
        } catch (IllegalStateException e) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, e.getMessage());
        }
        int rows = orderMapper.updateStatus(orderId, target);
        if (rows <= 0) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, "订单状态更新失败");
        }
        LocalDateTime now = LocalDateTime.now();
        orderMapper.updateFinishedAt(orderId, now);
        OrderStatusLog log = new OrderStatusLog();
        log.setOrderId(orderId);
        log.setFromStatus(current);
        log.setToStatus(target);
        log.setOperator("buyer");
        log.setRemark("确认收货");
        log.setDeleted(0);
        log.setCreatedAt(now);
        log.setUpdatedAt(now);
        orderStatusLogMapper.insert(log);
        // BR1 担保打款：把托管资金结算给卖家，并写 wallet_transactions 账本
        paymentApi.settle(orderId, order.getSellerId(), order.getAmount());
        // 发布订单完成事件，驱动通知模块生成「款项已结算」站内信（M5 补完）
        eventPublisher.publish(new OrderConfirmedEvent(this, orderId,
                order.getBuyerId(), order.getSellerId()));
        return new ConfirmReceiveResultVO(orderId, order.getOrderNo(), target, now);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ShipResultVO ship(Long memberId, Long orderId, ShipRequest req) {
        if (orderId == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "orderId 必填");
        }
        if (req == null || isBlank(req.getCompany()) || isBlank(req.getTrackingNo())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "物流公司与运单号必填");
        }
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (!Objects.equals(order.getSellerId(), memberId)) {
            throw new BizException(ErrorCode.ORDER_NOT_OWNER, "仅卖家本人可发货");
        }
        int current = order.getStatus();
        if (current < 0 || current >= OrderStatus.values().length) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, "未知订单状态: " + current);
        }
        // 状态机校验：仅 PAID(1) 可发货 → SHIPPED(2)
        int target;
        try {
            target = OrderStateMachine.transition(
                    OrderStatus.values()[current], OrderEvent.SHIP).ordinal();
        } catch (IllegalStateException e) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, e.getMessage());
        }
        int rows = orderMapper.updateStatus(orderId, target);
        if (rows <= 0) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, "订单状态更新失败");
        }
        LocalDateTime now = LocalDateTime.now();
        // 写物流信息（UPSERT：已存在则更新）
        OrderLogistics existing = orderLogisticsMapper.selectByOrderId(orderId);
        if (existing == null) {
            OrderLogistics logistics = new OrderLogistics();
            logistics.setOrderId(orderId);
            logistics.setCompany(req.getCompany());
            logistics.setTrackingNo(req.getTrackingNo());
            logistics.setStatus(1);
            logistics.setDeleted(0);
            logistics.setCreatedAt(now);
            logistics.setUpdatedAt(now);
            orderLogisticsMapper.insert(logistics);
        } else {
            existing.setCompany(req.getCompany());
            existing.setTrackingNo(req.getTrackingNo());
            existing.setStatus(1);
            existing.setUpdatedAt(now);
            orderLogisticsMapper.updateByOrderId(existing);
        }
        OrderStatusLog log = new OrderStatusLog();
        log.setOrderId(orderId);
        log.setFromStatus(current);
        log.setToStatus(target);
        log.setOperator("seller");
        log.setRemark("卖家发货");
        log.setDeleted(0);
        log.setCreatedAt(now);
        log.setUpdatedAt(now);
        orderStatusLogMapper.insert(log);
        // 发布发货事件，驱动通知模块生成「卖家已发货」站内信
        eventPublisher.publish(new OrderShippedEvent(this, orderId,
                order.getBuyerId(), order.getSellerId()));
        return new ShipResultVO(orderId, order.getOrderNo(), target, now);
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CancelOrderResultVO cancel(Long memberId, Long orderId) {
        if (orderId == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "orderId 必填");
        }
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (!Objects.equals(order.getBuyerId(), memberId)) {
            throw new BizException(ErrorCode.ORDER_NOT_OWNER);
        }
        return doCancel(order, "buyer", "买家取消订单");
    }

    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void cancelExpired(Long orderId) {
        if (orderId == null) {
            return;
        }
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            return;
        }
        doCancel(order, "system", "超时未支付自动取消");
    }

    /**
     * 取消核心逻辑（买家取消 / 系统超时共用）。
     *
     * <p>仅 {@code PENDING_PAYMENT(0)} 态可取消：状态机 {@code PENDING_PAYMENT --CANCEL--> CANCELLED(4)}，
     * 写订单状态日志，并调用 {@code ProductApi.restoreStock} 释放先前扣减的库存（BR3）。
     * 幂等：已取消订单直接跳过；其余非待付款态抛 ORDER_STATE_ILLEGAL。</p>
     */
    private CancelOrderResultVO doCancel(Order order, String operator, String remark) {
        int current = order.getStatus();
        if (current == OrderStatus.CANCELLED.ordinal()) {
            // 已取消：幂等跳过
            return new CancelOrderResultVO(order.getId(), order.getOrderNo(), current);
        }
        if (current != OrderStatus.PENDING_PAYMENT.ordinal()) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, "仅待付款订单可取消");
        }
        int target = OrderStateMachine.transition(OrderStatus.PENDING_PAYMENT, OrderEvent.CANCEL).ordinal();
        int rows = orderMapper.updateStatus(order.getId(), target);
        if (rows <= 0) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, "订单状态更新失败");
        }
        LocalDateTime now = LocalDateTime.now();
        OrderStatusLog log = new OrderStatusLog();
        log.setOrderId(order.getId());
        log.setFromStatus(current);
        log.setToStatus(target);
        log.setOperator(operator);
        log.setRemark(remark);
        log.setDeleted(0);
        log.setCreatedAt(now);
        log.setUpdatedAt(now);
        orderStatusLogMapper.insert(log);
        // BR3 释放库存：把下单时扣减的库存还给商品（DB 增量 + 刷新 Redis 镜像）
        productApi.restoreStock(order.getProductId(), order.getQuantity());
        // 发布订单取消事件，驱动通知模块生成「订单已取消」站内信（M5 补完）
        eventPublisher.publish(new OrderCancelledEvent(this, order.getId(),
                order.getBuyerId(), order.getSellerId()));
        return new CancelOrderResultVO(order.getId(), order.getOrderNo(), target);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ApplyRefundResultVO applyRefund(Long memberId, Long orderId, ApplyRefundRequest req) {
        if (orderId == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "orderId 必填");
        }
        if (req == null || req.getType() == null || (req.getType() != 1 && req.getType() != 2)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "售后类型须为 1 仅退款 / 2 退货退款");
        }
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (!Objects.equals(order.getBuyerId(), memberId)) {
            throw new BizException(ErrorCode.ORDER_NOT_OWNER);
        }
        // 退款金额：未传则取订单全额
        BigDecimal refundAmount = req.getAmount() == null ? order.getAmount() : req.getAmount();
        if (refundAmount.compareTo(BigDecimal.ZERO) <= 0
                || refundAmount.compareTo(order.getAmount()) > 0) {
            throw new BizException(ErrorCode.BIZ_REJECTED, "退款金额须为正数且不超过订单金额");
        }
        int current = order.getStatus();
        // 状态机校验：仅 SHIPPED(2)/COMPLETED(3) 可申请售后 → REFUNDING(5)
        int target;
        try {
            target = OrderStateMachine.transition(
                    OrderStatus.values()[current], OrderEvent.APPLY_REFUND).ordinal();
        } catch (IllegalStateException e) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, e.getMessage());
        }
        int rows = orderMapper.updateStatus(orderId, target);
        if (rows <= 0) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, "订单状态更新失败");
        }
        LocalDateTime now = LocalDateTime.now();
        OrderStatusLog log = new OrderStatusLog();
        log.setOrderId(orderId);
        log.setFromStatus(current);
        log.setToStatus(target);
        log.setOperator("buyer");
        log.setRemark("申请售后");
        log.setDeleted(0);
        log.setCreatedAt(now);
        log.setUpdatedAt(now);
        orderStatusLogMapper.insert(log);
        // 落 after_sale 记录（status=0 待处理）；同事务：订单状态变更与售后单要么都成要么都回滚
        String afterNo = paymentApi.createAfterSale(orderId, memberId, req.getType(),
                req.getReason(), refundAmount);
        // 发布售后创建事件，驱动通知模块生成「买家发起售后」站内信（M5 补完）
        eventPublisher.publish(new AfterSaleCreatedEvent(this, afterNo, orderId,
                order.getBuyerId(), order.getSellerId(), req.getType()));
        return new ApplyRefundResultVO(orderId, order.getOrderNo(), afterNo, target, refundAmount);
    }

    @Override
    public PageVO<OrderListVO> myOrders(Long memberId, OrderQuery query) {
        int page = query.getPage() <= 0 ? 1 : query.getPage();
        int size = query.getSize() <= 0 ? 10 : query.getSize();
        int offset = (page - 1) * size;
        List<OrderListVO> list = orderMapper.selectMyOrders(memberId, query.getStatus(), query.getRole(), size, offset);
        for (OrderListVO vo : list) {
            vo.setRole(Objects.equals(vo.getBuyerId(), memberId) ? "buyer" : "seller");
        }
        long total = orderMapper.countMyOrders(memberId, query.getStatus(), query.getRole());
        return new PageVO<>(list, total, page, size);
    }
}
