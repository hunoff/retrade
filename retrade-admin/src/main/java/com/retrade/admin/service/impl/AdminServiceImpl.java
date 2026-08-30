package com.retrade.admin.service.impl;

import com.retrade.admin.domain.AdminOpLog;
import com.retrade.admin.dto.AdminDashboardVO;
import com.retrade.admin.dto.AdminOrderDetailVO;
import com.retrade.admin.dto.ArbitrateResultVO;
import com.retrade.admin.mapper.AdminOpLogMapper;
import com.retrade.admin.mapper.DashboardMapper;
import com.retrade.admin.service.AdminService;
import com.retrade.common.api.CreditApi;
import com.retrade.common.api.NotifyApi;
import com.retrade.common.api.OrderApi;
import com.retrade.common.api.PaymentApi;
import com.retrade.common.api.ProductApi;
import com.retrade.common.api.UserApi;
import com.retrade.common.api.dto.AuditResultVO;
import com.retrade.common.api.dto.OrderSnapshot;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.common.event.ProductAuditEvent;
import com.retrade.common.event.RetradeEventPublisher;
import com.retrade.common.order.OrderStatus;
import com.ruoyi.common.core.redis.RedisCache;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * 平台管理后台业务实现（M4 步骤5/6）。
 *
 * <p>商品审核、用户封禁、纠纷仲裁均委托对应域的跨模块契约执行核心动作（状态变更 / 信用 / 库存 / 退款），
 * 本服务负责「后台专属」职责：写 {@code admin_operation_log} 留痕、发布领域事件或直发通知。
 * 与域服务同 Spring 上下文、同 DataSource，{@code @Transactional} 互相加入同一物理事务，原子一致。</p>
 */
@Service
public class AdminServiceImpl implements AdminService {

    private final ProductApi productApi;
    private final UserApi userApi;
    private final NotifyApi notifyApi;
    private final PaymentApi paymentApi;
    private final OrderApi orderApi;
    private final CreditApi creditApi;
    private final RetradeEventPublisher eventPublisher;
    private final AdminOpLogMapper adminOpLogMapper;
    private final DashboardMapper dashboardMapper;
    private final RedisCache redisCache;

