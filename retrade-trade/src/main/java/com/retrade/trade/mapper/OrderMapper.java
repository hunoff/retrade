package com.retrade.trade.mapper;

import com.retrade.trade.domain.Order;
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
}
