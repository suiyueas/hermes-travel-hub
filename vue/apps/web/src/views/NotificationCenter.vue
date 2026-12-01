<template>
  <div class="notification-center-page">
    <!-- ═══ 页头 ═══ -->
    <header class="page-head">
      <div class="head-content">
        <div class="head-top">
          <button class="back-btn" @click="router.back()">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <polyline points="15 18 9 12 15 6"/>
            </svg>
          </button>
          <div class="head-label">
            <span class="label-line"></span>
            <span class="label-text">NOTIFICATION CENTER</span>
          </div>
        </div>
        <h1 class="page-title">{{ t('page.notificationCenter') }}</h1>
      </div>
      <div class="head-actions">
        <button class="action-btn" @click="handleMarkAllRead" :disabled="!notificationStore.hasUnread">
          全部已读
        </button>
        <button class="action-btn" @click="router.push('/notifications/settings')">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1 0 2.83 2 2 0 0 1-2.83 0l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83 0 2 2 0 0 1 0-2.83l.06-.06A1.65 1.65 0 0 0 4.68 15a1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1-2-2 2 2 0 0 1 2-2h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 0-2.83 2 2 0 0 1 2.83 0l.06.06A1.65 1.65 0 0 0 9 4.68a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 2-2 2 2 0 0 1 2 2v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 0 2 2 0 0 1 0 2.83l-.06.06A1.65 1.65 0 0 0 19.4 9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 2 2 2 2 0 0 1-2 2h-.09a1.65 1.65 0 0 0-1.51 1z"/>
          </svg>
          设置
        </button>
      </div>
    </header>

    <!-- ═══ 筛选标签 ═══ -->
    <div class="filter-tabs">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        class="tab-item"
        :class="{ active: activeTab === tab.value }"
        @click="switchTab(tab.value)"
      >
        {{ tab.label }}
        <span v-if="tab.count > 0" class="tab-count">{{ tab.count }}</span>
      </button>
    </div>

    <!-- ═══ 通知列表 ═══ -->
    <div class="notification-list" v-loading="loading">
      <div v-if="notifications.length === 0" class="empty-state">
        <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1" opacity="0.3">
          <path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/>
          <path d="M13.73 21a2 2 0 0 1-3.46 0"/>
        </svg>
        <h3>暂无通知</h3>
        <p>当有新的消息时，会在这里显示</p>
      </div>

      <div v-else class="notification-items">
        <NotificationItem
          v-for="notification in notifications"
          :key="notification.id"
          :notification="notification"
          @click="handleNotificationClick"
          @delete="handleDelete"
        />
      </div>

      <!-- 加载更多 -->
      <div v-if="hasMore" class="load-more">
        <button class="load-more-btn" @click="loadMore" :disabled="loading">
          {{ loading ? '加载中...' : '加载更多' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useNotificationStore } from '../stores/notification'
import { useUserStore } from '../stores/user'
import NotificationItem from '../components/NotificationItem.vue'
import { normalizeNotificationJumpUrl, isExternalUrl } from '../utils/notificationJump'
import { ElMessage } from 'element-plus'
const { t } = useI18n()

const router = useRouter()
const notificationStore = useNotificationStore()
const userStore = useUserStore()

const loading = ref(false)
const activeTab = ref('all')
const pageNum = ref(1)
const pageSize = 20
const hasMore = ref(true)

// 筛选标签
const tabs = computed(() => [
  { label: '全部', value: 'all', count: 0 },
  { label: '未读', value: 'unread', count: notificationStore.unreadCount },
  { label: '订单', value: 'order', count: notificationStore.countByType.order || 0 },
  { label: '会员', value: 'member', count: notificationStore.countByType.member || 0 },
  { label: '系统', value: 'system', count: notificationStore.countByType.system || 0 },
  { label: '互动', value: 'interact', count: notificationStore.countByType.interact || 0 },
  { label: '运营', value: 'operate', count: notificationStore.countByType.operate || 0 },
  { label: 'AI', value: 'ai', count: notificationStore.countByType.ai || 0 },
  { label: '审核', value: 'audit', count: notificationStore.countByType.audit || 0 },
  { label: '安全', value: 'security', count: notificationStore.countByType.security || 0 },
  { label: '内容', value: 'content', count: notificationStore.countByType.content || 0 }
])

// 通知列表
const notifications = ref([])

// 切换标签
function switchTab(tab) {
  activeTab.value = tab
  pageNum.value = 1
  hasMore.value = true
  notifications.value = []
  loadNotifications()
}

// 加载通知
async function loadNotifications() {
  loading.value = true
  try {
    const params = {
      pageNum: pageNum.value,
      pageSize: pageSize
    }
    
    if (activeTab.value === 'unread') {
      params.unread = true
    } else if (activeTab.value !== 'all') {
      params.type = activeTab.value
    }
    
    const data = await notificationStore.fetchNotifications(params)
    if (data) {
      if (pageNum.value === 1) {
        notifications.value = data.records || []
      } else {
        notifications.value.push(...(data.records || []))
      }
      hasMore.value = (data.records || []).length === pageSize
    }
  } catch (e) {
    console.error('获取通知失败', e)
  } finally {
    loading.value = false
  }
}

// 加载更多
function loadMore() {
  pageNum.value++
  loadNotifications()
}

// 点击通知
async function handleNotificationClick(notification) {
  if (notification.isRead === 0) {
    await notificationStore.markNotificationAsRead(notification.id)
  }
  if (!notification.jumpUrl) return

  const target = normalizeNotificationJumpUrl(notification.jumpUrl)
  if (!target) return

  // 外链直接打开；内部地址先确认路由存在，避免被兜底路由重定向到首页
  const external = isExternalUrl(target)
  if (!external) {
    const resolved = router.resolve(target)
    if (!resolved.name) {
      ElMessage.warning('该通知的跳转地址暂不可用')
      return
    }
  }

  if (notification.jumpTarget === '_blank' || external) {
    window.open(target, '_blank')
  } else {
    router.push(target)
  }
}

// 删除通知
async function handleDelete(id) {
  const success = await notificationStore.removeNotification(id)
  if (success) {
    notifications.value = notifications.value.filter(n => n.id !== id)
    ElMessage.success('已删除通知')
  }
}

// 标记所有已读
async function handleMarkAllRead() {
  const success = await notificationStore.markAllNotificationsAsRead()
  if (success) {
    // 重新拉取服务端数据，确保列表里的 isRead 状态不被本地旧状态覆盖
    await loadNotifications()
    await notificationStore.fetchUnreadCount()
    ElMessage.success('已全部标记为已读')
  }
}

onMounted(() => {
  loadNotifications()
  notificationStore.fetchUnreadCount()
})
</script>

<style scoped>
.notification-center-page {
  --c-bg: #FAF6F1;
  --c-surface: #FFFFFF;
  --c-text: #1A1614;
  --c-text2: #4A4540;
  --c-text3: #8A8580;
  --c-primary: #C8553D;
  --c-primary-light: #E87461;
  --c-accent: #F28F3B;
  --c-border: rgba(0,0,0,0.06);
  --font-display: 'Playfair Display', 'Noto Serif SC', Georgia, serif;
  --font-body: 'DM Sans', 'Noto Serif SC', -apple-system, sans-serif;
  --radius: 16px;
  --radius-sm: 10px;
  --radius-pill: 100px;
  
  background: var(--c-bg);
  min-height: 100vh;
  padding-bottom: 80px;
}

/* ═══ 页头 ═══ */
.page-head {
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px 24px 0;
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: 24px;
}

.head-top {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}

.back-btn {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  border: none;
  background: rgba(0,0,0,0.05);
  color: var(--c-text);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
}

.back-btn:hover {
  background: rgba(0,0,0,0.1);
}

.head-label {
  display: flex;
  align-items: center;
  gap: 10px;
}

.label-line {
  width: 32px;
  height: 2px;
  background: var(--c-primary);
  border-radius: 1px;
}

.label-text {
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.15em;
  color: var(--c-primary);
}

.page-title {
  font-family: var(--font-display);
  font-size: clamp(26px, 4vw, 32px);
  font-weight: 700;
  color: var(--c-text);
  margin: 0;
  line-height: 1.2;
}

.head-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.action-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 500;
  color: var(--c-primary);
  background: var(--c-surface);
  border: 1.5px solid var(--c-border);
  padding: 8px 16px;
  border-radius: var(--radius-pill);
  cursor: pointer;
  transition: all 0.25s;
}

