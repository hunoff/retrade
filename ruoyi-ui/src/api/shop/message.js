import request from '@/utils/request-c2c'

// 闲转 C 端私信（会话）接口（/api/v1/conversations），均须登录（Bearer 令牌由 request-c2c 自动携带）

// 取或建会话（发起聊天）POST /api/v1/conversations  body: { peerId }
export function startConversation(peerId) {
  return request({
    url: '/api/v1/conversations',
    method: 'post',
    data: { peerId }
  })
}

// 我的会话列表（私信）GET /api/v1/conversations?page&size → PageVO<ConversationVO>
export function listConversations(params) {
  return request({
    url: '/api/v1/conversations',
    method: 'get',
    params
  })
}

// 消息历史 GET /api/v1/conversations/{id}/messages?page&size → PageVO<MessageVO>
export function getHistory(conversationId, params) {
  return request({
    url: `/api/v1/conversations/${conversationId}/messages`,
    method: 'get',
    params
  })
}

// 发送私信 POST /api/v1/conversations/{id}/messages  body: { content, type?, refProductId? }
export function sendMessage(conversationId, data) {
  return request({
    url: `/api/v1/conversations/${conversationId}/messages`,
    method: 'post',
    data
  })
}
