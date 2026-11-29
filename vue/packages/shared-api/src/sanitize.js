/**
 * 渲染层 HTML 白名单清洗（web / admin 共用）。
 *
 * 服务端已在写入时过滤（HtmlSanitizer），这里再兜底一次：
 * 1) 历史脏数据仍可能含恶意标签；
 * 2) AI 回答里用户输入的原文会被模型复述，必须先转义再生成受控标记。
 */

const DROP_TAGS = new Set([
  'script', 'style', 'iframe', 'object', 'embed', 'form',
  'input', 'button', 'select', 'textarea', 'svg', 'math', 'link', 'meta'
])

const PROFILES = {
  // 游记 / 文化图文正文
  rich: {
    tags: new Set(['p', 'br', 'div', 'span', 'strong', 'b', 'em', 'i', 'u', 's',
      'h1', 'h2', 'h3', 'h4', 'h5', 'h6', 'ul', 'ol', 'li', 'blockquote',
      'a', 'img', 'table', 'thead', 'tbody', 'tr', 'th', 'td']),
    attrs: new Set(['href', 'src', 'alt', 'title', 'class', 'target', 'rel', 'colspan', 'rowspan'])
  },
  // AI 消息：renderCitations 生成的 chip、加粗与换行
  inline: {
    tags: new Set(['strong', 'b', 'em', 'i', 'br', 'a', 'span', 'code', 'pre']),
    attrs: new Set(['href', 'title', 'class', 'target', 'rel'])
  },
  // 搜索高亮：只保留 <em>
  highlight: {
    tags: new Set(['em']),
    attrs: new Set()
  }
}

const HTML_ESCAPES = {
  '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
}

export function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, (ch) => HTML_ESCAPES[ch])
}

function safeUrl(value) {
  const url = String(value ?? '').trim()
  if (url.startsWith('//')) return null // 协议相对地址，避免指向外部域名
  if (/^(https?:|mailto:)/i.test(url) || url.startsWith('/') || url.startsWith('#')) {
    return url
  }
  return null
}

export function sanitizeHtml(html, profile = 'rich') {
  if (html == null) return ''
  if (typeof DOMParser === 'undefined') return escapeHtml(html)

  const config = PROFILES[profile] || PROFILES.rich
  const doc = new DOMParser().parseFromString(String(html), 'text/html')

  const walk = (parent) => {
    for (const node of Array.from(parent.childNodes)) {
      if (node.nodeType !== 1) continue
      const tag = node.tagName.toLowerCase()
      if (DROP_TAGS.has(tag)) {
        node.remove()
        continue
      }
      walk(node)
      if (!config.tags.has(tag)) {
        // 不允许的标签展开为文本，避免内容丢失
        node.replaceWith(...Array.from(node.childNodes))
        continue
      }
      for (const attr of Array.from(node.attributes)) {
        const name = attr.name.toLowerCase()
        if (!config.attrs.has(name)) {
          node.removeAttribute(attr.name)
          continue
        }
        if (name === 'href' || name === 'src') {
          const url = safeUrl(attr.value)
          if (!url) {
            node.removeAttribute(attr.name)
            continue
          }
          node.setAttribute(name, url)
        }
      }
      if (tag === 'a') {
        node.setAttribute('target', '_blank')
        node.setAttribute('rel', 'noopener noreferrer')
      }
    }
  }

  walk(doc.body)
  return doc.body.innerHTML
}
