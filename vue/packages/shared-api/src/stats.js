import request from './request'

// 内容互动统计（收藏数 / 想去数 / 点评数）
export function getContentStats(type, id) {
  return request.get('/stats/content', { params: { type, id } })
}

// 平台公开统计（首页展示）
export function getPublicStats() {
  return request.get('/stats/public')
}
