package com.retrade.trade.mapper;

import com.retrade.trade.domain.OrderLogistics;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 物流信息数据层（MyBatis 注解方式）。
 */
@Mapper
public interface OrderLogisticsMapper {

    @Insert("INSERT INTO order_logistics (order_id, company, tracking_no, status, deleted, created_at, updated_at) "
            + "VALUES (#{orderId}, #{company}, #{trackingNo}, COALESCE(#{status}, 0), COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(OrderLogistics logistics);

    @Select("SELECT * FROM order_logistics WHERE order_id = #{orderId} AND deleted = 0")
    OrderLogistics selectByOrderId(@Param("orderId") Long orderId);

    @Update("UPDATE order_logistics SET company = #{company}, tracking_no = #{trackingNo}, status = #{status}, "
            + "updated_at = NOW(3) WHERE order_id = #{orderId} AND deleted = 0")
    int updateByOrderId(OrderLogistics logistics);
}
