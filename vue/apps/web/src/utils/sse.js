/**
 * SSE 流式请求工具
 * 用于 AI 聊天、行程生成、游记生成等场景
 *
 * @param {Object} options
 * @param {Function} options.onMessage - 收到完整 SSE 事件数据时回调（JSON 格式，如 status/results）
 * @param {Function} options.onChunk   - 收到增量文本内容时回调
 * @param {Function} options.onError   - 错误回调
 * @param {Function} options.onDone    - 流结束回调
 * @param {string}   options.token     - 认证 token
 * @returns {Function} cancel - 调用可中断流式请求
 */
export function streamRequest(url, body, { onMessage, onChunk, onError, onDone, token }) {
  const controller = new AbortController()

  const headers = {
    'Content-Type': 'application/json'
  }
  if (token) {
    headers['Authorization'] = `Bearer ${token}`
  }

  fetch(url, {
    method: 'POST',
    headers,
    body: JSON.stringify(body),
    signal: controller.signal
  })
    .then((response) => {
      if (!response.ok) {
        throw new Error(`HTTP ${response.status}`)
      }
      const reader = response.body.getReader()
      const decoder = new TextDecoder()
      let buffer = ''

      function read() {
        reader.read().then(({ done, value }) => {
          if (done) {
            onDone?.()
            return
          }
          buffer += decoder.decode(value, { stream: true })
          // 解析 SSE 格式：data: ...\n\n
          const parts = buffer.split('\n\n')
          buffer = parts.pop() || ''
          for (const part of parts) {
            const lines = part.split('\n')
            for (const line of lines) {
              if (line.startsWith('data:')) {
                const data = line.slice(5).trim()
                if (data === '[DONE]') {
                  onDone?.()
                  return
                }
                // 尝试解析 JSON，判断是否为 content 类型的流式片段
                try {
                  const parsed = JSON.parse(data)
                  if (parsed.type === 'content' && parsed.text) {
                    onChunk?.(parsed.text)
                  } else {
                    onMessage?.(data)
                  }
                } catch {
                  // 非 JSON 格式，直接作为 message 处理
                  onMessage?.(data)
                }
              }
            }
          }
          read()
        }).catch((err) => {
          if (err.name === 'AbortError') {
            onDone?.()
            return
          }
          onError?.(err)
        })
      }
      read()
    })
    .catch((err) => {
      if (err.name === 'AbortError') {
        onDone?.()
        return
      }
      onError?.(err)
    })

  // 返回取消函数
  return () => controller.abort()
}
