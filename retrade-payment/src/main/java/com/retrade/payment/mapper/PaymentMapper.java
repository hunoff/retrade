package com.retrade.payment.mapper;

import com.retrade.payment.domain.Payment;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 支付单数据层（MyBatis 注解方式）。
 *
 * <p>幂等：{@code paymentNo} 唯一键，渠道回调以 {@link #selectByPaymentNo(String)} 查重（BR7）。</p>
 */
@Mapper
public interface PaymentMapper {

    @Insert("INSERT INTO payment (payment_no, order_id, order_no, user_id, channel, amount, status, paid_at, callback_body, deleted, created_at, updated_at) "
            + "VALUES (#{paymentNo}, #{orderId}, #{orderNo}, #{userId}, #{channel}, #{amount}, COALESCE(#{status}, 0), #{paidAt}, #{callbackBody}, COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Payment payment);

    @Select("SELECT * FROM payment WHERE id = #{id} AND deleted = 0")
    Payment selectById(@Param("id") Long id);

    @Select("SELECT * FROM payment WHERE payment_no = #{paymentNo} AND deleted = 0")
    Payment selectByPaymentNo(@Param("paymentNo") String paymentNo);

    @Select("SELECT payment_no FROM payment WHERE order_id = #{orderId} AND deleted = 0 LIMIT 1")
    String selectPaymentNoByOrderId(@Param("orderId") Long orderId);

    @Select("SELECT * FROM payment WHERE order_id = #{orderId} AND deleted = 0")
    Payment selectByOrderId(@Param("orderId") Long orderId);

    @Update("UPDATE payment SET status = #{status}, updated_at = NOW(3) WHERE id = #{id} AND deleted = 0")
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    @Update("UPDATE payment SET status = #{status}, paid_at = #{paidAt}, updated_at = NOW(3) "
            + "WHERE id = #{id} AND deleted = 0")
    int updatePaid(@Param("id") Long id, @Param("status") Integer status, @Param("paidAt") java.time.LocalDateTime paidAt);

    @Update("UPDATE payment SET callback_body = #{callbackBody}, updated_at = NOW(3) "
            + "WHERE id = #{id} AND deleted = 0")
    int updateCallbackBody(@Param("id") Long id, @Param("callbackBody") String callbackBody);
}
