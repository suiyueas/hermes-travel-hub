import request from './request'

// ============ 通知API ============

// 获取通知列表
export function getNotifications(params) {
  return request.get('/notifications', { params })
}

// 获取未读通知数量
export function getUnreadCount() {
  return request.get('/notifications/unread-count')
}

// 标记通知为已读
export function markAsRead(id) {
  return request.put(`/notifications/${id}/read`)
}

// 标记所有通知为已读
export function markAllAsRead() {
  return request.put('/notifications/read-all')
}

// 删除通知
export function deleteNotification(id) {
  return request.delete(`/notifications/${id}`)
}

// 获取通知设置
export function getNotificationSettings() {
  return request.get('/notifications/settings')
}

// 更新通知设置
export function updateNotificationSettings(data) {
  return request.put('/notifications/settings', data)
}

// ============ 管理端API ============

// 任务管理
export function getTasks(params) {
  return request.get('/admin/notifications/tasks', { params })
}
export function getTask(id) {
  return request.get(`/admin/notifications/tasks/${id}`)
}
export function createTask(data) {
  return request.post('/admin/notifications/tasks', data)
}
export function updateTask(id, data) {
  return request.put(`/admin/notifications/tasks/${id}`, data)
}
export function executeTask(id) {
  return request.post(`/admin/notifications/tasks/${id}/execute`)
}
export function cancelTask(id) {
  return request.post(`/admin/notifications/tasks/${id}/cancel`)
}
export function getTaskLogs(id, params) {
  return request.get(`/admin/notifications/tasks/${id}/logs`, { params })
}

// 用户组管理
export function getGroups() {
  return request.get('/admin/notifications/groups')
}
export function saveGroup(data) {
  return request.post('/admin/notifications/groups', data)
}
export function updateGroup(id, data) {
  return request.put(`/admin/notifications/groups/${id}`, data)
}
export function deleteGroup(id) {
  return request.delete(`/admin/notifications/groups/${id}`)
}

// 看板
export function getDashboard() {
  return request.get('/admin/notifications/dashboard')
}

// 直接发送通知
export function sendAdminNotification(data) {
  return request.post('/admin/notifications/send', data)
}
export function sendBatchNotification(data) {
  return request.post('/admin/notifications/send-batch', data)
}

// ============ 用户通知查询（管理员视角） ============

/** 获取用户通知列表 */
export function getUserNotifications(params) {
  return request.get('/admin/notifications/users', { params })
}

/** 搜索用户 */
export function searchUsers(keyword) {
  return request.get('/admin/notifications/users/search', { params: { keyword } })
}

/** 获取用户通知统计 */
export function getUserNotificationStats(userId) {
  return request.get(`/admin/notifications/users/${userId}/stats`)
}

/** 管理员标记通知为已读 */
export function adminMarkUserNotificationRead(notificationId) {
  return request.put(`/admin/notifications/users/${notificationId}/mark-read`)
}

/** 管理员恢复已删除通知 */
export function adminRestoreUserNotification(notificationId) {
  return request.put(`/admin/notifications/users/${notificationId}/restore`)
}

/** 管理员删除用户通知 */
export function adminDeleteUserNotification(notificationId) {
  return request.delete(`/admin/notifications/users/${notificationId}`)
}

/** 导出用户通知 */
export function exportUserNotifications(params) {
  return request.get('/admin/notifications/users/export', {
    params,
    responseType: 'blob'
  })
}
