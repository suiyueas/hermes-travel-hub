import request from './request'

// 搜索景点（分页）
export function searchSpots(params) {
  return request.get('/spots', { params })
}

// 获取景点详情
export function getSpotDetail(id) {
  return request.get(`/spots/${id}`)
}

// 获取热门景点
export function getHotSpots(limit = 10) {
  return request.get('/spots/hot', { params: { limit } })
}

// 按标签获取景点
export function getSpotsByTag(tag, limit = 10) {
  return request.get(`/spots/tag/${tag}`, { params: { limit } })
}
