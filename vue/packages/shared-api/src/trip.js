import request from './request'

// AI 生成行程（复杂 JSON 输出，需要更长超时）
export function generateTrip(data) {
  return request.post('/trips/generate', data, { timeout: 180000 }) // 3分钟超时
}

// 获取行程列表
export function getTrips() {
  return request.get('/trips')
}

// 获取行程详情
export function getTripDetail(id) {
  return request.get(`/trips/${id}`)
}

// 分享广场：公开行程列表 / 详情（匿名可读）
export function getPublishedTrips(params) {
  return request.get('/trips/published', { params })
}

export function getPublishedTrip(id) {
  return request.get(`/trips/published/${id}`)
}

// 发布行程 / 复制行程
export function publishTrip(id) {
  return request.post(`/trips/${id}/publish`)
}

export function copyTrip(id) {
  return request.post(`/trips/${id}/copy`)
}

// PDF 导出权益校验（免费用户无此权益）
export function checkPdfExport(id) {
  return request.post(`/trips/${id}/export/pdf`)
}

// 更新行程
export function updateTrip(id, data) {
  return request.put(`/trips/${id}`, data)
}

// 删除行程
export function deleteTrip(id) {
  return request.delete(`/trips/${id}`)
}
