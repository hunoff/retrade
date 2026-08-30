package com.retrade.message.mapper;

import com.retrade.message.domain.Conversation;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 会话 Mapper（私信 IM，P1）。
 */
@Mapper
public interface ConversationMapper {

    @Insert("INSERT INTO conversation(user_a, user_b, last_msg, last_at, deleted, created_at, updated_at) "
            + "VALUES(#{userA}, #{userB}, #{lastMsg}, #{lastAt}, 0, NOW(3), NOW(3))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Conversation conversation);

    @Select("SELECT * FROM conversation WHERE deleted = 0 AND id = #{id} LIMIT 1")
    Conversation selectById(@Param("id") Long id);

    @Select("SELECT * FROM conversation WHERE deleted = 0 AND user_a = #{userA} AND user_b = #{userB} LIMIT 1")
    Conversation selectByPair(@Param("userA") Long userA, @Param("userB") Long userB);

    @Select("<script>SELECT * FROM conversation WHERE deleted = 0 "
            + "AND (user_a = #{memberId} OR user_b = #{memberId}) "
            + "ORDER BY COALESCE(last_at, created_at) DESC, id DESC "
            + "LIMIT #{limit} OFFSET #{offset}</script>")
    List<Conversation> selectByMember(@Param("memberId") Long memberId,
                                      @Param("offset") int offset,
                                      @Param("limit") int limit);

    @Select("SELECT COUNT(1) FROM conversation WHERE deleted = 0 "
            + "AND (user_a = #{memberId} OR user_b = #{memberId})")
    long countByMember(@Param("memberId") Long memberId);

    @Update("UPDATE conversation SET last_msg = #{lastMsg}, last_at = #{lastAt}, updated_at = NOW(3) "
            + "WHERE id = #{id}")
    int updateLast(@Param("id") Long id,
                   @Param("lastMsg") String lastMsg,
                   @Param("lastAt") LocalDateTime lastAt);
}