    public AdminServiceImpl(ProductApi productApi,
                            UserApi userApi,
                            NotifyApi notifyApi,
                            PaymentApi paymentApi,
                            OrderApi orderApi,
                            CreditApi creditApi,
                            RetradeEventPublisher eventPublisher,
                            AdminOpLogMapper adminOpLogMapper,
                            DashboardMapper dashboardMapper,
                            RedisCache redisCache) {
        this.productApi = productApi;
        this.userApi = userApi;
        this.notifyApi = notifyApi;
        this.paymentApi = paymentApi;
        this.orderApi = orderApi;
        this.creditApi = creditApi;
        this.eventPublisher = eventPublisher;
        this.adminOpLogMapper = adminOpLogMapper;
        this.dashboardMapper = dashboardMapper;
        this.redisCache = redisCache;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AuditResultVO auditProduct(Long adminId, Long productId, String action, String reason) {
        // 核心动作：状态机校验 + 状态变更 + product_audit_log（在 retrade-product 同事务完成）
        AuditResultVO result = productApi.audit(adminId, productId, action, reason);

        // 后台审计留痕
        String detail = (action == null ? "" : action)
                + (reason != null && !reason.trim().isEmpty() ? ":" + reason.trim() : "");
        insertOpLog(adminId, "audit_product", "product", productId, detail);

        // 触发卖家通知（步骤3 的 EventConsumer 监听 ProductAuditEvent 生成站内信 + WS 推送）
        boolean approved = "approve".equals(action);
        eventPublisher.publish(new ProductAuditEvent(this, productId, result.getSellerId(), action, approved));

        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void banUser(Long adminId, Long userId, int status, String reason) {
        // 委托用户域改 member.status（已含 status∈{0,1} 校验、禁止操作自己、幂等、用户存在校验）
        userApi.updateUserStatus(adminId, userId, status);

        // 后台审计留痕
        String action = status == 0 ? "ban_user" : "unban_user";
        insertOpLog(adminId, action, "user", userId, reason);

        // 向被操作用户发系统通知（步骤3 落库 + WS 实时推送；离线由 GET /notifications?unread=1 补拉）
        String title = status == 0 ? "账号已被封禁" : "账号已解封";
        String content = (reason != null && !reason.trim().isEmpty())
                ? reason.trim()
                : (status == 0 ? "您的账号已被平台封禁" : "您的账号已恢复为正常状态");
        notifyApi.notify(userId, 5, title, content, "user", userId);
    }

    @Override
    public AdminOrderDetailVO getOrderDetail(Long orderId) {
        OrderSnapshot snap = orderApi.getSnapshot(orderId);
        if (snap == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        Integer status = orderApi.getStatus(orderId);
        return new AdminOrderDetailVO(snap.getOrderId(), snap.getOrderNo(), snap.getProductId(),
                snap.getQuantity(), snap.getBuyerId(), snap.getSellerId(), status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ArbitrateResultVO arbitrateOrder(Long adminId, Long orderId, String decision,
                                            String reason, int buyerDelta, int sellerDelta) {
        if (decision == null || (!"buyer_wins".equals(decision) && !"seller_wins".equals(decision))) {
            throw new BizException(ErrorCode.PARAM_INVALID, "decision 仅可为 buyer_wins / seller_wins");
        }
        boolean buyerWins = "buyer_wins".equals(decision);

        // 仅退款中(REFUNDING=5) 订单可仲裁
        Integer status = orderApi.getStatus(orderId);
        if (status == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (status != OrderStatus.REFUNDING.ordinal()) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, "仅退款中订单可仲裁");
        }

        // 解析在途售后单号
        String afterNo = paymentApi.getActiveAfterNo(orderId);
        if (afterNo == null) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, "该订单无在途售后单");
        }

        // 取买卖双方用于信用调整与通知
        OrderSnapshot snap = orderApi.getSnapshot(orderId);
        if (snap == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        String remark = (reason == null || reason.trim().isEmpty()) ? "平台仲裁：" + decision : reason.trim();

        boolean refunded;
        if (buyerWins) {
            // 判买家胜：平台仲裁退款（operatorType=2），内部完成退款+关单+库存归还
            paymentApi.refund(afterNo, adminId, 2, remark);
            refunded = true;
        } else {
            // 判卖家胜：关单（不退款），纠纷关闭
            paymentApi.rejectAfterSale(afterNo, adminId, remark);
            refunded = false;
        }

        // 双方信用分调整（0 表示不调整）
        if (buyerDelta != 0) {
            creditApi.changeCredit(snap.getBuyerId(), buyerDelta,
                    "纠纷仲裁(" + decision + ")：" + trimToNull(reason), "arbitration", orderId);
        }
        if (sellerDelta != 0) {
            creditApi.changeCredit(snap.getSellerId(), sellerDelta,
                    "纠纷仲裁(" + decision + ")：" + trimToNull(reason), "arbitration", orderId);
        }

        // 向买卖双方发仲裁结果通知（type=5 系统）
        String title = buyerWins ? "仲裁结果：支持退款" : "仲裁结果：维持原判（不予退款）";
        String buyerContent = buyerWins
                ? String.format("平台已裁定订单 #%d 支持你的退款申请，款项将原路退回", orderId)
                : String.format("平台已裁定订单 #%d 维持原判，不支持退款", orderId);
        String sellerContent = buyerWins
                ? String.format("平台已裁定订单 #%d 支持买家退款，款项将退回买家", orderId)
                : String.format("平台已裁定订单 #%d 维持原判，纠纷已关闭", orderId);
        notifyApi.notify(snap.getBuyerId(), 5, title, buyerContent, "order", orderId);
        notifyApi.notify(snap.getSellerId(), 5, title, sellerContent, "order", orderId);

        // 后台审计留痕
        String detail = decision + "|refund=" + refunded
                + "|buyerDelta=" + buyerDelta + "|sellerDelta=" + sellerDelta
                + (reason != null && !reason.trim().isEmpty() ? "|" + reason.trim() : "");
        insertOpLog(adminId, "arbitrate_order", "order", orderId, detail);

        return new ArbitrateResultVO(orderId, decision, buyerWins, afterNo, refunded);
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private void insertOpLog(Long adminId, String action, String targetType, Long targetId, String detail) {
        LocalDateTime now = LocalDateTime.now();
        AdminOpLog log = new AdminOpLog();
        log.setAdminId(adminId);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setDetail(detail);
        log.setDeleted(0);
        log.setCreatedAt(now);
        log.setUpdatedAt(now);
        adminOpLogMapper.insert(log);
    }

    private static final String DASHBOARD_CACHE_KEY = "retrade:admin:dashboard";
    private static final long DASHBOARD_CACHE_TTL_MINUTES = 5;

    @Override
    public AdminDashboardVO getDashboard() {
        // 缓存优先：看板为只读聚合，5 分钟内复用，降低对主库的压力
        AdminDashboardVO cached = redisCache.getCacheObject(DASHBOARD_CACHE_KEY);
        if (cached != null) {
            return cached;
        }

        LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);

        long membersTotal = dashboardMapper.countMembers();
        long membersToday = dashboardMapper.countMembersToday();
        long members7d = dashboardMapper.countMembersSince(sevenDaysAgo);

        BigDecimal gmvTotal = dashboardMapper.sumGmvPaid();
        BigDecimal gmvToday = dashboardMapper.sumGmvPaidToday();

        long ordersTotal = dashboardMapper.countOrders();
        long ordersToday = dashboardMapper.countOrdersToday();
        long pendingShipment = dashboardMapper.countOrdersByStatus(OrderStatus.PAID.ordinal());
        long pendingReceipt = dashboardMapper.countOrdersByStatus(OrderStatus.SHIPPED.ordinal());

        long refundOrders = dashboardMapper.countRefundOrders();
        long pendingRefund = dashboardMapper.countOrdersByStatus(OrderStatus.REFUNDING.ordinal());
        double disputeRate = ordersTotal > 0 ? (double) refundOrders / ordersTotal : 0d;

        AdminDashboardVO vo = new AdminDashboardVO();
        vo.setRegistrations(new AdminDashboardVO.RegistrationStat(membersTotal, membersToday, members7d));
        vo.setGmv(new AdminDashboardVO.GmvStat(gmvTotal, gmvToday));
        vo.setOrders(new AdminDashboardVO.OrderStat(ordersTotal, ordersToday, pendingShipment, pendingReceipt));
        vo.setDisputes(new AdminDashboardVO.DisputeStat(refundOrders, pendingRefund, round4(disputeRate)));
        vo.setGeneratedAt(LocalDateTime.now().toString());

        redisCache.setCacheObject(DASHBOARD_CACHE_KEY, vo, (int) DASHBOARD_CACHE_TTL_MINUTES, TimeUnit.MINUTES);
        return vo;
    }

    private static double round4(double v) {
        return Math.round(v * 10000d) / 10000d;
    }

    @Override
    public long createCategory(Long adminId, String name, Long parentId, Integer level, Integer sort) {
        long newId = productApi.createCategory(name, parentId, level, sort);
        String detail = (level != null && level == 1 ? "一级:" : "二级:")
                + (name == null ? "" : name.trim())
                + (parentId != null ? "|parent=" + parentId : "");
        insertOpLog(adminId, "create_category", "category", newId, detail);
        return newId;
    }

    @Override
    public void updateCategory(Long adminId, Long id, String name, Integer sort) {
        productApi.updateCategory(id, name, sort);
        insertOpLog(adminId, "update_category", "category", id,
                (name == null ? "" : name.trim()) + (sort != null ? "|sort=" + sort : ""));
    }

    @Override
    public void deleteCategory(Long adminId, Long id) {
        productApi.deleteCategory(id);
        insertOpLog(adminId, "delete_category", "category", id, null);
    }
}
