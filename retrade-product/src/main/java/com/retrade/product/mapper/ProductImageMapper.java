package com.retrade.product.mapper;

import com.retrade.product.domain.ProductImage;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 商品图片数据层（MyBatis 注解方式）。
 *
 * <p>BR4：单商品图片 ≤ 9 张，由 service 层用 {@link #countByProductId(Long)} 校验后写入。</p>
 */
@Mapper
public interface ProductImageMapper {

    @Select("SELECT * FROM product_image WHERE product_id = #{productId} AND deleted = 0 ORDER BY sort ASC, id ASC")
    List<ProductImage> selectByProductId(@Param("productId") Long productId);

    @Select("SELECT COUNT(1) FROM product_image WHERE product_id = #{productId} AND deleted = 0")
    int countByProductId(@Param("productId") Long productId);

    /** 当前最大排序号（无图时返回 0） */
    @Select("SELECT IFNULL(MAX(sort), 0) FROM product_image WHERE product_id = #{productId} AND deleted = 0")
    int selectMaxSort(@Param("productId") Long productId);

    @Insert("INSERT INTO product_image (product_id, url, sort, deleted, created_at, updated_at) "
            + "VALUES (#{productId}, #{url}, COALESCE(#{sort}, 0), COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ProductImage image);

    /** 单图软删（替换图片时用） */
    @Update("UPDATE product_image SET deleted = 1, updated_at = NOW(3) WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    /** 整组软删（重新上传图片列表时用） */
    @Update("UPDATE product_image SET deleted = 1, updated_at = NOW(3) WHERE product_id = #{productId}")
    int deleteByProductId(@Param("productId") Long productId);
}
