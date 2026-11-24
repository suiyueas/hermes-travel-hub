import request from './request'

// 搜索美食（分页）
export function searchFoods(params) {
  return request.get('/foods', { params })
}

// 获取美食详情
export function getFoodDetail(id) {
  return request.get(`/foods/${id}`)
}

// 按城市获取美食
export function getFoodsByCity(city, limit = 10) {
  return request.get(`/foods/city/${city}`, { params: { limit } })
}

// 按关联景点获取美食
export function getFoodsBySpotId(spotId) {
  return request.get(`/foods/spot/${spotId}`)
}
