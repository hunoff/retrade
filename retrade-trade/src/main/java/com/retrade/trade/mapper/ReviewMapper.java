package com.retrade.trade.mapper;

import com.retrade.trade.domain.Review;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 评价数据层（MyBatis 注解方式）。
 *
 * <p>{@code uk_order} 保证一订单一评价；写入前由 service 显式判重返回 CONFLICT，避免直接命中唯一约束。</p>
 */
@Mapper
public interface ReviewMapper {

    @Insert("INSERT INTO review (order_id, product_id, reviewer_id, reviewee_id, rating, content, tags, images, deleted, created_at, updated_at) "
            + "VALUES (#{orderId}, #{productId}, #{reviewerId}, #{revieweeId}, #{rating}, #{content}, #{tags}, #{images}, COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Review review);

    @Select("SELECT * FROM review WHERE id = #{id} AND deleted = 0")
    Review selectById(@Param("id") Long id);

    /** 按订单取评价（判重用，uk_order 唯一） */
    @Select("SELECT * FROM review WHERE order_id = #{orderId} AND deleted = 0")
    Review selectByOrderId(@Param("orderId") Long orderId);

    /** 某会员收到的全部评价（被评价人视角，按 id 倒序） */
    @Select("SELECT * FROM review WHERE reviewee_id = #{userId} AND deleted = 0 ORDER BY id DESC")
    List<Review> selectByRevieweeId(@Param("userId") Long userId);

    /** 某商品下的全部评价（按 id 倒序） */
    @Select("SELECT * FROM review WHERE product_id = #{productId} AND deleted = 0 ORDER BY id DESC")
    List<Review> selectByProductId(@Param("productId") Long productId);
}
