import request from './request'

// 结构化推荐
export function getStructuredRecommendation(data) {
  return request.post('/recommend/structured', data)
}

// 基于用户画像推荐
export function getProfileRecommendation() {
  return request.get('/recommend/profile')
}

// 获取推荐理由
export function getRecommendReasons(spotId) {
  return request.get('/recommend/reasons', { params: { spotId } })
}

// 提交推荐反馈（不感兴趣）
export function submitRecommendFeedback(data) {
  return request.post('/recommend/feedback', data)
}

// 口碑榜单（本地人常去 / 小众宝藏 / 真实点评认证）
export function getLeaderboard(params) {
  return request.get('/recommend/leaderboard', { params })
}

// 获取景点评价高光
export function getReviewHighlights(spotId) {
  return request.get(`/spots/${spotId}/reviews/highlights`)
}
