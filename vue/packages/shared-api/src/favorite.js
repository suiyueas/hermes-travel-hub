import request from './request'

// 获取收藏列表
export function getFavorites() {
  return request.get('/favorites')
}

// 按收藏夹名称获取
export function getFavoritesByList(listName) {
  return request.get(`/favorites/list/${listName}`)
}

// 添加景点收藏
export function addFavorite(data) {
  return request.post('/favorites', data)
}

// 添加多类型收藏（food/culture）
export function addFavoriteItem(data) {
  return request.post('/favorites/item', data)
}

// 取消景点收藏
export function removeFavorite(spotId) {
  return request.delete(`/favorites/${spotId}`)
}

// 取消多类型收藏
export function removeFavoriteItem(itemType, itemId) {
  return request.delete(`/favorites/item/${itemType}/${itemId}`)
}

// 检查景点是否已收藏
export function checkFavorite(spotId) {
  return request.get(`/favorites/check/${spotId}`)
}

// 检查多类型是否已收藏
export function checkFavoriteItem(itemType, itemId) {
  return request.get(`/favorites/check/${itemType}/${itemId}`)
}
