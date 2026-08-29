package com.retrade.message.mapper;

import com.retrade.message.domain.ProductInquiry;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 商品异步咨询 Mapper。
 */
public interface ProductInquiryMapper {

    @Insert("INSERT INTO product_inquiry (product_id, user_id, parent_id, content) "
            + "VALUES (#{productId}, #{userId}, #{parentId}, #{content})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ProductInquiry inquiry);

    @Select("SELECT * FROM product_inquiry WHERE product_id = #{productId} AND deleted = 0 ORDER BY id ASC")
    List<ProductInquiry> selectByProductId(@Param("productId") Long productId);
}
