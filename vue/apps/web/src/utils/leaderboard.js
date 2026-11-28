/**
 * 榜单规则的可解释文案。阈值与后端 RecommendController.leaderboard 保持一致，
 * 前端只负责展示说明，不自行编造排名数据。
 */
export const LEADERBOARD_RULES = [
  {
    key: 'local', label: '本地人常去', icon: '🏡', color: '#C8553D',
    desc: '收藏数 ≥ 3 且审核通过评价 ≥ 2，说明被反复加入清单并留下真实反馈。',
    short: '收藏 ≥ 3 · 评价 ≥ 2'
  },
  {
    key: 'hidden', label: '小众宝藏', icon: '💎', color: '#7B68EE',
    desc: '评分 ≥ 4.0 且评价数 1–5 条，口碑好但尚未被大众挤爆（非实时人流）。',
    short: '评分 ≥ 4.0 · 评价 1–5'
  },
  {
    key: 'verified', label: '真实点评认证', icon: '✅', color: '#2A9D8F',
    desc: '审核通过评价 ≥ 3 条且均分 ≥ 4.0，评价经过人工审核，非灌水数据。',
    short: '评价 ≥ 3 · 均分 ≥ 4.0'
  }
]

export const CONTENT_TYPES = [
  { key: 'spot', label: '景点', route: '/spots' },
  { key: 'food', label: '美食', route: '/foods' },
  { key: 'culture', label: '文化', route: '/cultures' }
]

export function getRule(key) {
  return LEADERBOARD_RULES.find(r => r.key === key) || LEADERBOARD_RULES[0]
}

export function getTagStyle(tag) {
  const rule = LEADERBOARD_RULES.find(r => r.label === tag)
  return rule ? { color: rule.color, background: `${rule.color}18` } : { color: '#9A9590', background: '#9A959018' }
}

export function parseImages(images) {
  if (!images) return []
  if (Array.isArray(images)) return images
  try {
    const parsed = JSON.parse(images)
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return []
  }
}

export function getLeaderboardImage(item) {
  const imgs = parseImages(item.images)
  return imgs[0] || '/images/placeholder.png'
}
