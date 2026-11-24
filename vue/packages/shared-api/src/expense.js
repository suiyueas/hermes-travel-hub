import request from './request'

// 添加消费记录
export function addExpense(tripId, data) {
  return request.post(`/trips/${tripId}/expenses`, data)
}

// 获取行程消费列表
export function getExpenses(tripId) {
  return request.get(`/trips/${tripId}/expenses`)
}

// 获取行程消费汇总
export function getExpenseSummary(tripId) {
  return request.get(`/trips/${tripId}/expenses/summary`)
}

// 删除消费记录
export function deleteExpense(id) {
  return request.delete(`/expenses/${id}`)
}
