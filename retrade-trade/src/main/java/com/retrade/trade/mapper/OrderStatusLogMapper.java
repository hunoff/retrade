package com.retrade.trade.mapper;

import com.retrade.trade.domain.OrderStatusLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;

/**
 * 订单状态变更日志数据层（MyBatis 注解方式）。
 */
@Mapper
public interface OrderStatusLogMapper {

    @Insert("INSERT INTO order_status_log (order_id, from_status, to_status, operator, remark, deleted, created_at, updated_at) "
            + "VALUES (#{orderId}, #{fromStatus}, #{toStatus}, #{operator}, #{remark}, COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(OrderStatusLog log);
}
