import axios from 'axios'
import { ElMessage } from 'element-plus'

/**
 * 鉴权适配器
 *
 * shared-api 不依赖任何一端（web / admin）的 store 与 router，
 * 由各应用在启动时通过 configureAuth() 注入自己的实现：
 *
 *   configureAuth({
 *     getToken: () => store.token,          // 读取当前端的 accessToken
 *     refresh: () => store.refresh(),       // 刷新 token（返回新 accessToken）
 *     logout: () => store.logout(),         // 刷新失败后清理本地登录态
 *     onSessionExpired: () => router.push('/login') // 刷新失败后的跳转
 *   })
 */
const authAdapter = {
  getToken: () => '',
  refresh: async () => {
    throw new Error('未配置鉴权适配器（请在应用启动时调用 configureAuth）')
  },
  logout: () => {},
  onSessionExpired: () => {}
}

export function configureAuth(adapter) {
  Object.assign(authAdapter, adapter)
}

const request = axios.create({
  baseURL: '/api',
  timeout: 180000, // 3分钟全局超时，AI生成行程需要较长时间
  timeoutErrorMessage: '请求超时，AI 正在思考中，请稍后重试'
})

// 公开接口列表 — 不需要 token（仅匹配 /api/xxx 前缀的非 admin 请求）
const PUBLIC_PREFIXES = ['/auth/', '/admin/auth/', '/spots', '/recommend/chat', '/recommend/leaderboard', '/travelogue/published', '/trips/published', '/foods', '/cultures', '/rag/search', '/rag/ask', '/rag/hot', '/ai-persona/list']

function isPublicUrl(url) {
  // admin 请求永远需要 token
  if (url.includes('/admin/')) return false
  return PUBLIC_PREFIXES.some(prefix => url.includes(prefix))
}

// 请求拦截器
request.interceptors.request.use(
  (config) => {
    const isPublic = isPublicUrl(config.url || '')
    if (!isPublic) {
      const token = authAdapter.getToken()
      if (token) {
        config.headers['Authorization'] = `Bearer ${token}`
      }
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 响应拦截器
let isRefreshing = false
let pendingRequests = []

request.interceptors.response.use(
  (response) => {
    const res = response.data
    // 后端返回 { code, message, data } 结构
    if (res.code !== undefined && res.code !== 200) {
      // 404 资源不存在不弹 toast（由调用方自行处理）
      if (res.code !== 404) {
        ElMessage.error(res.message || '请求失败')
      }
      return Promise.reject(new Error(res.message || '请求失败'))
    }
    return res
  },
  async (error) => {
    const originalRequest = error.config

    // 登录/注册接口的 401 直接返回错误，不走刷新逻辑
    const isAuthRequest = originalRequest.url?.includes('/auth/login') || originalRequest.url?.includes('/auth/register')
    if (error.response?.status === 401 && isAuthRequest) {
      const msg = error.response?.data?.message || '用户名或密码错误'
      ElMessage.error(msg)
      return Promise.reject(error)
    }

    // 401 且未重试过 → 尝试刷新 Token
    if (error.response?.status === 401 && !originalRequest._retry) {
      // 游客访问了受保护接口：没有 token 可以刷新，静默失败即可。
      // 关键：退出登录后 refreshToken 已被清空，若在途请求此时返回 401，
      // 不能再走刷新失败分支触发 onSessionExpired，否则会被误送登录页。
      if (!authAdapter.getToken()) {
        return Promise.reject(error)
      }

      originalRequest._retry = true

      if (!isRefreshing) {
        isRefreshing = true
        try {
          const newToken = await authAdapter.refresh()
          originalRequest.headers['Authorization'] = `Bearer ${newToken}`
          // 重新发起队列中的请求
          pendingRequests.forEach((cb) => cb(newToken))
          pendingRequests = []
          return request(originalRequest)
        } catch (refreshError) {
          // 刷新失败，跳转登录
          authAdapter.logout()
          authAdapter.onSessionExpired()
          ElMessage.error('登录已过期，请重新登录')
          return Promise.reject(refreshError)
        } finally {
          isRefreshing = false
        }
      } else {
        // 正在刷新中，将请求加入队列
        return new Promise((resolve) => {
          pendingRequests.push((newToken) => {
            originalRequest.headers['Authorization'] = `Bearer ${newToken}`
            resolve(request(originalRequest))
          })
        })
      }
    }

    // 超时错误给出友好提示
    let msg
    if (error.code === 'ECONNABORTED' || error.message?.includes('timeout')) {
      msg = '请求超时，AI 正在思考中，请稍后重试'
    } else {
      msg = error.response?.data?.message || error.message || '网络错误'
    }
    ElMessage.error(msg)
    return Promise.reject(error)
  }
)

export default request