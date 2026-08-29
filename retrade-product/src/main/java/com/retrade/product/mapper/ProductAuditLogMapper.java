package com.retrade.product.mapper;

import com.retrade.product.domain.ProductAuditLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 商品审核留痕 mapper（对应 {@code product_audit_log}）。
 *
 * <p>纯新增 + 按商品查历史，不做修改/删除（留痕不可篡改）。</p>
 */
@Mapper
public interface ProductAuditLogMapper {

    @Insert("INSERT INTO product_audit_log (product_id, admin_id, action, reason, deleted, created_at, updated_at) "
            + "VALUES (#{productId}, #{adminId}, #{action}, #{reason}, 0, NOW(3), NOW(3))")
    int insert(ProductAuditLog log);

    /** 某商品的审核历史（按时间倒序，用于后台追溯） */
    @Select("SELECT * FROM product_audit_log WHERE product_id = #{productId} AND deleted = 0 "
            + "ORDER BY id DESC")
    List<ProductAuditLog> selectByProductId(@Param("productId") Long productId);
}
