package com.retrade.message.mapper;

import com.retrade.message.domain.Message;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

/**
 * 私信消息 Mapper（P1）。
 *
 * <p>离线未读：{@code is_read = 0 AND receiver_id = ?}；上线后 {@link #batchMarkRead} 批量置已读。</p>
 */
@Mapper
public interface MessageMapper {

    @Insert("INSERT INTO message(conversation_id, sender_id, receiver_id, content, type, ref_product_id, "
            + "is_read, deleted, created_at, updated_at) "
            + "VALUES(#{conversationId}, #{senderId}, #{receiverId}, #{content}, #{type}, #{refProductId}, "
            + "#{isRead}, 0, NOW(3), NOW(3))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Message message);

    @Select("SELECT * FROM message WHERE deleted = 0 AND conversation_id = #{conversationId} "
            + "ORDER BY created_at ASC, id ASC LIMIT #{limit} OFFSET #{offset}")
    List<Message> selectByConversation(@Param("conversationId") Long conversationId,
                                       @Param("offset") int offset,
                                       @Param("limit") int limit);

    @Select("SELECT * FROM message WHERE deleted = 0 AND id = #{id} LIMIT 1")
    Message selectById(@Param("id") Long id);

    @Select("SELECT COUNT(1) FROM message WHERE deleted = 0 AND conversation_id = #{conversationId}")
    long countByConversation(@Param("conversationId") Long conversationId);

    @Select("<script>SELECT * FROM message WHERE deleted = 0 AND is_read = 0 AND receiver_id = #{receiverId} "
            + "<if test='conversationId != null'>AND conversation_id = #{conversationId}</if> "
            + "ORDER BY created_at ASC, id ASC</script>")
    List<Message> selectUnread(@Param("receiverId") Long receiverId,
                               @Param("conversationId") Long conversationId);

    @Update("<script>UPDATE message SET is_read = 1, updated_at = NOW(3) WHERE id IN "
            + "<foreach item='id' collection='ids' open='(' separator=',' close=')'>#{id}</foreach></script>")
    int batchMarkRead(@Param("ids") List<Long> ids);

    @Select("SELECT conversation_id AS conversationId, COUNT(1) AS cnt FROM message "
            + "WHERE deleted = 0 AND is_read = 0 AND receiver_id = #{memberId} GROUP BY conversation_id")
    List<Map<String, Object>> selectUnreadCountByMember(@Param("memberId") Long memberId);
}
