package com.retrade.admin.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 管理后台数据看板只读查询（M4 步骤7）。
 *
 * <p>后台治理模块对共享库（member / orders / payment）做聚合只读统计，
 * 不持有任何写事务，避免与业务域耦合；数据由 Redis 缓存 5 分钟（见 {@code AdminServiceImpl.getDashboard}）。</p>
 */
@Mapper
public interface DashboardMapper {

    /** 累计注册用户数（未删除） */
    @Select("SELECT COUNT(*) FROM member WHERE deleted = 0")
    long countMembers();

    /** 今日注册用户数 */
    @Select("SELECT COUNT(*) FROM member WHERE deleted = 0 AND DATE(created_at) = CURDATE()")
    long countMembersToday();

    /** 自指定时间起的注册用户数（近 N 日） */
    @Select("SELECT COUNT(*) FROM member WHERE deleted = 0 AND created_at >= #{start}")
    long countMembersSince(@Param("start") LocalDateTime start);

    /** 成交 GMV：已支付且未退款的支付单金额合计（payment.status=2 已支付） */
    @Select("SELECT COALESCE(SUM(amount), 0) FROM payment WHERE status = 2")
    BigDecimal sumGmvPaid();

    /** 今日成交 GMV：已支付且今日付款 */
    @Select("SELECT COALESCE(SUM(amount), 0) FROM payment WHERE status = 2 AND DATE(paid_at) = CURDATE()")
    BigDecimal sumGmvPaidToday();

    /** 累计订单数（未删除） */
    @Select("SELECT COUNT(*) FROM orders WHERE deleted = 0")
    long countOrders();

    /** 今日订单数 */
    @Select("SELECT COUNT(*) FROM orders WHERE deleted = 0 AND DATE(created_at) = CURDATE()")
    long countOrdersToday();

    /** 指定状态订单数（status：1 待发货 / 2 待收货 / 5 退款中） */
    @Select("SELECT COUNT(*) FROM orders WHERE deleted = 0 AND status = #{status}")
    long countOrdersByStatus(@Param("status") int status);

    /** 涉及纠纷的订单数（退款中 5 或 退款完成 6） */
    @Select("SELECT COUNT(*) FROM orders WHERE deleted = 0 AND status IN (5, 6)")
    long countRefundOrders();
}
