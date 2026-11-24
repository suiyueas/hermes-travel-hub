import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { getUnreadCount, getNotifications, markAsRead, markAllAsRead, deleteNotification } from '@tourist/api/notification'

export const useNotificationStore = defineStore('notification', () => {
  // 状态
  const unreadCount = ref(0)
  const countByType = ref({})
  const notifications = ref([])
  const loading = ref(false)
  const pollingTimer = ref(null)

  // 计算属性
  const hasUnread = computed(() => unreadCount.value > 0)

  // 获取未读数量
  async function fetchUnreadCount() {
    try {
      const res = await getUnreadCount()
      if (res && res.data) {
        unreadCount.value = res.data.count || 0
        countByType.value = res.data.countByType || {}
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
      // 更新未读数量
      if (unreadCount.value > 0) {
        unreadCount.value--
      }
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
      unreadCount.value = 0
      countByType.value = {}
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

  // 开始轮询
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

  // 重置状态
  function reset() {
    unreadCount.value = 0
    countByType.value = {}
    notifications.value = []
    stopPolling()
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
    startPolling,
    stopPolling,
    reset
  }
})
