import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as loginApi, refreshToken as refreshApi } from '@tourist/api/auth'
import { getProfile } from '@tourist/api/user'

// localStorage 键统一加 web. 前缀，与管理端（admin.*）隔离，避免同域名下两端互相覆盖 token
const STORAGE_KEYS = {
  token: 'web.accessToken',
  refreshToken: 'web.refreshToken',
  userInfo: 'web.userInfo'
}

// 旧版本未加命名空间的键：迁移到 web.* 后删除
const LEGACY_KEYS = ['accessToken', 'refreshToken', 'userInfo']
LEGACY_KEYS.forEach((key) => {
  const legacy = localStorage.getItem(key)
  if (legacy === null) return
  if (localStorage.getItem(`web.${key}`) === null) {
    localStorage.setItem(`web.${key}`, legacy)
  }
  localStorage.removeItem(key)
})

// 历史 viewMode 键：后端已去 viewMode 化，直接作废（管理端入口改按 role==='ADMIN' 判断）
;['viewMode', 'web.viewMode'].forEach((key) => localStorage.removeItem(key))

function readJSON(key) {
  try {
    return JSON.parse(localStorage.getItem(key) || 'null')
  } catch (e) {
    return null
  }
}

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem(STORAGE_KEYS.token) || '')
  const refreshTokenValue = ref(localStorage.getItem(STORAGE_KEYS.refreshToken) || '')
  const userInfo = ref(readJSON(STORAGE_KEYS.userInfo))

  const isLoggedIn = computed(() => !!token.value)
  const isAdmin = computed(() => userInfo.value?.role === 'ADMIN')

  // 登录
  async function login(username, password) {
    const res = await loginApi({ username, password })
    const data = res.data
    token.value = data.accessToken
    refreshTokenValue.value = data.refreshToken
    userInfo.value = {
      userId: data.userId,
      username: data.username,
      role: data.role
    }

    localStorage.setItem(STORAGE_KEYS.token, data.accessToken)
    localStorage.setItem(STORAGE_KEYS.refreshToken, data.refreshToken)
    localStorage.setItem(STORAGE_KEYS.userInfo, JSON.stringify(userInfo.value))

    // 获取完整用户资料
    try {
      const profileRes = await getProfile()
      userInfo.value = profileRes.data
      localStorage.setItem(STORAGE_KEYS.userInfo, JSON.stringify(userInfo.value))
    } catch (e) {
      // 忽略，用登录返回的基本信息
    }

    return data
  }

  // 刷新 Token
  async function refresh() {
    if (!refreshTokenValue.value) throw new Error('无 refreshToken')
    const res = await refreshApi(refreshTokenValue.value)
    const data = res.data
    token.value = data.accessToken
    refreshTokenValue.value = data.refreshToken
    localStorage.setItem(STORAGE_KEYS.token, data.accessToken)
    localStorage.setItem(STORAGE_KEYS.refreshToken, data.refreshToken)
    return data.accessToken
  }

  // 用服务端最新资料刷新本地缓存（头像等字段在数据库变更后本地缓存会过期）
  async function syncProfile() {
    if (!token.value) return
    try {
      const profileRes = await getProfile()
      if (profileRes.data) {
        userInfo.value = { ...(userInfo.value || {}), ...profileRes.data }
        localStorage.setItem(STORAGE_KEYS.userInfo, JSON.stringify(userInfo.value))
      }
    } catch (e) {
      // 刷新失败保留本地缓存，不阻断页面
    }
  }

  // 更新头像（同时持久化，保证顶部导航与刷新后都同步）
  function updateAvatar(avatar) {
    userInfo.value = { ...(userInfo.value || {}), avatar }
    localStorage.setItem(STORAGE_KEYS.userInfo, JSON.stringify(userInfo.value))
  }

  // 登出
  function logout() {
    token.value = ''
    refreshTokenValue.value = ''
    userInfo.value = null
    localStorage.removeItem(STORAGE_KEYS.token)
    localStorage.removeItem(STORAGE_KEYS.refreshToken)
    localStorage.removeItem(STORAGE_KEYS.userInfo)
  }

  return {
    token,
    refreshToken: refreshTokenValue,
    userInfo,
    isLoggedIn,
    isAdmin,
    login,
    refresh,
    syncProfile,
    updateAvatar,
    logout
  }
})
