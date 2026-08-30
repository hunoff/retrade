package com.retrade.message.service;

import com.retrade.common.api.ProductApi;
import com.retrade.common.api.UserApi;
import com.retrade.common.api.ProductApi.ProductSummary;
import com.retrade.common.core.domain.PageVO;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.common.util.SensitiveWordFilter;
import com.retrade.message.domain.Conversation;
import com.retrade.message.domain.Message;
import com.retrade.message.dto.MessageVO;
import com.retrade.message.mapper.MessageMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 私信消息服务（P1）。
 *
 * <p>职责：会话归属校验（A3008）、敏感词过滤（A0008）、引用商品校验（A2001/置灰）、落库持久化、
 * 离线未读标记与上线补拉。在线即时投递由 M3 步骤6 的 WebSocket 层在调用本服务后完成。</p>
 */
@Service
public class MessageService {

    private static final int MAX_CONTENT = 1000;

    private final MessageMapper messageMapper;
    private final ConversationService conversationService;
    private final ProductApi productApi;
    private final UserApi userApi;
    private final SensitiveWordFilter sensitiveWordFilter;

    public MessageService(MessageMapper messageMapper,
                         ConversationService conversationService,
                         ProductApi productApi,
                         UserApi userApi,
                         SensitiveWordFilter sensitiveWordFilter) {
        this.messageMapper = messageMapper;
        this.conversationService = conversationService;
        this.productApi = productApi;
        this.userApi = userApi;
        this.sensitiveWordFilter = sensitiveWordFilter;
    }

    /**
     * 发送私信（REST / WebSocket 共用核心）。
     *
     * @return 落库的消息视图（默认 {@code isRead=0} 未读；步骤6 在线投递后置已读/即时推送）
     */
    public MessageVO send(Long conversationId, Long senderId, String content,
                         Integer type, Long refProductId) {
        if (!conversationService.isMember(conversationId, senderId)) {
            throw new BizException(ErrorCode.CONVERSATION_NOT_MEMBER, "非会话成员，无权发送");
        }
        if (content == null || content.trim().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "消息内容不能为空");
        }
        if (content.length() > MAX_CONTENT) {
            throw new BizException(ErrorCode.PARAM_INVALID, "消息内容不能超过 " + MAX_CONTENT + " 字");
        }
        sensitiveWordFilter.assertClean(content);

        int t = (type == null) ? 0 : type;
        if (t < 0 || t > 3) {
            throw new BizException(ErrorCode.PARAM_INVALID, "消息类型非法");
        }
        if (refProductId != null) {
            if (t != 2) {
                throw new BizException(ErrorCode.PARAM_INVALID, "引用商品仅支持 type=2");
            }
            if (productApi.getSummary(refProductId) == null) {
                throw new BizException(ErrorCode.PRODUCT_NOT_FOUND, "引用商品不存在");
            }
        }

        Conversation conv = conversationService.getConversation(conversationId);
        Long receiverId = conversationService.peerOf(conv, senderId);

        LocalDateTime now = LocalDateTime.now();
        Message m = new Message();
        m.setConversationId(conversationId);
        m.setSenderId(senderId);
        m.setReceiverId(receiverId);
        m.setContent(content.trim());
        m.setType(t);
        m.setRefProductId(refProductId);
        m.setIsRead(0);
        m.setCreatedAt(now);
        messageMapper.insert(m);

        conversationService.updateLast(conversationId, content.trim(), now);

        return toVO(m, false);
    }

    /** 消息历史（分页；归属校验；引用商品下架置灰） */
    public PageVO<MessageVO> history(Long conversationId, Long memberId, int page, int size) {
        if (!conversationService.isMember(conversationId, memberId)) {
            throw new BizException(ErrorCode.CONVERSATION_NOT_MEMBER, "非会话成员，无权查看");
        }
        long total = messageMapper.countByConversation(conversationId);
        int offset = (page - 1) * size;
        List<Message> msgs = messageMapper.selectByConversation(conversationId, offset, size);
        Map<Long, Boolean> refGrayed = enrichRefGrayed(msgs);
        List<MessageVO> vos = msgs.stream()
                .map(m -> toVO(m, refGrayed.getOrDefault(m.getId(), false)))
                .collect(Collectors.toList());
        return new PageVO<>(vos, total, page, size);
    }

    /** 拉取离线未读并批量置已读（上线补拉） */
    public List<MessageVO> pullUnread(Long memberId, Long conversationId) {
        List<Message> unread = messageMapper.selectUnread(memberId, conversationId);
        if (unread.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, Boolean> refGrayed = enrichRefGrayed(unread);
        List<MessageVO> vos = unread.stream()
                .map(m -> toVO(m, refGrayed.getOrDefault(m.getId(), false)))
                .collect(Collectors.toList());
        List<Long> ids = unread.stream().map(Message::getId).collect(Collectors.toList());
        messageMapper.batchMarkRead(ids);
        return vos;
    }

    /** 标记单条消息已读（在线即时投递后由 WebSocket 层调用） */
    public void markRead(Long messageId) {
        messageMapper.batchMarkRead(Collections.singletonList(messageId));
    }

    /** 取单条消息视图（在线投递后刷新已读态用） */
    public MessageVO getById(Long messageId) {
        Message m = messageMapper.selectById(messageId);
        if (m == null) {
            return null;
        }
        boolean grayed = false;
        if (m.getType() != null && m.getType() == 2 && m.getRefProductId() != null) {
            ProductSummary s = productApi.getSummary(m.getRefProductId());
            grayed = (s == null || !s.isOnSale());
        }
        return toVO(m, grayed);
    }

    // ===== 内部辅助 =====

    private MessageVO toVO(Message m, boolean refGrayed) {
        return new MessageVO(m.getId(), m.getConversationId(), m.getSenderId(), m.getReceiverId(),
                m.getContent(), m.getType(), m.getRefProductId(), refGrayed, m.getIsRead(),
                m.getCreatedAt());
    }

    /** 批量判定引用商品是否置灰（不存在/非在售）；无引用则返回空映射 */
    private Map<Long, Boolean> enrichRefGrayed(List<Message> msgs) {
        Set<Long> refIds = msgs.stream()
                .filter(m -> m.getType() != null && m.getType() == 2 && m.getRefProductId() != null)
                .map(Message::getRefProductId)
                .collect(Collectors.toCollection(HashSet::new));
        Map<Long, Boolean> result = new HashMap<>();
        if (refIds.isEmpty()) {
            return result;
        }
        for (Long pid : refIds) {
            ProductSummary s = productApi.getSummary(pid);
            result.put(pid, s == null || !s.isOnSale());
        }
        return result;
    }
}
