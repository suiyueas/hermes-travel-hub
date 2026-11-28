import request from './request'
import { getSpotLocations } from './spot'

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

/**
 * 解析美食地图坐标。美食表本身没有经纬度，按首个关联景点定位，
 * 这样地图点位仍来自真实数据，而不是编造的城市中心点。
 * @param {Array<Object>} foods 美食列表（含 relatedSpots）
 * @returns {Promise<Object>} { [foodId]: { lat, lng } | null }
 */
export async function getFoodLocations(foods = []) {
  const spotIds = [...new Set(foods.map(f => f?.relatedSpots?.[0]).filter(Boolean))]
  const spotLocations = await getSpotLocations(spotIds)
  return Object.fromEntries(foods.map(f => [f.id, spotLocations[f?.relatedSpots?.[0]] || null]))
}
