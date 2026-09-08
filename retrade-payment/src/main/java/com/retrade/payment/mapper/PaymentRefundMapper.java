package com.retrade.payment.mapper;

import com.retrade.payment.domain.PaymentRefund;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 退款单数据层（MyBatis 注解方式）。
 */
@Mapper
public interface PaymentRefundMapper {

    @Insert("INSERT INTO payment_refund (refund_no, payment_id, order_id, amount, status, deleted, created_at, updated_at) "
            + "VALUES (#{refundNo}, #{paymentId}, #{orderId}, #{amount}, COALESCE(#{status}, 0), COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(PaymentRefund refund);

    @Select("SELECT * FROM payment_refund WHERE order_id = #{orderId} AND deleted = 0")
    List<PaymentRefund> selectByOrderId(@Param("orderId") Long orderId);

    @Update("UPDATE payment_refund SET status = #{status}, updated_at = NOW(3) WHERE id = #{id} AND deleted = 0")
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);
}
