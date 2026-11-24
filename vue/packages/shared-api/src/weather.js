import request from './request'

// 获取景点天气
export function getWeatherBySpot(spotId) {
  return request.get(`/weather/spot/${spotId}`)
}
