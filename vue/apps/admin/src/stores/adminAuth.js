import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { adminLogin as loginApi, adminRefreshToken as refreshApi } from '@tourist/api/adminAuth'

const STORAGE_KEYS = {
  token: 'admin.accessToken',
  refreshToken: 'admin.refreshToken',
  userInfo: 'admin.userInfo'
}

function readJSON(key) {
  try {
    return JSON.parse(localStorage.getItem(key) || 'null')
  } catch (e) {
    return null
  }
}

export const useAdminAuthStore = defineStore('adminAuth', () => {
  const token = ref(localStorage.getItem(STORAGE_KEYS.token) || '')
  const refreshTokenValue = ref(localStorage.getItem(STORAGE_KEYS.refreshToken) || '')
  const userInfo = ref(readJSON(STORAGE_KEYS.userInfo))

  const isLoggedIn = computed(() => !!token.value)

  function persistTokens(data) {
    token.value = data.accessToken
    refreshTokenValue.value = data.refreshToken
    localStorage.setItem(STORAGE_KEYS.token, data.accessToken)
    localStorage.setItem(STORAGE_KEYS.refreshToken, data.refreshToken)
  }

  function persistUser(user) {
    userInfo.value = user
    localStorage.setItem(STORAGE_KEYS.userInfo, JSON.stringify(user))
  }

  async function login(username, password) {
    const res = await loginApi({ username, password })
    const data = res.data

    persistTokens(data)
    persistUser({
      adminId: data.adminId,
      username: data.username,
      displayName: data.displayName,
      avatar: data.avatar
    })

    return data
  }

  async function refresh() {
    if (!refreshTokenValue.value) throw new Error('无 refreshToken')
    const res = await refreshApi(refreshTokenValue.value)
    persistTokens(res.data)
    return token.value
  }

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
    login,
    refresh,
    logout
  }
})