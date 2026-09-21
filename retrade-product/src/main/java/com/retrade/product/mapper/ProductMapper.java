package com.retrade.product.mapper;

import com.retrade.common.api.dto.SearchParam;
import com.retrade.product.domain.Product;
import com.retrade.product.domain.ProductWithSeller;
import com.retrade.product.dto.ProductQuery;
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
 *
 * <p>列表/详情的排序用 {@code <choose>} 静态分支映射，不会把 {@code sort} 入参拼进 SQL。</p>
 */
@Mapper
public interface ProductMapper {

    @Select("SELECT * FROM product WHERE id = #{id} AND deleted = 0")
    Product selectById(@Param("id") Long id);

    /** 仅当在售（status=2）时返回，供下单校验 */
    @Select("SELECT * FROM product WHERE id = #{id} AND status = 2 AND deleted = 0")
    Product selectOnSaleById(@Param("id") Long id);

    /**
     * 乐观锁扣减库存：仅当 status=2 且库存充足时成功。
     *
     * @return 受影响行数；0 表示库存不足或非在售
     */
    @Update("UPDATE product SET stock = stock - #{quantity}, updated_at = NOW(3) "
            + "WHERE id = #{productId} AND status = 2 AND deleted = 0 AND stock >= #{quantity}")
    int decrementStock(@Param("productId") Long productId, @Param("quantity") int quantity);

    /**
     * 恢复库存：无条件增量回加（{@code stock = stock + quantity}），用于取消 / 超时释放 / 退款。
     * 不限定 status（封禁/下架商品取消其占用也应归还库存），不做乐观锁校验。
     *
     * @return 受影响行数（恒 ≥0）
     */
    @Update("UPDATE product SET stock = stock + #{quantity}, updated_at = NOW(3) "
            + "WHERE id = #{productId} AND deleted = 0")
    int restoreStock(@Param("productId") Long productId, @Param("quantity") int quantity);

    @Select("SELECT * FROM product WHERE seller_id = #{sellerId} AND deleted = 0 ORDER BY id DESC")
    List<Product> selectBySellerId(@Param("sellerId") Long sellerId);

    @Select("SELECT COUNT(1) FROM product WHERE seller_id = #{sellerId} AND deleted = 0")
    int countBySellerId(@Param("sellerId") Long sellerId);

