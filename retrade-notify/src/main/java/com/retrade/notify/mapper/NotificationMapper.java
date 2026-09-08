package com.retrade.notify.mapper;

import com.retrade.notify.domain.Notification;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 站内通知数据层（MyBatis 注解方式）。
 *
 * <p>列表按 {@code member_id + deleted=0} 过滤，可选 {@code is_read} 仅未读；归属校验由
 * {@code markRead} 的 WHERE 条件（含 member_id）保证，非本人返回 0 行由 service 转异常。</p>
 */
@Mapper
public interface NotificationMapper {

    @Insert("INSERT INTO notification (member_id, type, title, content, ref_type, ref_id, is_read, deleted, created_at, updated_at) "
            + "VALUES (#{memberId}, COALESCE(#{type}, 1), #{title}, #{content}, #{refType}, #{refId}, COALESCE(#{isRead}, 0), COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Notification notification);

    @Select("<script>"
            + "SELECT * FROM notification WHERE member_id = #{memberId} AND deleted = 0 "
            + "<if test='isRead != null'> AND is_read = #{isRead} </if>"
            + "ORDER BY id DESC LIMIT #{limit} OFFSET #{offset}"
            + "</script>")
    List<Notification> selectByMember(@Param("memberId") Long memberId,
                                      @Param("isRead") Integer isRead,
                                      @Param("offset") int offset,
                                      @Param("limit") int limit);

    @Select("<script>"
            + "SELECT COUNT(*) FROM notification WHERE member_id = #{memberId} AND deleted = 0 "
            + "<if test='isRead != null'> AND is_read = #{isRead} </if>"
            + "</script>")
    long countByMember(@Param("memberId") Long memberId, @Param("isRead") Integer isRead);

    @Select("SELECT * FROM notification WHERE id = #{id} AND deleted = 0")
    Notification selectById(@Param("id") Long id);

    /** 归属校验：仅本人可标记已读，返回受影响行数（0 表示不存在或非本人） */
    @Update("UPDATE notification SET is_read = 1, updated_at = NOW(3) "
            + "WHERE id = #{id} AND member_id = #{memberId} AND deleted = 0")
    int markRead(@Param("memberId") Long memberId, @Param("id") Long id);
}
