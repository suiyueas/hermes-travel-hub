import request from './request'

// 获取景点评价列表（支持筛选）
export function getReviews(spotId, params) {
  return request.get(`/spots/${spotId}/reviews`, { params })
}

// 发表评价
export function addReview(spotId, data) {
  return request.post(`/spots/${spotId}/reviews`, data)
}

// 点赞/取消点赞
export function toggleLike(spotId, reviewId) {
  return request.post(`/spots/${spotId}/reviews/${reviewId}/like`)
}

// 删除评价
export function deleteReview(spotId, reviewId) {
  return request.delete(`/spots/${spotId}/reviews/${reviewId}`)
}

// 获取精选评价
export function getHighlights(spotId, limit = 3) {
  return request.get(`/spots/${spotId}/reviews/highlights`, { params: { limit } })
}

// 回复评价
export function addReply(spotId, reviewId, data) {
  return request.post(`/spots/${spotId}/reviews/${reviewId}/replies`, data)
}

// 获取评价回复列表
export function getReplies(spotId, reviewId, params) {
  return request.get(`/spots/${spotId}/reviews/${reviewId}/replies`, { params })
}

// 获取景点评价统计
export function getReviewStats(spotId) {
  return request.get(`/spots/${spotId}/reviews/stats`)
}
