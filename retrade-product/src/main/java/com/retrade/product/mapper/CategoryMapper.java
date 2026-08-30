package com.retrade.product.mapper;

import com.retrade.product.domain.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 商品类目数据层（MyBatis 注解方式）。
 */
@Mapper
public interface CategoryMapper {

    /** 全量类目（按 level、sort、id 排序；一二级一起取出后在内存组装树） */
    @Select("SELECT * FROM category WHERE deleted = 0 ORDER BY level ASC, sort ASC, id ASC")
    List<Category> selectAll();

    @Select("SELECT * FROM category WHERE parent_id = #{parentId} AND deleted = 0 ORDER BY sort ASC, id ASC")
    List<Category> selectByParentId(@Param("parentId") Long parentId);

    @Select("SELECT * FROM category WHERE level = #{level} AND deleted = 0 ORDER BY sort ASC, id ASC")
    List<Category> selectByLevel(@Param("level") Integer level);

    @Select("SELECT * FROM category WHERE id = #{id} AND deleted = 0")
    Category selectById(@Param("id") Long id);

    /** 批量按 id 取类目（搜索结果补类目名用，空集合返回空列表） */
    @Select("<script>SELECT * FROM category WHERE deleted = 0 "
            + "<if test='ids != null and ids.size() > 0'>"
            + "AND id IN (<foreach collection='ids' item='id' open='' separator=',' close=''>#{id}</foreach>)"
            + "</if>"
            + "<if test='ids == null or ids.size() == 0'>AND 1 = 0</if>"
            + " ORDER BY level ASC, sort ASC, id ASC</script>")
    List<Category> selectByIds(@Param("ids") java.util.Set<Long> ids);
}
