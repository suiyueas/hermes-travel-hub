import request from './request'

// 记录 AI 回答中的来源引用命中（写入 rag_query_logs）
export function logCitations(data) {
  return request.post('/rag/citations/log', data)
}
