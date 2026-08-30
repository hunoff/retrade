package com.retrade.message.service;

import com.retrade.common.api.UserApi;
import com.retrade.common.api.dto.SellerBrief;
import com.retrade.common.core.domain.PageVO;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.message.domain.Conversation;
import com.retrade.message.dto.ConversationVO;
import com.retrade.message.mapper.ConversationMapper;
import com.retrade.message.mapper.MessageMapper;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 会话服务（私信 IM 会话路由，P1）。
 *
 * <p>两人之间唯一会话：小 id 存 {@code userA}、大 id 存 {@code userB}，配合唯一键保证幂等。
 * 会话列表补全对方公开信息（UserApi）与每会话未读数。</p>
 */
@Service
public class ConversationService {

    private final ConversationMapper conversationMapper;
    private final MessageMapper messageMapper;
    private final UserApi userApi;

    public ConversationService(ConversationMapper conversationMapper,
                              MessageMapper messageMapper,
                              UserApi userApi) {
        this.conversationMapper = conversationMapper;
        this.messageMapper = messageMapper;
        this.userApi = userApi;
    }

    /** 取或建会话（唯一对）。给自己发 → PARAM_INVALID */
    public Long getOrCreateConversation(Long userA, Long userB) {
        if (userA == null || userB == null || userA.equals(userB)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "不能与自己发起会话");
        }
        long a = Math.min(userA, userB);
        long b = Math.max(userA, userB);
        Conversation exists = conversationMapper.selectByPair(a, b);
        if (exists != null) {
            return exists.getId();
        }
        Conversation c = new Conversation();
        c.setUserA((long) a);
        c.setUserB((long) b);
        conversationMapper.insert(c);
        return c.getId();
    }

    /** 取会话（不存在 → CONVERSATION_NOT_FOUND） */
    public Conversation getConversation(Long conversationId) {
        Conversation c = conversationMapper.selectById(conversationId);
        if (c == null) {
            throw new BizException(ErrorCode.CONVERSATION_NOT_FOUND, "会话不存在");
        }
        return c;
    }

    /** 当前用户是否为会话成员 */
    public boolean isMember(Long conversationId, Long memberId) {
        Conversation c = conversationMapper.selectById(conversationId);
        return c != null && (c.getUserA().equals(memberId) || c.getUserB().equals(memberId));
    }

    /** 取对方 memberId（会话中除自己外的另一方） */
    public Long peerOf(Conversation c, Long memberId) {
        return c.getUserA().equals(memberId) ? c.getUserB() : c.getUserA();
    }

    /** 刷新会话最后一条消息摘要与时间（发送消息后调用） */
    public void updateLast(Long conversationId, String lastMsg, java.time.LocalDateTime lastAt) {
        conversationMapper.updateLast(conversationId, lastMsg, lastAt);
    }

    /** 我的会话列表（分页；补全对方信息与未读数） */
    public PageVO<ConversationVO> myConversations(Long memberId, int page, int size) {
        long total = conversationMapper.countByMember(memberId);
        int offset = (page - 1) * size;
        List<Conversation> list = conversationMapper.selectByMember(memberId, offset, size);
        List<ConversationVO> vos = toVOs(list, memberId);
        return new PageVO<>(vos, total, page, size);
    }

    /** 单个会话视图（发起/取回会话时返回；补全对方信息与未读数） */
    public ConversationVO getConversationVO(Long conversationId, Long memberId) {
        Conversation c = getConversation(conversationId);
        if (!isMember(conversationId, memberId)) {
            throw new BizException(ErrorCode.CONVERSATION_NOT_MEMBER, "非会话成员，无权查看");
        }
        List<ConversationVO> vos = toVOs(Collections.singletonList(c), memberId);
        return vos.get(0);
    }

    private List<ConversationVO> toVOs(List<Conversation> list, Long memberId) {
        if (list.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> peerIds = list.stream()
                .map(c -> peerOf(c, memberId))
                .collect(Collectors.toSet());
        Map<Long, SellerBrief> peerMap = userApi.getSellerBriefs(peerIds);

        Map<Long, Integer> unreadMap = new HashMap<>();
        for (Map<String, Object> row : messageMapper.selectUnreadCountByMember(memberId)) {
            Long cid = ((Number) row.get("conversationId")).longValue();
            Integer cnt = ((Number) row.get("cnt")).intValue();
            unreadMap.put(cid, cnt);
        }

        return list.stream().map(c -> {
            Long peer = peerOf(c, memberId);
            SellerBrief b = peerMap.get(peer);
            return new ConversationVO(
                    c.getId(),
                    peer,
                    b != null ? b.getNickname() : null,
                    b != null ? b.getAvatar() : null,
                    b != null ? b.getCreditScore() : null,
                    c.getLastMsg(),
                    c.getLastAt(),
                    unreadMap.getOrDefault(c.getId(), 0));
        }).collect(Collectors.toList());
    }
}
