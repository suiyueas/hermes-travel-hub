import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { getUnreadCount, getNotifications, markAsRead, markAllAsRead, deleteNotification } from '@tourist/api/notification'
import { useUserStore } from './user'

export const useNotificationStore = defineStore('notification', () => {
  // 状态
  const unreadCount = ref(0)
  const countByType = ref({})
  const notifications = ref([])
  const loading = ref(false)
  const pollingTimer = ref(null)
  const socket = ref(null)
  const wsConnected = ref(false)
  let reconnectTimer = null

  // 桌面通知：开关由「通知设置」页写入 localStorage，权限由浏览器授予
  const desktopEnabled = ref(localStorage.getItem('desktopNotifyEnabled') === '1')
  const baselineCount = ref(null) // 首次拉取只建立基线，避免把历史消息全部弹一遍

  // 计算属性
  const hasUnread = computed(() => unreadCount.value > 0)

  // 真正弹出桌面通知
  function showDesktopNotification(notification) {
    if (!desktopEnabled.value) return
    if (!('Notification' in window) || Notification.permission !== 'granted') return
    const title = notification?.title || '新通知'
    const body = notification?.content || '你有一条新的站内通知'
    try {
      const n = new Notification(title, {
        body,
        tag: `tourist-notification-${notification?.id || Date.now()}`,
        icon: '/images/placeholder.png'
      })
      n.onclick = () => {
        window.focus()
        if (notification?.jumpUrl) {
          window.location.href = notification.jumpUrl
        }
        n.close()
      }
      // 8 秒后自动关闭，避免堆积
      setTimeout(() => n.close(), 8000)
    } catch (e) {
      console.debug('桌面通知弹出失败', e)
    }
  }

  // 未读数增加时，取最新一条站内通知弹桌面提醒
  async function notifyNewArrival() {
    if (!desktopEnabled.value || !('Notification' in window) || Notification.permission !== 'granted') return
    try {
      const res = await getNotifications({ pageNum: 1, pageSize: 1 })
      const latest = res?.data?.records?.[0] || res?.data?.rows?.[0]
      if (latest && latest.isRead === 0) {
        showDesktopNotification(latest)
      }
    } catch (e) {
      console.debug('拉取最新通知失败', e)
    }
  }

  // 获取未读数量
  async function fetchUnreadCount() {
    try {
      const res = await getUnreadCount()
      if (res && res.data) {
        const nextCount = res.data.count || 0
        const isNewArrival = baselineCount.value !== null && nextCount > baselineCount.value
        unreadCount.value = nextCount
        countByType.value = res.data.countByType || {}
        baselineCount.value = nextCount
        if (isNewArrival) {
          notifyNewArrival()
        }
      }
    } catch (e) {
      // 静默处理错误，避免页面加载时报错
      console.debug('获取未读通知数量失败', e)
    }
  }

  // 获取通知列表
  async function fetchNotifications(params = {}) {
    loading.value = true
    try {
      const res = await getNotifications(params)
      if (res && res.data) {
        notifications.value = res.data.records || []
      }
      return res ? res.data : null
    } catch (e) {
      console.debug('获取通知列表失败', e)
      return null
    } finally {
      loading.value = false
    }
  }

  // 标记已读
  async function markNotificationAsRead(id) {
    try {
      await markAsRead(id)
      // 更新本地状态
      const notification = notifications.value.find(n => n.id === id)
      if (notification) {
        notification.isRead = 1
        notification.readAt = new Date().toISOString()
      }
      // 以服务端为准刷新未读数量，避免本地计数与数据库不一致
      await fetchUnreadCount()
      return true
    } catch (e) {
      console.error('标记已读失败', e)
      return false
    }
  }

  // 标记所有已读
  async function markAllNotificationsAsRead() {
    try {
      await markAllAsRead()
      // 更新本地状态
      notifications.value.forEach(n => {
        n.isRead = 1
        n.readAt = new Date().toISOString()
      })
      // 以服务端为准刷新未读数量与分类计数
      await fetchUnreadCount()
      return true
    } catch (e) {
      console.error('标记所有已读失败', e)
      return false
    }
  }

  // 删除通知
  async function removeNotification(id) {
    try {
      await deleteNotification(id)
      // 更新本地状态
      const index = notifications.value.findIndex(n => n.id === id)
      if (index !== -1) {
        const notification = notifications.value[index]
        if (notification.isRead === 0 && unreadCount.value > 0) {
          unreadCount.value--
        }
        notifications.value.splice(index, 1)
      }
      return true
    } catch (e) {
      console.error('删除通知失败', e)
      return false
    }
  }

  // 实时通知：原生 WebSocket，握手时携带 access token
  function connectWebSocket() {
    disconnectWebSocket()
    const token = useUserStore().token
    if (!token) return
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
    const url = `${protocol}//${window.location.host}/ws/notifications?token=${encodeURIComponent(token)}`
    try {
      const ws = new WebSocket(url)
      socket.value = ws
      ws.onopen = () => {
        wsConnected.value = true
        fetchUnreadCount()
      }
      ws.onmessage = (event) => {
        try {
          const msg = JSON.parse(event.data)
          if (msg.type !== 'notification' || !msg.data) return
          if (!notifications.value.some(n => n.id === msg.data.id)) {
            notifications.value.unshift(msg.data)
          }
          fetchUnreadCount()
          showDesktopNotification(msg.data)
        } catch (e) {
          console.debug('通知消息解析失败', e)
        }
      }
      ws.onclose = () => {
        wsConnected.value = false
        socket.value = null
        scheduleReconnect()
      }
      ws.onerror = () => {
        try { ws.close() } catch (e) { console.debug(e) }
      }
    } catch (e) {
      console.debug('WebSocket 连接失败', e)
      scheduleReconnect()
    }
  }

  function scheduleReconnect() {
    if (reconnectTimer || !useUserStore().token) return
    reconnectTimer = setTimeout(() => {
      reconnectTimer = null
      if (useUserStore().token) connectWebSocket()
    }, 5000)
  }

  function disconnectWebSocket() {
    if (reconnectTimer) {
      clearTimeout(reconnectTimer)
      reconnectTimer = null
    }
    if (socket.value) {
      try { socket.value.close() } catch (e) { console.debug(e) }
      socket.value = null
    }
    wsConnected.value = false
  }

  // 开始轮询（WebSocket 不可用时的兜底）
  function startPolling(interval = 30000) {
    stopPolling()
    // 延迟执行第一次请求，避免页面加载时立即报错
    setTimeout(() => {
      fetchUnreadCount()
    }, 1000)
    pollingTimer.value = setInterval(fetchUnreadCount, interval)
  }

  // 停止轮询
  function stopPolling() {
    if (pollingTimer.value) {
      clearInterval(pollingTimer.value)
      pollingTimer.value = null
    }
  }

  // 设置桌面通知开关（由通知设置页调用）
  function setDesktopEnabled(enabled) {
    desktopEnabled.value = !!enabled
    localStorage.setItem('desktopNotifyEnabled', enabled ? '1' : '0')
  }

  // 重置状态
  function reset() {
    unreadCount.value = 0
    countByType.value = {}
    notifications.value = []
    baselineCount.value = null
    stopPolling()
    disconnectWebSocket()
  }

  return {
    // 状态
    unreadCount,
    countByType,
    notifications,
    loading,
    
    // 计算属性
    hasUnread,
    
    // 方法
    fetchUnreadCount,
    fetchNotifications,
    markNotificationAsRead,
    markAllNotificationsAsRead,
    removeNotification,
    showDesktopNotification,
    setDesktopEnabled,
    startPolling,
    stopPolling,
    connectWebSocket,
    disconnectWebSocket,
    wsConnected,
    reset
  }
})
