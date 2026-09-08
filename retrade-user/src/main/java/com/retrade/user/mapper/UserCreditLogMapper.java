package com.retrade.user.mapper;

import com.retrade.user.domain.UserCreditLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 信用分流水数据层（MyBatis 注解方式）。
 *
 * <p>注意 {@code change} 为 MySQL 保留字，列名用反引号包裹。</p>
 */
@Mapper
public interface UserCreditLogMapper {

    @Insert("INSERT INTO user_credit_log (user_id, `change`, balance, reason, ref_type, ref_id, deleted, created_at, updated_at) "
            + "VALUES (#{userId}, #{change}, #{balance}, #{reason}, #{refType}, #{refId}, COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(UserCreditLog log);

    @Select("SELECT * FROM user_credit_log WHERE id = #{id} AND deleted = 0")
    UserCreditLog selectById(@Param("id") Long id);

    /** 某会员的流水（按 id 倒序，分页） */
    @Select("SELECT * FROM user_credit_log WHERE user_id = #{userId} AND deleted = 0 "
            + "ORDER BY id DESC LIMIT #{offset}, #{size}")
    List<UserCreditLog> selectByUserId(@Param("userId") Long userId,
                                       @Param("offset") int offset,
                                       @Param("size") int size);
}
