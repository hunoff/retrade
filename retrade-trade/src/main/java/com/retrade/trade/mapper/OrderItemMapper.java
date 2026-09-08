package com.retrade.trade.mapper;

import com.retrade.trade.domain.OrderItem;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 订单明细数据层（MyBatis 注解方式）。
 */
@Mapper
public interface OrderItemMapper {

    @Insert("INSERT INTO order_item (order_id, product_id, title, price, quantity, cover_image, deleted, created_at, updated_at) "
            + "VALUES (#{orderId}, #{productId}, #{title}, #{price}, COALESCE(#{quantity}, 1), #{coverImage}, COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(OrderItem item);

    @Select("SELECT * FROM order_item WHERE order_id = #{orderId} AND deleted = 0")
    List<OrderItem> selectByOrderId(@Param("orderId") Long orderId);
}