    @Insert("INSERT INTO product (seller_id, category_id, title, description, condition_level, price, original_price, stock, status, view_count, fav_count, cover_image, deleted, created_at, updated_at) "
            + "VALUES (#{sellerId}, #{categoryId}, #{title}, #{description}, #{conditionLevel}, #{price}, #{originalPrice}, COALESCE(#{stock}, 1), COALESCE(#{status}, 0), COALESCE(#{viewCount}, 0), COALESCE(#{favCount}, 0), #{coverImage}, COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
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

    // ===== 读模型：列表 / 详情（JOIN member 取卖家概要）=====

    @Select("SELECT p.*, m.nickname AS seller_nickname, m.avatar AS seller_avatar, "
            + "m.credit_score AS seller_credit_score "
            + "FROM product p LEFT JOIN member m ON m.id = p.seller_id "
            + "WHERE p.id = #{id} AND p.deleted = 0")
    ProductWithSeller selectWithSellerById(@Param("id") Long id);

    @Select("<script>SELECT p.*, m.nickname AS seller_nickname, m.avatar AS seller_avatar, "
            + "m.credit_score AS seller_credit_score "
            + "FROM product p LEFT JOIN member m ON m.id = p.seller_id "
            + "WHERE p.deleted = 0 AND p.status = 2 "
            + "<if test='q.categoryId != null'>AND p.category_id = #{q.categoryId}</if>"
            + "<if test='q.sellerId != null'>AND p.seller_id = #{q.sellerId}</if>"
            + "<if test='q.conditionLevel != null'>AND p.condition_level = #{q.conditionLevel}</if>"
            + "<if test='q.minPrice != null'>AND p.price &gt;= #{q.minPrice}</if>"
            + "<if test='q.maxPrice != null'>AND p.price &lt;= #{q.maxPrice}</if>"
            + "<if test='q.keyword != null and q.keyword.trim() != \"\"'>"
            + "AND (p.title LIKE CONCAT('%', #{q.keyword}, '%') OR p.description LIKE CONCAT('%', #{q.keyword}, '%'))</if>"
            + "<choose>"
            + "<when test='q.sort == \"price_asc\"'>ORDER BY p.price ASC, p.id DESC</when>"
            + "<when test='q.sort == \"price_desc\"'>ORDER BY p.price DESC, p.id DESC</when>"
            + "<when test='q.sort == \"credit\"'>ORDER BY m.credit_score DESC, p.created_at DESC</when>"
            + "<otherwise>ORDER BY p.id DESC</otherwise>"
            + "</choose>"
            + "LIMIT #{size} OFFSET #{offset}</script>")
    List<ProductWithSeller> selectListByCondition(@Param("q") ProductQuery q,
                                                  @Param("offset") long offset,
                                                  @Param("size") int size);

    @Select("<script>SELECT COUNT(1) FROM product p "
            + "LEFT JOIN member m ON m.id = p.seller_id "
            + "WHERE p.deleted = 0 AND p.status = 2 "
            + "<if test='q.categoryId != null'>AND p.category_id = #{q.categoryId}</if>"
            + "<if test='q.sellerId != null'>AND p.seller_id = #{q.sellerId}</if>"
            + "<if test='q.conditionLevel != null'>AND p.condition_level = #{q.conditionLevel}</if>"
            + "<if test='q.minPrice != null'>AND p.price &gt;= #{q.minPrice}</if>"
            + "<if test='q.maxPrice != null'>AND p.price &lt;= #{q.maxPrice}</if>"
            + "<if test='q.keyword != null and q.keyword.trim() != \"\"'>"
            + "AND (p.title LIKE CONCAT('%', #{q.keyword}, '%') OR p.description LIKE CONCAT('%', #{q.keyword}, '%'))</if>"
            + "</script>")
    long countByCondition(@Param("q") ProductQuery q);

    /**
     * 卖家中心：本人全部商品（不限状态），可选 {@code status} 过滤，JOIN 卖家概要。
     * 列表/详情读模型统一用 {@link ProductWithSeller}，便于 {@code toListVO} 复用。
     */
    @Select("<script>SELECT p.*, m.nickname AS seller_nickname, m.avatar AS seller_avatar, "
            + "m.credit_score AS seller_credit_score "
            + "FROM product p LEFT JOIN member m ON m.id = p.seller_id "
            + "WHERE p.deleted = 0 AND p.seller_id = #{memberId} "
            + "<if test='status != null'>AND p.status = #{status}</if>"
            + "ORDER BY p.created_at DESC, p.id DESC "
            + "LIMIT #{size} OFFSET #{offset}</script>")
    List<ProductWithSeller> selectMyProducts(@Param("memberId") Long memberId,
                                             @Param("status") Integer status,
                                             @Param("offset") long offset,
                                             @Param("size") int size);

    /** 卖家中心：本人商品计数（与 {@link #selectMyProducts} 同过滤条件） */
    @Select("<script>SELECT COUNT(1) FROM product p "
            + "WHERE p.deleted = 0 AND p.seller_id = #{memberId} "
            + "<if test='status != null'>AND p.status = #{status}</if>"
            + "</script>")
    long countMyProducts(@Param("memberId") Long memberId, @Param("status") Integer status);

    /**
     * 搜索查询（M3 步骤3）：只查在售（status=2），筛选/排序同列表，信用排序用冗余列
     * {@code seller_credit_snapshot} 避免 JOIN 用户表（设计 §3.3）。
     */
    @Select("<script>SELECT p.* FROM product p "
            + "WHERE p.deleted = 0 AND p.status = 2 "
            + "<if test='param.categoryId != null'>AND p.category_id = #{param.categoryId}</if>"
            + "<if test='param.sellerId != null'>AND p.seller_id = #{param.sellerId}</if>"
            + "<if test='param.conditionLevel != null'>AND p.condition_level = #{param.conditionLevel}</if>"
            + "<if test='param.minPrice != null'>AND p.price &gt;= #{param.minPrice}</if>"
            + "<if test='param.maxPrice != null'>AND p.price &lt;= #{param.maxPrice}</if>"
            + "<if test='param.keyword != null and param.keyword.trim() != \"\"'>"
            + "AND (p.title LIKE CONCAT('%', #{param.keyword}, '%') "
            + "OR p.description LIKE CONCAT('%', #{param.keyword}, '%'))</if>"
            + "<choose>"
            + "<when test='param.sort == \"price_asc\"'>ORDER BY p.price ASC, p.id DESC</when>"
            + "<when test='param.sort == \"price_desc\"'>ORDER BY p.price DESC, p.id DESC</when>"
            + "<when test='param.sort == \"credit\"'>ORDER BY p.seller_credit_snapshot DESC, p.view_count DESC, p.id DESC</when>"
            + "<otherwise>ORDER BY p.created_at DESC, p.id DESC</otherwise>"
            + "</choose>"
            + "LIMIT #{size} OFFSET #{offset}</script>")
    List<Product> selectBySearchParam(@Param("param") SearchParam param,
                                      @Param("offset") long offset,
                                      @Param("size") int size);

    /** 搜索计数（与 {@link #selectBySearchParam} 同过滤条件） */
    @Select("<script>SELECT COUNT(1) FROM product p "
            + "WHERE p.deleted = 0 AND p.status = 2 "
            + "<if test='param.categoryId != null'>AND p.category_id = #{param.categoryId}</if>"
            + "<if test='param.sellerId != null'>AND p.seller_id = #{param.sellerId}</if>"
            + "<if test='param.conditionLevel != null'>AND p.condition_level = #{param.conditionLevel}</if>"
            + "<if test='param.minPrice != null'>AND p.price &gt;= #{param.minPrice}</if>"
            + "<if test='param.maxPrice != null'>AND p.price &lt;= #{param.maxPrice}</if>"
            + "<if test='param.keyword != null and param.keyword.trim() != \"\"'>"
            + "AND (p.title LIKE CONCAT('%', #{param.keyword}, '%') "
            + "OR p.description LIKE CONCAT('%', #{param.keyword}, '%'))</if>"
            + "</script>")
    long countBySearchParam(@Param("param") SearchParam param);

    /**
     * 批量取商品 id → 类目 id（规则版推荐推导偏好类目用，空集合返回空列表）。
     * 只取 id 与 category_id 两列，避免整行映射开销。
     */
    @Select("<script>SELECT id, category_id FROM product WHERE deleted = 0 "
            + "<if test='ids != null and ids.size() > 0'>"
            + "AND id IN (<foreach collection='ids' item='id' open='' separator=',' close=''>#{id}</foreach>)</if>"
            + "<if test='ids == null or ids.size() == 0'>AND 1 = 0</if></script>")
    List<Product> selectCategoryByIds(@Param("ids") java.util.Set<Long> ids);

    /** 同类推荐：同卖家或同类目的在售商品，排除自己 */
    @Select("SELECT p.*, m.nickname AS seller_nickname, m.avatar AS seller_avatar, "
            + "m.credit_score AS seller_credit_score "
            + "FROM product p LEFT JOIN member m ON m.id = p.seller_id "
            + "WHERE p.deleted = 0 AND p.status = 2 AND p.id != #{productId} "
            + "AND (p.seller_id = #{sellerId} OR p.category_id = #{categoryId}) "
            + "ORDER BY p.id DESC LIMIT #{limit}")
    List<ProductWithSeller> selectRelated(@Param("productId") Long productId,
                                          @Param("sellerId") Long sellerId,
                                          @Param("categoryId") Long categoryId,
                                          @Param("limit") int limit);

    // ===== 计数 =====

    @Update("UPDATE product SET view_count = view_count + 1 WHERE id = #{id} AND deleted = 0")
    int incrViewCount(@Param("id") Long id);

    @Update("UPDATE product SET fav_count = fav_count + 1 WHERE id = #{id} AND deleted = 0")
    int incrFavCount(@Param("id") Long id);

    @Update("UPDATE product SET fav_count = GREATEST(fav_count - 1, 0) WHERE id = #{id} AND deleted = 0")
    int decrFavCount(@Param("id") Long id);

    @Update("UPDATE product SET cover_image = #{coverImage}, updated_at = NOW(3) WHERE id = #{id} AND deleted = 0")
    int updateCoverImage(@Param("id") Long id, @Param("coverImage") String coverImage);
}
