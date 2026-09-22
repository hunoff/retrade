package com.retrade.trade.mapper;

import com.retrade.trade.domain.Order;
import com.retrade.trade.dto.OrderListVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 订单主表数据层（MyBatis 注解方式）。
 *
 * <p>注意：{@code status} 不直接通过 {@link #updateById(Order)} 修改，统一走
 * {@link #updateStatus(Long, Integer)}，由 {@code OrderStateMachine} 校验后调用。</p>
 */
@Mapper
public interface OrderMapper {

    @Insert("INSERT INTO orders (order_no, buyer_id, seller_id, product_id, quantity, amount, status, address_snapshot, paid_at, expire_at, finished_at, deleted, created_at, updated_at) "
            + "VALUES (#{orderNo}, #{buyerId}, #{sellerId}, #{productId}, COALESCE(#{quantity}, 1), #{amount}, COALESCE(#{status}, 0), #{addressSnapshot}, #{paidAt}, #{expireAt}, #{finishedAt}, COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Order order);

    @Select("SELECT * FROM orders WHERE id = #{id} AND deleted = 0")
    Order selectById(@Param("id") Long id);

    @Select("SELECT * FROM orders WHERE order_no = #{orderNo} AND deleted = 0")
    Order selectByOrderNo(@Param("orderNo") String orderNo);

    /** 状态变更（调用方须先用 OrderStateMachine 校验合法性） */
    @Update("UPDATE orders SET status = #{status}, updated_at = NOW(3) WHERE id = #{id} AND deleted = 0")
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    @Update("UPDATE orders SET paid_at = #{paidAt}, updated_at = NOW(3) WHERE id = #{id} AND deleted = 0")
    int updatePaidAt(@Param("id") Long id, @Param("paidAt") java.time.LocalDateTime paidAt);

    @Update("UPDATE orders SET expire_at = #{expireAt}, updated_at = NOW(3) WHERE id = #{id} AND deleted = 0")
    int updateExpireAt(@Param("id") Long id, @Param("expireAt") java.time.LocalDateTime expireAt);

    @Update("UPDATE orders SET finished_at = #{finishedAt}, updated_at = NOW(3) WHERE id = #{id} AND deleted = 0")
    int updateFinishedAt(@Param("id") Long id, @Param("finishedAt") java.time.LocalDateTime finishedAt);

    /** BR3：扫出已过期的待付款订单（status=0 且 expire_at < now） */
    @Select("SELECT * FROM orders WHERE status = 0 AND expire_at IS NOT NULL AND expire_at < NOW(3) AND deleted = 0")
    List<Order> selectExpiredPending();

    /**
     * 我的订单列表（买家或卖家）。聚合 order_item 快照，按下单时间倒序。
     *
     * <p>role 可选：buyer=仅买家 / seller=仅卖家 / 其余=全部（buyer_id 或 seller_id = memberId）。
     * status 可选：非空时按状态筛选。依赖全局 mapUnderscoreToCamelCase，列别名直接映射 OrderListVO 驼峰属性。</p>
     */
    @Select("<script>SELECT o.id, o.order_no, o.buyer_id, o.seller_id, o.product_id, o.amount, o.status, o.created_at, "
            + "(SELECT p.payment_no FROM payment p WHERE p.order_id = o.id AND p.deleted = 0 LIMIT 1) AS payment_no, "
            + "oi.title AS item_title, oi.cover_image AS item_cover, oi.price AS item_price, oi.quantity AS item_quantity "
            + "FROM orders o LEFT JOIN order_item oi ON oi.order_id = o.id AND oi.deleted = 0 "
            + "WHERE o.deleted = 0 "
            + "<choose>"
            + "  <when test='role != null and role == \"buyer\"'>AND o.buyer_id = #{memberId} </when>"
            + "  <when test='role != null and role == \"seller\"'>AND o.seller_id = #{memberId} </when>"
            + "  <otherwise>AND (o.buyer_id = #{memberId} OR o.seller_id = #{memberId}) </otherwise>"
            + "</choose>"
            + "<if test='status != null'>AND o.status = #{status} </if>"
            + "ORDER BY o.created_at DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<OrderListVO> selectMyOrders(@Param("memberId") Long memberId,
                                     @Param("status") Integer status,
                                     @Param("role") String role,
                                     @Param("limit") int limit,
                                     @Param("offset") int offset);

    /** 我的订单总数（与 {@link #selectMyOrders} 同筛选条件，用于分页）。 */
    @Select("<script>SELECT COUNT(*) FROM orders o WHERE o.deleted = 0 "
            + "<choose>"
            + "  <when test='role != null and role == \"buyer\"'>AND o.buyer_id = #{memberId} </when>"
            + "  <when test='role != null and role == \"seller\"'>AND o.seller_id = #{memberId} </when>"
            + "  <otherwise>AND (o.buyer_id = #{memberId} OR o.seller_id = #{memberId}) </otherwise>"
            + "</choose>"
            + "<if test='status != null'>AND o.status = #{status} </if></script>")
    long countMyOrders(@Param("memberId") Long memberId,
                       @Param("status") Integer status,
                       @Param("role") String role);
}
