package com.retrade.product.mapper;

import com.retrade.product.domain.ProductFavorite;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 商品收藏数据层。
 *
 * <p>取消收藏走<b>物理删除</b>：唯一键 {@code uk_user_product} 会让软删残留行
 * 阻塞用户再次收藏同一商品。</p>
 *
 * <p>新增收藏用 {@code INSERT IGNORE}，返回影响行数即可区分「新收藏(1)」与
 * 「已收藏(0)」，天然幂等，不必先查再插。</p>
 */
@Mapper
public interface ProductFavoriteMapper {

    @Select("SELECT * FROM product_favorite WHERE user_id = #{userId} AND product_id = #{productId} AND deleted = 0")
    ProductFavorite selectByUserAndProduct(@Param("userId") Long userId, @Param("productId") Long productId);

    /** 新收藏返回 1；已收藏返回 0（幂等，无异常） */
    @Insert("INSERT IGNORE INTO product_favorite (user_id, product_id, deleted, created_at, updated_at) "
            + "VALUES (#{userId}, #{productId}, COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertIgnore(ProductFavorite favorite);

    @Delete("DELETE FROM product_favorite WHERE user_id = #{userId} AND product_id = #{productId}")
    int deleteByUserAndProduct(@Param("userId") Long userId, @Param("productId") Long productId);

    @Select("SELECT COUNT(1) FROM product_favorite WHERE product_id = #{productId} AND deleted = 0")
    int countByProductId(@Param("productId") Long productId);

    @Select("SELECT product_id FROM product_favorite WHERE user_id = #{userId} AND deleted = 0")
    List<Long> selectProductIdsByUser(@Param("userId") Long userId);
}
