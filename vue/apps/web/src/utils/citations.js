import { logCitations } from '@tourist/api/rag'

/**
 * AI 回答中的来源引用标记：[SPOT:id] / [FOOD:id] / [CULTURE:id]
 * 只在模型真的输出标记时才渲染 chip，绝不凭空补来源。
 */
const CITATION_RE = /\[(SPOT|FOOD|CULTURE|TRAVELOGE):(\d+)\]/gi

const ROUTES = { SPOT: '/spots/', FOOD: '/foods/', CULTURE: '/cultures/', TRAVELOGE: '/travelogues/' }
const ICONS = { SPOT: '🏔️', FOOD: '🍜', CULTURE: '🎭', TRAVELOGE: '📝' }
const LABELS = { SPOT: '景点', FOOD: '美食', CULTURE: '文化', TRAVELOGE: '游记' }

export function extractCitations(text) {
  if (!text) return []
  const result = []
  const seen = new Set()
  for (const match of text.matchAll(CITATION_RE)) {
    const type = match[1].toUpperCase()
    const key = `${type}:${match[2]}`
    if (seen.has(key)) continue
    seen.add(key)
    result.push({ type: type.toLowerCase(), id: Number(match[2]), raw: match[0] })
  }
  return result
}

/** 把标记替换为可点击的来源 chip（用于 v-html 的内容） */
export function renderCitations(text) {
  if (!text) return ''
  return String(text).replace(CITATION_RE, (match, type, id) => {
    const t = type.toUpperCase()
    return `<a class="citation-chip" href="${ROUTES[t]}${id}" target="_blank" rel="noopener" `
      + `title="查看来源详情">${ICONS[t]} ${LABELS[t]} #${id}</a>`
  })
}

/** 回答完成后把引用命中写入 rag_query_logs（失败不影响对话） */
export function logAnswerCitations(queryText, answer) {
  const citations = extractCitations(answer)
  if (!citations.length) return
  logCitations({ queryText: queryText || '', citations })
    .then(() => {})
    .catch(() => {})
}
