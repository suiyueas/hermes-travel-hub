import request from './request'

// 获取评价列表（管理端）
export function getAdminReviews(params) {
  return request.get('/admin/reviews', { params })
}

// 评价统计
export function getReviewStats() {
  return request.get('/admin/reviews/stats')
}

// 审核评价
export function auditReview(id, data) {
  return request.put(`/admin/reviews/${id}/audit`, data)
}

// 管理员回复
export function adminReply(id, data) {
  return request.post(`/admin/reviews/${id}/reply`, data)
}

// 删除评价（软删除）
export function adminDeleteReview(id) {
  return request.delete(`/admin/reviews/${id}`)
}

// 导出评价（CSV）
export function exportReviews(params) {
  return request.get('/admin/reviews/export', { params })
}
