import request from './request'

// 管理端评论审核队列
export function getAdminComments(status = 0) {
  return request.get('/admin/comments', { params: { status } })
}

export function auditComment(id, data) {
  return request.put(`/admin/comments/${id}/audit`, data)
}