.action-btn:hover {
  border-color: rgba(200, 85, 61, 0.3);
  background: rgba(200, 85, 61, 0.05);
}

.action-btn:disabled {
  color: var(--c-text3);
  cursor: not-allowed;
}

/* ═══ 筛选标签 ═══ */
.filter-tabs {
  max-width: 1200px;
  margin: 0 auto 20px;
  padding: 0 24px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.tab-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 500;
  color: var(--c-text2);
  background: var(--c-surface);
  border: 1.5px solid var(--c-border);
  padding: 8px 16px;
  border-radius: var(--radius-pill);
  cursor: pointer;
  transition: all 0.25s;
}

.tab-item:hover {
  border-color: rgba(200, 85, 61, 0.3);
  color: var(--c-primary);
}

.tab-item.active {
  background: var(--c-primary);
  border-color: var(--c-primary);
  color: #fff;
}

.tab-count {
  font-size: 11px;
  font-weight: 600;
  opacity: 0.7;
}

.tab-item.active .tab-count {
  opacity: 0.9;
}

/* ═══ 通知列表 ═══ */
.notification-list {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
}

.notification-items {
  background: var(--c-surface);
  border-radius: var(--radius);
  border: 1px solid var(--c-border);
  overflow: hidden;
}

.empty-state {
  text-align: center;
  padding: 80px 20px;
}

.empty-state h3 {
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 600;
  color: var(--c-text);
  margin: 16px 0 8px;
}

.empty-state p {
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text3);
}

.load-more {
  text-align: center;
  padding: 20px;
}

.load-more-btn {
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 500;
  color: var(--c-primary);
  background: none;
  border: none;
  cursor: pointer;
  padding: 8px 24px;
  border-radius: var(--radius-pill);
  transition: background 0.2s;
}

.load-more-btn:hover {
  background: rgba(200, 85, 61, 0.08);
}

.load-more-btn:disabled {
  color: var(--c-text3);
  cursor: not-allowed;
}

/* ═══ 响应式 ═══ */
@media (max-width: 900px) {
  .page-head {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
  }
}

@media (max-width: 640px) {
  .page-head {
    padding: 16px 16px 0;
  }
  
  .filter-tabs {
    padding: 0 16px;
    gap: 6px;
  }
  
  .tab-item {
    font-size: 12px;
    padding: 6px 12px;
  }
  
  .notification-list {
    padding: 0 16px;
  }
}
</style>
