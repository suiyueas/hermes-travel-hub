import request from './request'

// 创建模拟订单
export function createOrder(data) {
  return request.post('/orders', data)
}

// 我的订单
export function getOrders(params) {
  return request.get('/orders', { params })
}

// 订单详情（按 ID）
export function getOrder(id) {
  return request.get(`/orders/${id}`)
}

// 订单详情（按订单号）
export function getOrderByNo(orderNo) {
  return request.get(`/orders/no/${orderNo}`)
}

// 取消订单
export function cancelOrder(id) {
  return request.post(`/orders/${id}/cancel`)
}

// 模拟支付回调
export function mockPay(orderNo) {
  return request.post(`/orders/${orderNo}/pay`)
}
