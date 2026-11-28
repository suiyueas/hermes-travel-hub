import request from './request'

// 心愿单（收藏夹）
export function getFavoriteFolders() {
  return request.get('/favorite-folders')
}

export function createFavoriteFolder(data) {
  return request.post('/favorite-folders', data)
}

export function updateFavoriteFolder(id, data) {
  return request.put(`/favorite-folders/${id}`, data)
}

export function deleteFavoriteFolder(id) {
  return request.delete(`/favorite-folders/${id}`)
}

export function reorderFavoriteFolders(ids) {
  return request.put('/favorite-folders/reorder', { ids })
}

export function setFolderVisibility(id, visibility) {
  return request.put(`/favorite-folders/${id}/visibility`, { visibility })
}

export function moveFavoriteToFolder(favoriteId, listName) {
  return request.put(`/favorite-folders/items/${favoriteId}/move`, { listName })
}

// 匿名访问分享页
export function getSharedFolder(token) {
  return request.get(`/favorite-folders/share/${token}`)
}
