import request from '@/utils/request-c2c'

// 闲转 C 端支付接口（/api/v1/payments），均须登录（Bearer 令牌由 request-c2c 自动携带）

// 沙箱「去支付」：触发支付成功并把订单推进到担保托管态（0→1）
// POST /api/v1/payments/{paymentNo}/pay → 成功返回已支付流水号
export function payOrder(paymentNo) {
  return request({
    url: `/api/v1/payments/${paymentNo}/pay`,
    method: 'post'
  })
}
