package com.retrade.payment.mapper;

import com.retrade.payment.domain.AfterSale;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 售后/退款申请数据层（MyBatis 注解方式）。
 */
@Mapper
public interface AfterSaleMapper {

    @Insert("INSERT INTO after_sale (after_no, order_id, user_id, type, reason, status, refund_amount, deleted, created_at, updated_at) "
            + "VALUES (#{afterNo}, #{orderId}, #{userId}, #{type}, #{reason}, COALESCE(#{status}, 0), #{refundAmount}, COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AfterSale afterSale);

    @Select("SELECT * FROM after_sale WHERE id = #{id} AND deleted = 0")
    AfterSale selectById(@Param("id") Long id);

    @Select("SELECT * FROM after_sale WHERE order_id = #{orderId} AND deleted = 0 ORDER BY id DESC")
    List<AfterSale> selectByOrderId(@Param("orderId") Long orderId);

    @Select("SELECT * FROM after_sale WHERE after_no = #{afterNo} AND deleted = 0")
    AfterSale selectByAfterNo(@Param("afterNo") String afterNo);

    /** 仅改状态（同意/驳回/仲裁/完成），金额与原因在 insert 时已定 */
    @Update("UPDATE after_sale SET status = #{status}, updated_at = NOW(3) WHERE id = #{id} AND deleted = 0")
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);
}
