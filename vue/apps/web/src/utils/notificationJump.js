/**
 * 通知跳转地址归一化
 *
 * 历史种子数据里使用了一些已经不存在的路径（如 /travel-notes/xxx），
 * 直接 router.push 会被全局兜底路由重定向到首页。这里统一映射成当前项目的真实路由。
 */
const LEGACY_MAPPINGS = [
  { pattern: /^\/travel-notes\/(.+)$/, replace: (m) => `/travelogues/${m[1]}` },
  { pattern: /^\/travel-note\/(.+)$/, replace: (m) => `/travelogues/${m[1]}` }
]

export function isExternalUrl(url) {
  return /^https?:\/\//i.test(url)
}

/**
 * @param {string} rawUrl 通知中的 jumpUrl
 * @returns {string|null} 归一化后的地址，空值返回 null
 */
export function normalizeNotificationJumpUrl(rawUrl) {
  if (!rawUrl || typeof rawUrl !== 'string') return null
  const url = rawUrl.trim()
  if (!url) return null
  if (isExternalUrl(url)) return url

  const path = url.startsWith('/') ? url : `/${url}`
  for (const { pattern, replace } of LEGACY_MAPPINGS) {
    const matched = path.match(pattern)
    if (matched) return replace(matched)
  }
  return path
}
