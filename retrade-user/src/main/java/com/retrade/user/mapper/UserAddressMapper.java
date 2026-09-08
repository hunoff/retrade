package com.retrade.user.mapper;

import com.retrade.user.domain.UserAddress;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 收货地址数据层（MyBatis 注解方式）。
 */
@Mapper
public interface UserAddressMapper {

    @Select("SELECT * FROM user_address WHERE user_id = #{userId} AND deleted = 0 ORDER BY is_default DESC, id ASC")
    List<UserAddress> selectByUserId(@Param("userId") Long userId);

    @Select("SELECT * FROM user_address WHERE id = #{id} AND deleted = 0")
    UserAddress selectById(@Param("id") Long id);

    @Insert("INSERT INTO user_address (user_id, receiver, phone, province, city, district, detail, is_default, deleted, created_at, updated_at) "
            + "VALUES (#{userId}, #{receiver}, #{phone}, #{province}, #{city}, #{district}, #{detail}, COALESCE(#{isDefault}, 0), COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(UserAddress address);

    @Update("UPDATE user_address SET receiver = #{receiver}, phone = #{phone}, province = #{province}, city = #{city}, "
            + "district = #{district}, detail = #{detail}, is_default = #{isDefault}, updated_at = #{updatedAt} "
            + "WHERE id = #{id} AND user_id = #{userId} AND deleted = 0")
    int update(UserAddress address);

    @Update("UPDATE user_address SET deleted = 1, updated_at = NOW(3) WHERE id = #{id} AND user_id = #{userId}")
    int deleteById(@Param("id") Long id, @Param("userId") Long userId);

    @Update("UPDATE user_address SET is_default = 0, updated_at = NOW(3) WHERE user_id = #{userId}")
    int clearDefault(@Param("userId") Long userId);

    @Select("SELECT COUNT(1) FROM user_address WHERE user_id = #{userId} AND is_default = 1 AND deleted = 0")
    int countDefault(@Param("userId") Long userId);

    @Update("UPDATE user_address SET is_default = 1, updated_at = NOW(3) WHERE id = #{id} AND user_id = #{userId} AND deleted = 0")
    int setDefault(@Param("id") Long id, @Param("userId") Long userId);
}
