import request from './request'

// 搜索文化内容（分页）
export function searchCultures(params) {
  return request.get('/cultures', { params })
}

// 获取文化内容详情
export function getCultureDetail(id) {
  return request.get(`/cultures/${id}`)
}

// 按分类获取文化内容
export function getCulturesByCategory(category, limit = 10) {
  return request.get(`/cultures/category/${category}`, { params: { limit } })
}

// 按关联景点获取文化内容
export function getCulturesBySpotId(spotId) {
  return request.get(`/cultures/spot/${spotId}`)
}

// 获取文化内容评论
export function getCultureComments(cultureId, params) {
  return request.get(`/comments/culture/${cultureId}`, { params })
}

// 发表文化内容评论
export function createCultureComment(data) {
  return request.post('/comments', { ...data, contentType: 'culture' })
}
