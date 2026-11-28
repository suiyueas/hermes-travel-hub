import request from './request'

// 获取当前用户资料
export function getProfile() {
  return request.get('/user/profile')
}

// 更新用户资料
export function updateProfile(data) {
  return request.put('/user/profile', data)
}

// 仅更新旅行偏好（profile 接口为部分字段更新）
export function updatePreferences(preferences) {
  return request.put('/user/profile', { preferences })
}

// 今日签到状态（连签天数）
export function getCheckinStatus() {
  return request.get('/lifecycle/checkin/status')
}

// 每日签到，返回本次积分与升级信息
export function checkin() {
  return request.post('/lifecycle/checkin')
}

// 关注/取消关注用户
export function toggleFollow(userId) {
  return request.post(`/comment/follow/${userId}`)
}

// 获取关注状态
export function getFollowStatus(userId) {
  return request.get(`/comment/follow-status/${userId}`)
}
