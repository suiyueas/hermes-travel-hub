import request from './request'

// 创建游记
export function createTravelogue(data) {
  return request.post('/travelogue', data)
}

// 获取游记列表（已发布）
export function getPublishedTravelogues(params) {
  return request.get('/travelogue/published', { params })
}

// 获取我的游记
export function getMyTravelogues() {
  return request.get('/travelogue/my')
}

// 获取游记详情
export function getTravelogueDetail(id) {
  return request.get(`/travelogue/${id}`)
}

// 更新游记
export function updateTravelogue(id, data) {
  return request.put(`/travelogue/${id}`, data)
}

// 删除游记
export function deleteTravelogue(id) {
  return request.delete(`/travelogue/${id}`)
}

// 提交审核
export function submitForReview(id) {
  return request.post(`/travelogue/${id}/submit`)
}

// 注入记忆点（SSE 流式）
export function injectMemoryUrl(id) {
  return `/api/travelogue/${id}/inject-memory`
}

// AI 改写选中文本（SSE 流式）
export function rewriteTextUrl(id) {
  return `/api/travelogue/${id}/rewrite`
}
