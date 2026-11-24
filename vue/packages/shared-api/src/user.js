import request from './request'

// 获取当前用户资料
export function getProfile() {
  return request.get('/user/profile')
}

// 更新用户资料
export function updateProfile(data) {
  return request.put('/user/profile', data)
}

// 关注/取消关注用户
export function toggleFollow(userId) {
  return request.post(`/comment/follow/${userId}`)
}

// 获取关注状态
export function getFollowStatus(userId) {
  return request.get(`/comment/follow-status/${userId}`)
}
