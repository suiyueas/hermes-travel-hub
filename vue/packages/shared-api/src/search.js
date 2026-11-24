import request from './request'

/**
 * 全站搜索（支持分页、类型过滤）
 * @param {string} q - 搜索关键词
 * @param {number} page - 页码（从1开始）
 * @param {number} size - 每页大小
 * @param {string} type - 类型过滤（可选：spot/food/culture/travelogue）
 */
export function globalSearch(q, page = 1, size = 10, type = '') {
  return request.get('/search', { params: { q, page, size, type } })
}

/**
 * 搜索联想建议（实时输入提示）
 * @param {string} keyword - 输入关键词
 * @param {number} limit - 建议数量限制
 */
export function getSearchSuggestions(keyword, limit = 8) {
  return request.get('/search/suggestions', { params: { keyword, limit } })
}

/**
 * AI 辅助搜索（无结果时触发，理解用户意图后重新查询）
 * @param {string} q - 用户原始输入
 */
export function aiSearch(q) {
  return request.post('/search/ai', null, { params: { q } })
}
