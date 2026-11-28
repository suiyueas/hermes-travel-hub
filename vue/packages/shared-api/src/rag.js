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
