import { getSpotLocations } from '@tourist/api/spot'
import { getFoodLocations } from '@tourist/api/food'

/**
 * 地图视图的点位工具：把列表数据统一转换成地图可渲染的坐标点。
 * - 景点直接使用自身经纬度；
 * - 美食按首个关联景点定位（见 food.js 的 getFoodLocations）；
 * - 文化等其它类型同样按关联景点定位。
 */

export function poiKey(type, id) {
  return `${type}_${id}`
}

function hasCoord(value) {
  return value !== null && value !== undefined && value !== '' && Number.isFinite(Number(value))
}

/**
 * @param {Array<Object>} items 当前筛选后的列表数据
 * @param {string} type spot / food / culture
 * @returns {Promise<Array<Object>>} [{ id, rawId, index, name, city, type, lat, lng }]
 */
export async function buildPoiPoints(items = [], type = 'spot') {
  if (!items.length) return []

  let locations = {}
  if (type === 'food') {
    locations = await getFoodLocations(items)
  } else if (type !== 'spot') {
    const spotIds = [...new Set(items.map(item => item?.relatedSpots?.[0]).filter(Boolean))]
    locations = await getSpotLocations(spotIds)
  }

  return items.map((item, index) => {
    const directLat = item.latitude ?? item.lat
    const directLng = item.longitude ?? item.lng
    let lat = hasCoord(directLat) ? Number(directLat) : null
    let lng = hasCoord(directLng) ? Number(directLng) : null

    if ((lat === null || lng === null) && locations[item.id]) {
      lat = locations[item.id].lat
      lng = locations[item.id].lng
    }
    if (lat === null || lng === null) return null

    return {
      id: poiKey(type, item.id),
      rawId: item.id,
      index,
      name: item.name || item.title || '未命名',
      city: item.city || item.region || '',
      type,
      lat,
      lng
    }
  }).filter(Boolean)
}
