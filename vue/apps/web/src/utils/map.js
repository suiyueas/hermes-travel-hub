/**
 * 地图瓦片与坐标工具
 *
 * - 底图使用高德地图瓦片（国内可稳定访问，OSM 官方瓦片在国内常超时）；
 * - 高德底图为 GCJ-02（火星坐标），而库中的景点/美食经纬度为通用 WGS-84，
 *   直接标注会有 300~500m 偏移，因此点位在渲染前统一做 WGS-84 → GCJ-02 转换。
 */

export const MAP_TILE_URL =
  'https://webrd0{s}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}'

export const MAP_TILE_OPTIONS = {
  subdomains: ['1', '2', '3', '4'],
  maxZoom: 19,
  attribution: '&copy; 高德地图'
}

const PI = Math.PI
const A = 6378245.0
const EE = 0.00669342162296594323

function outOfChina(lat, lng) {
  return lng < 73.66 || lng > 135.05 || lat < 3.86 || lat > 53.55
}

function transformLat(x, y) {
  let ret = -100 + 2 * x + 3 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * Math.sqrt(Math.abs(x))
  ret += (20 * Math.sin(6 * x * PI) + 20 * Math.sin(2 * x * PI)) * 2 / 3
  ret += (20 * Math.sin(y * PI) + 40 * Math.sin(y / 3 * PI)) * 2 / 3
  ret += (160 * Math.sin(y / 12 * PI) + 320 * Math.sin(y * PI / 30)) * 2 / 3
  return ret
}

function transformLng(x, y) {
  let ret = 300 + x + 2 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * Math.sqrt(Math.abs(x))
  ret += (20 * Math.sin(6 * x * PI) + 20 * Math.sin(2 * x * PI)) * 2 / 3
  ret += (20 * Math.sin(x * PI) + 40 * Math.sin(x / 3 * PI)) * 2 / 3
  ret += (150 * Math.sin(x / 12 * PI) + 300 * Math.sin(x / 30 * PI)) * 2 / 3
  return ret
}

/** WGS-84 → GCJ-02，返回 [lat, lng]；境外坐标原样返回 */
export function toMapCoord(lat, lng) {
  const la = Number(lat)
  const lo = Number(lng)
  if (!Number.isFinite(la) || !Number.isFinite(lo) || outOfChina(la, lo)) return [la, lo]

  let dLat = transformLat(lo - 105.0, la - 35.0)
  let dLng = transformLng(lo - 105.0, la - 35.0)
  const radLat = la / 180.0 * PI
  let magic = Math.sin(radLat)
  magic = 1 - EE * magic * magic
  const sqrtMagic = Math.sqrt(magic)
  dLat = (dLat * 180.0) / ((A * (1 - EE)) / (magic * sqrtMagic) * PI)
  dLng = (dLng * 180.0) / (A / sqrtMagic * Math.cos(radLat) * PI)
  return [la + dLat, lo + dLng]
}
