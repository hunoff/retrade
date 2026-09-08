package com.retrade.trade.mapper;

import com.retrade.trade.domain.CartItem;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 购物车数据层（MyBatis 注解方式）。
 *
 * <p>唯一键 {@code uk_user_product (user_id, product_id)}：加购时若已存在则累加数量，
 * 不存在才插入（见 {@link #insert} / {@link #updateQuantity} / {@link #selectByUserAndProduct}）。</p>
 */
@Mapper
public interface CartItemMapper {

    @Insert("INSERT INTO cart_item (user_id, product_id, quantity, deleted, created_at, updated_at) "
            + "VALUES (#{userId}, #{productId}, COALESCE(#{quantity}, 1), COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(CartItem item);

    @Select("SELECT * FROM cart_item WHERE user_id = #{userId} AND deleted = 0 ORDER BY id DESC")
    List<CartItem> selectByUser(@Param("userId") Long userId);

    @Select("SELECT * FROM cart_item WHERE user_id = #{userId} AND product_id = #{productId} AND deleted = 0")
    CartItem selectByUserAndProduct(@Param("userId") Long userId, @Param("productId") Long productId);

    @Select("SELECT * FROM cart_item WHERE id = #{id} AND deleted = 0")
    CartItem selectById(@Param("id") Long id);

    @Update("UPDATE cart_item SET quantity = #{quantity}, updated_at = NOW(3) WHERE id = #{id} AND deleted = 0")
    int updateQuantity(@Param("id") Long id, @Param("quantity") Integer quantity);

    @Update("UPDATE cart_item SET deleted = 1, updated_at = NOW(3) WHERE id = #{id} AND user_id = #{userId} AND deleted = 0")
    int deleteById(@Param("id") Long id, @Param("userId") Long userId);
}
