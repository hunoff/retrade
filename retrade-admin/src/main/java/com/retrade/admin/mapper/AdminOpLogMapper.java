package com.retrade.admin.mapper;

import com.retrade.admin.domain.AdminOpLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;

/**
 * 管理员操作审计数据层（MyBatis 注解方式）。
 */
@Mapper
public interface AdminOpLogMapper {

    @Insert("INSERT INTO admin_operation_log (admin_id, action, target_type, target_id, detail, deleted, created_at, updated_at) "
            + "VALUES (#{adminId}, #{action}, #{targetType}, #{targetId}, #{detail}, COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AdminOpLog log);
}
