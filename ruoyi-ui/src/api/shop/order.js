import request from '@/utils/request-c2c'

// 闲转 C 端订单接口（/api/v1/orders），均须登录（Bearer 令牌由 request-c2c 自动携带）

// 创建订单（买家下单）POST /api/v1/orders
// body: { productId, quantity, addressId, idempotencyKey }
// 返回 CreateOrderResultVO: { orderId, orderNo, amount, paymentNo, expireAt }
export function createOrder(data) {
  return request({
    url: '/api/v1/orders',
    method: 'post',
    data
  })
}

// 我的订单列表（买家/卖家）GET /api/v1/orders?page&size&status&role → PageVO<OrderListVO>
// params: { page, size, status?, role? }  role: buyer / seller / 不传=全部
export function listMyOrders(params) {
  return request({
    url: '/api/v1/orders',
    method: 'get',
    params
  })
}

// 买家取消订单（仅待付款）POST /api/v1/orders/{orderId}/cancel
export function cancelOrder(orderId) {
  return request({
    url: `/api/v1/orders/${orderId}/cancel`,
    method: 'post'
  })
}

// 买家确认收货（待收货 → 已完成）POST /api/v1/orders/{orderId}/confirm
export function confirmReceive(orderId) {
  return request({
    url: `/api/v1/orders/${orderId}/confirm`,
    method: 'post'
  })
}

// 卖家发货（待发货 → 待收货）POST /api/v1/orders/{orderId}/ship  body: { company, trackingNo }
export function shipOrder(orderId, data) {
  return request({
    url: `/api/v1/orders/${orderId}/ship`,
    method: 'post',
    data
  })
}
