package com.retrade.user.mapper;

import com.retrade.user.domain.Member;
import org.apache.ibatis.annotations.Insert;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 平台用户主表数据层（MyBatis 注解方式）。
 *
 * <p>依赖 {@code mybatis-config.xml} 的 mapUnderscoreToCamelCase=true，
 * 使用 SELECT * 即可将下划线列自动映射到 Member 的驼峰属性。</p>
 */
@Mapper
public interface MemberMapper {

    @Select("SELECT * FROM member WHERE id = #{id} AND deleted = 0")
    Member selectById(@Param("id") Long id);

    /** 批量按 id 取成员（搜索/订单补全卖家概要用，空集合返回空列表） */
    @Select("<script>SELECT * FROM member WHERE deleted = 0 "
            + "<if test='ids != null and ids.size() > 0'>"
            + "AND id IN (<foreach collection='ids' item='id' open='' separator=',' close=''>#{id}</foreach>)"
            + "</if>"
            + "<if test='ids == null or ids.size() == 0'>AND 1 = 0</if></script>")
    List<Member> selectByIds(@Param("ids") java.util.Set<Long> ids);

    @Select("SELECT * FROM member WHERE username = #{username} AND deleted = 0")
    Member selectByUsername(@Param("username") String username);

    @Select("SELECT * FROM member WHERE phone = #{phone} AND deleted = 0")
    Member selectByPhone(@Param("phone") String phone);

    @Select("SELECT * FROM member WHERE email = #{email} AND deleted = 0")
    Member selectByEmail(@Param("email") String email);

    @Select("SELECT COUNT(1) FROM member WHERE username = #{username} AND deleted = 0")
    int countByUsername(@Param("username") String username);

    @Select("SELECT COUNT(1) FROM member WHERE phone = #{phone} AND deleted = 0")
    int countByPhone(@Param("phone") String phone);

    @Select("SELECT COUNT(1) FROM member WHERE email = #{email} AND deleted = 0")
    int countByEmail(@Param("email") String email);

    @Insert("INSERT INTO member (username, phone, email, password, nickname, avatar, credit_score, role, status, deleted, created_at, updated_at) "
            + "VALUES (#{username}, #{phone}, #{email}, #{password}, #{nickname}, #{avatar}, COALESCE(#{creditScore}, 100), COALESCE(#{role}, 0), COALESCE(#{status}, 1), COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Member member);

    @Update("UPDATE member SET phone = #{phone}, email = #{email}, password = #{password}, nickname = #{nickname}, "
            + "avatar = #{avatar}, credit_score = #{creditScore}, role = #{role}, status = #{status}, "
            + "last_login_at = #{lastLoginAt}, updated_at = #{updatedAt} WHERE id = #{id} AND deleted = 0")
    int updateById(Member member);

    @Update("UPDATE member SET status = #{status}, updated_at = NOW(3) WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /** BR5：调整信用分（余额由调用方计算，下限 0） */
    @Update("UPDATE member SET credit_score = #{balance}, updated_at = NOW(3) WHERE id = #{id} AND deleted = 0")
    int updateCreditScore(@Param("id") Long id, @Param("balance") int balance);

    @Update("UPDATE member SET last_login_at = NOW(3), updated_at = NOW(3) WHERE id = #{id}")
    int touchLastLogin(@Param("id") Long id);

    /**
     * 后台用户分页查询（步骤 7）：按 id 倒序，支持关键字（用户名/昵称/手机号）与状态过滤。
     */
    @Select("<script>SELECT * FROM member WHERE deleted = 0"
            + "<if test='keyword != null and keyword != \"\"'>"
            + " AND (username LIKE CONCAT('%', #{keyword}, '%')"
            + " OR nickname LIKE CONCAT('%', #{keyword}, '%')"
            + " OR phone LIKE CONCAT('%', #{keyword}, '%'))</if>"
            + "<if test='status != null'> AND status = #{status}</if>"
            + " ORDER BY id DESC LIMIT #{offset}, #{size}</script>")
    List<Member> selectPage(@Param("offset") int offset,
                            @Param("size") int size,
                            @Param("keyword") String keyword,
                            @Param("status") Integer status);

    /** 后台用户分页计数（与 {@link #selectPage} 同过滤条件） */
    @Select("<script>SELECT COUNT(1) FROM member WHERE deleted = 0"
            + "<if test='keyword != null and keyword != \"\"'>"
            + " AND (username LIKE CONCAT('%', #{keyword}, '%')"
            + " OR nickname LIKE CONCAT('%', #{keyword}, '%')"
            + " OR phone LIKE CONCAT('%', #{keyword}, '%'))</if>"
            + "<if test='status != null'> AND status = #{status}</if></script>")
    long countByCondition(@Param("keyword") String keyword, @Param("status") Integer status);

    /**
     * 资料更新（PATCH /users/me）：仅更新非空字段，且始终刷新 updated_at。
     */
    @Update("<script>UPDATE member <set>"
            + "<if test='nickname != null'>nickname = #{nickname},</if>"
            + "<if test='intro != null'>intro = #{intro},</if>"
            + "<if test='avatar != null'>avatar = #{avatar},</if>"
            + "updated_at = NOW(3)</set> "
            + "WHERE id = #{id} AND deleted = 0</script>")
    int updateProfile(@Param("id") Long id,
                      @Param("nickname") String nickname,
                      @Param("intro") String intro,
                      @Param("avatar") String avatar);
}
