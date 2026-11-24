<template>
  <div 
    class="notification-item" 
    :class="{ unread: notification.isRead === 0 }"
    @click="$emit('click', notification)"
  >
    <!-- 未读标记 -->
    <div v-if="notification.isRead === 0" class="unread-dot"></div>
    
    <!-- 图标 -->
    <div class="item-icon" :class="typeClass">
      {{ typeIcon }}
    </div>
    
    <!-- 内容 -->
    <div class="item-content">
      <div class="item-header">
        <h4 class="item-title">{{ notification.title }}</h4>
        <span class="item-time">{{ formatTime(notification.createdAt) }}</span>
      </div>
      <p class="item-text">{{ notification.content }}</p>
      <div class="item-actions" v-if="notification.jumpUrl">
        <button class="action-link" @click.stop="$emit('click', notification)">
          {{ actionText }}
        </button>
      </div>
    </div>
    
    <!-- 删除按钮 -->
    <button class="delete-btn" @click.stop="$emit('delete', notification.id)" title="删除">
      <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
      </svg>
    </button>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  notification: {
    type: Object,
    required: true
  }
})

defineEmits(['click', 'read', 'delete'])

// 通知类型图标
const typeIcons = {
  order: '📦',
  member: '👑',
  system: '🔔',
  interact: '💬',
  operate: '📢',
  ai: '🤖'
}

// 通知类型样式类
const typeClasses = {
  order: 'type-order',
  member: 'type-member',
  system: 'type-system',
  interact: 'type-interact',
  operate: 'type-operate',
  ai: 'type-ai'
}

const typeIcon = computed(() => typeIcons[props.notification.notificationType] || '🔔')
const typeClass = computed(() => typeClasses[props.notification.notificationType] || 'type-system')

// 操作文本
const actionText = computed(() => {
  const type = props.notification.notificationType
  if (type === 'order') return '查看订单'
  if (type === 'member') return '查看详情'
  if (type === 'interact') return '查看评论'
  if (type === 'ai') return '查看行程'
  return '查看详情'
})

// 格式化时间
function formatTime(dateStr) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now - date
  
  // 1分钟内
  if (diff < 60000) return '刚刚'
  // 1小时内
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  // 24小时内
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  // 7天内
  if (diff < 604800000) return `${Math.floor(diff / 86400000)}天前`
  
  // 超过7天显示日期
  const month = date.getMonth() + 1
  const day = date.getDate()
  return `${month}月${day}日`
}
</script>

<style scoped>
.notification-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px 20px;
  cursor: pointer;
  transition: background 0.2s;
  position: relative;
}

.notification-item:hover {
  background: rgba(0, 0, 0, 0.02);
}

.notification-item.unread {
  background: rgba(200, 85, 61, 0.04);
}

.notification-item.unread:hover {
  background: rgba(200, 85, 61, 0.08);
}

.unread-dot {
  position: absolute;
  left: 8px;
  top: 20px;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #E53E3E;
}

.item-icon {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  flex-shrink: 0;
}

.type-order { background: rgba(59, 130, 246, 0.1); }
.type-member { background: rgba(212, 168, 83, 0.1); }
.type-system { background: rgba(107, 114, 128, 0.1); }
.type-interact { background: rgba(16, 185, 129, 0.1); }
.type-operate { background: rgba(245, 158, 11, 0.1); }
.type-ai { background: rgba(139, 92, 246, 0.1); }

.item-content {
  flex: 1;
  min-width: 0;
}

.item-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 4px;
}

.item-title {
  font-family: var(--font-body, 'Crimson Pro', Georgia, serif);
  font-size: 14px;
  font-weight: 600;
  color: var(--text-dark, #1A1614);
  margin: 0;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.item-time {
  font-family: var(--font-body, 'Crimson Pro', Georgia, serif);
  font-size: 12px;
  color: var(--text-muted, #8A8580);
  flex-shrink: 0;
}

.item-text {
  font-family: var(--font-body, 'Crimson Pro', Georgia, serif);
  font-size: 13px;
  color: var(--text-body, #4A4540);
  margin: 0;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.item-actions {
  margin-top: 8px;
}

.action-link {
  font-family: var(--font-body, 'Crimson Pro', Georgia, serif);
  font-size: 12px;
  font-weight: 600;
  color: var(--primary, #C8553D);
  background: none;
  border: none;
  cursor: pointer;
  padding: 0;
  transition: opacity 0.2s;
}

.action-link:hover {
  opacity: 0.8;
}

.delete-btn {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  border: none;
  background: none;
  color: var(--text-muted, #8A8580);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  opacity: 0;
  transition: all 0.2s;
  flex-shrink: 0;
}

.notification-item:hover .delete-btn {
  opacity: 1;
}

.delete-btn:hover {
  background: rgba(0, 0, 0, 0.08);
  color: var(--text-dark, #1A1614);
}
</style>
