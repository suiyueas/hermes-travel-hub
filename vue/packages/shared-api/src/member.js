import request from './request'

// ============ 用户端API ============

// 获取用户会员信息
export function getMemberInfo() {
  return request.get('/member/info')
}

// 获取所有等级列表
export function getMemberLevels() {
  return request.get('/member/levels')
}

// 获取用户可用权益
export function getUserBenefits() {
  return request.get('/member/benefits')
}

// 获取用户积分日志
export function getPointsLog(params) {
  return request.get('/member/points-log', { params })
}

// ============ 管理端API ============

// 获取等级配置列表
export function getAdminLevels() {
  return request.get('/admin/member/levels')
}

// 获取单个等级配置
export function getAdminLevel(id) {
  return request.get(`/admin/member/levels/${id}`)
}

// 更新等级配置
export function updateAdminLevel(id, data) {
  return request.put(`/admin/member/levels/${id}`, data)
}

// 获取权益配置列表
export function getAdminBenefits() {
  return request.get('/admin/member/benefits')
}

// 获取单个权益配置
export function getAdminBenefit(id) {
  return request.get(`/admin/member/benefits/${id}`)
}

// 更新权益配置
export function updateAdminBenefit(id, data) {
  return request.put(`/admin/member/benefits/${id}`, data)
}

// 获取等级权益配置
export function getLevelBenefits(levelId) {
  return request.get(`/admin/member/levels/${levelId}/benefits`)
}

// 更新等级权益配置
export function updateLevelBenefits(levelId, data) {
  return request.put(`/admin/member/levels/${levelId}/benefits`, data)
}

// 获取会员数据看板
export function getMemberDashboard() {
  return request.get('/admin/member/dashboard')
}

// 查询积分日志
export function getAdminPointsLog(params) {
  return request.get('/admin/member/points-log', { params })
}

// 手动调整用户积分
export function adjustPoints(params) {
  return request.post('/admin/member/points/adjust', null, { params })
}
