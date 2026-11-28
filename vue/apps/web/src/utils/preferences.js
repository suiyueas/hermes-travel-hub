/**
 * 旅行偏好在本地与后端之间的统一表示。
 *
 * 后端 UserServiceImpl.updateProfile 会把非 JSON 字符串转换成 JSON 数组字符串，
 * 因此读取时既要兼容逗号分隔文本，也要兼容 JSON 数组（以及历史 JSON 对象）。
 */

export const PREFERENCE_OPTIONS = [
  '自然风光', '历史人文', '美食探店', '亲子友好',
  '避人潮', '拍照打卡', '轻松慢游', '深度体验'
]

/**
 * 把 user.preferences 解析成 { tags, note }。
 * 只把命中固定标签库的片段当作标签，其余保留为自由文本描述。
 */
export function parsePreferenceString(value) {
  if (!value) return { tags: [], note: '' }
  let raw = String(value).trim()

  if (raw.startsWith('[') || raw.startsWith('{')) {
    try {
      const decoded = JSON.parse(raw)
      if (Array.isArray(decoded)) {
        raw = decoded.filter(item => typeof item === 'string').join('，')
      } else if (decoded && typeof decoded === 'object') {
        const tags = Array.isArray(decoded.tags)
          ? decoded.tags.filter(tag => typeof tag === 'string' && PREFERENCE_OPTIONS.includes(tag))
          : []
        const note = typeof decoded.note === 'string' ? decoded.note : ''
        return { tags: [...new Set(tags)], note }
      }
    } catch {
      // 非法 JSON 按普通文本继续处理
    }
  }

  const tags = []
  const notes = []
  for (const part of raw.split(/[,，、\s]+/).filter(Boolean)) {
    if (PREFERENCE_OPTIONS.includes(part)) {
      if (!tags.includes(part)) tags.push(part)
    } else if (!notes.includes(part)) {
      notes.push(part)
    }
  }
  return { tags, note: notes.join('，') }
}

/** 把标签与补充说明序列化为后端可接受的偏好字符串 */
export function serializePreferences(tags = [], note = '') {
  const trimmedNote = String(note || '').trim()
  return [...(tags || []), ...(trimmedNote ? [trimmedNote] : [])].join('，')
}
