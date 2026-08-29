package com.retrade.product.mapper;

import com.retrade.product.domain.Product;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 商品主表数据层（MyBatis 注解方式）。
 *
 * <p>注意：{@code status} 不通过 {@link #updateById(Product)} 修改，统一走
 * {@link #updateStatus(Long, Integer)}，由 {@code ProductStateMachine} 校验后调用。</p>
 */
@Mapper
public interface ProductMapper {

    @Select("SELECT * FROM product WHERE id = #{id} AND deleted = 0")
    Product selectById(@Param("id") Long id);

    @Select("SELECT * FROM product WHERE seller_id = #{sellerId} AND deleted = 0 ORDER BY id DESC")
    List<Product> selectBySellerId(@Param("sellerId") Long sellerId);

    @Select("SELECT COUNT(1) FROM product WHERE seller_id = #{sellerId} AND deleted = 0")
    int countBySellerId(@Param("sellerId") Long sellerId);

    @Insert("INSERT INTO product (seller_id, category_id, title, description, condition_level, price, "
            + "original_price, stock, status, view_count, fav_count, cover_image, deleted, created_at, updated_at) "
            + "VALUES (#{sellerId}, #{categoryId}, #{title}, #{description}, #{conditionLevel}, #{price}, "
            + "#{originalPrice}, #{stock}, #{status}, #{viewCount}, #{favCount}, #{coverImage}, "
            + "#{deleted}, #{createdAt}, #{updatedAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Product product);

    /** 更新商品内容字段（不含 status） */
    @Update("UPDATE product SET title = #{title}, description = #{description}, condition_level = #{conditionLevel}, "
            + "price = #{price}, original_price = #{originalPrice}, stock = #{stock}, "
            + "cover_image = #{coverImage}, updated_at = NOW(3) "
            + "WHERE id = #{id} AND deleted = 0")
    int updateById(Product product);

    /** 状态变更（调用方须先用 ProductStateMachine 校验合法性） */
    @Update("UPDATE product SET status = #{status}, updated_at = NOW(3) WHERE id = #{id} AND deleted = 0")
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /** Redis 浏览量计数回写（直接覆盖为给定值） */
    @Update("UPDATE product SET view_count = #{viewCount}, updated_at = NOW(3) WHERE id = #{id} AND deleted = 0")
    int updateViewCount(@Param("id") Long id, @Param("viewCount") Integer viewCount);
}
