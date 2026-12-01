import request from './request'

// 知识库问答演示：返回命中文档（含分数）与摘录式回答
export function askKnowledgeBase(query, limit = 5) {
  return request.post('/rag/ask', { query, limit })
}

// 直接搜索知识库
export function searchKnowledgeBase(query, limit = 5) {
  return request.get('/rag/search', { params: { query, limit } })
}

// 记录 AI 回答中的来源引用命中（写入 rag_query_logs）
export function logCitations(data) {
  return request.post('/rag/citations/log', data)
}

// ============ 管理端：知识库管理 ============

// 分页列出知识文档
export function getRagDocuments(params) {
  return request.get('/admin/rag/documents', { params })
}

// 按类型统计
export function getRagStats() {
  return request.get('/admin/rag/stats')
}

// 全量同步
export function syncAllRag() {
  return request.post('/admin/rag/sync')
}

// 同步单个实体
export function syncRagEntity(docType, entityId) {
  return request.post(`/admin/rag/sync/${docType}/${entityId}`)
}

// 检索测试
export function searchRag(query, limit = 5) {
  return request.post('/admin/rag/search', null, { params: { query, limit } })
}
