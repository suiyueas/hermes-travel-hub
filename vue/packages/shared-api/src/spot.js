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

// 景点坐标缓存：地图视图按关联景点定位美食/文化时复用，避免重复请求
const locationCache = new Map()

function toLocation(spot) {
  if (!spot || spot.longitude == null || spot.latitude == null) return null
  const lng = Number(spot.longitude)
  const lat = Number(spot.latitude)
  if (!Number.isFinite(lng) || !Number.isFinite(lat)) return null
  return { lat, lng }
}

/**
 * 批量读取景点坐标（逐个走已有详情接口，结果按 id 缓存）。
 * @param {Array<number|string>} ids 景点 ID 列表
 * @returns {Promise<Object>} { [spotId]: { lat, lng } | null }
 */
export async function getSpotLocations(ids = []) {
  const uniqueIds = [...new Set(ids.filter(id => id !== null && id !== undefined && id !== ''))]
  const missing = uniqueIds.filter(id => !locationCache.has(id))
  await Promise.all(missing.map(async (id) => {
    try {
      const res = await getSpotDetail(id)
      locationCache.set(id, toLocation(res.data))
    } catch {
      // 单个景点定位失败不应阻断整张地图
      locationCache.set(id, null)
    }
  }))
  return Object.fromEntries(uniqueIds.map(id => [id, locationCache.get(id) || null]))
}
