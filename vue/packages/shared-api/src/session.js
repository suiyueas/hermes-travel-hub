import request from './request'

// 获取会话列表（分页）
export function getSessions(params) {
  return request.get('/sessions', { params })
}

// 获取会话详情
export function getSessionDetail(id) {
  return request.get(`/sessions/${id}`)
}

// 创建新会话
export function createSession(data) {
  return request.post('/sessions', data)
}

// 重命名会话
export function renameSession(id, title) {
  return request.put(`/sessions/${id}`, { title })
}

// 删除会话
export function deleteSession(id) {
  return request.delete(`/sessions/${id}`)
}

// 获取会话消息列表
export function getSessionMessages(id) {
  return request.get(`/sessions/${id}/messages`)
}

// 向会话追加消息
export function addSessionMessage(id, data) {
  return request.post(`/sessions/${id}/messages`, data)
}

// 获取行程版本链
export function getTripVersions(tripId) {
  return request.get(`/trips/${tripId}/versions`)
}
