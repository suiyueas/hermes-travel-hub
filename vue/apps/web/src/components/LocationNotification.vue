<template>
  <div class="location-notification" v-if="showNotification">
    <Transition name="slide-up">
      <div class="notification-card" v-if="nearbySpot">
        <div class="notif-icon">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/>
            <circle cx="12" cy="10" r="3"/>
          </svg>
        </div>
        <div class="notif-body">
          <p class="notif-title">您附近有景点</p>
          <p class="notif-spot">
            <strong>{{ nearbySpot.name }}</strong>
            <span class="notif-distance">距离约 {{ nearbySpot.distance }} 米</span>
          </p>
          <p class="notif-hint">这是您行程外的宝藏打卡地</p>
        </div>
        <div class="notif-actions">
          <button class="notif-btn primary" @click="viewSpot">查看详情</button>
          <button class="notif-btn" @click="dismiss">稍后再说</button>
        </div>
        <button class="notif-close" @click="dismiss">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
          </svg>
        </button>
      </div>
    </Transition>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'

const props = defineProps({
  nearbySpots: { type: Array, default: () => [] }
})

const router = useRouter()
const showNotification = ref(false)
const nearbySpot = ref(null)
const dismissedSpots = ref(new Set())

// 监听附近景点变化
watch(() => props.nearbySpots, (spots) => {
  if (!spots?.length) {
    showNotification.value = false
    return
  }
  // 找到第一个未被忽略的附近景点
  const nextSpot = spots.find(s => !dismissedSpots.value.has(s.id))
  if (nextSpot) {
    nearbySpot.value = nextSpot
    showNotification.value = true
  } else {
    showNotification.value = false
  }
}, { deep: true })

function viewSpot() {
  if (nearbySpot.value) {
    router.push(`/spots/${nearbySpot.value.id}`)
  }
  dismiss()
}

function dismiss() {
  if (nearbySpot.value) {
    dismissedSpots.value.add(nearbySpot.value.id)
  }
  showNotification.value = false
  nearbySpot.value = null
}
</script>

<style scoped>
.location-notification {
  position: fixed;
  bottom: 24px;
  right: 24px;
  z-index: 900;
  max-width: 380px;
}

.notification-card {
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
  padding: 18px;
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  position: relative;
  border: 1px solid rgba(42, 157, 143, 0.2);
}

.notif-icon {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: linear-gradient(135deg, #2A9D8F, #52B788);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  flex-shrink: 0;
}

.notif-body {
  flex: 1;
  min-width: 200px;
}

.notif-title {
  font-family: 'DM Sans', sans-serif;
  font-size: 12px;
  font-weight: 600;
  color: #2A9D8F;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  margin: 0 0 4px;
}

.notif-spot {
  margin: 0 0 4px;
}

.notif-spot strong {
  font-family: 'Fraunces', 'Noto Serif SC', Georgia, serif;
  font-size: 16px;
  font-weight: 600;
  color: #1A1614;
}

.notif-distance {
  font-family: 'DM Sans', sans-serif;
  font-size: 12px;
  color: #9A9590;
  margin-left: 8px;
}

.notif-hint {
  font-family: 'DM Sans', sans-serif;
  font-size: 13px;
  color: #5A5550;
  margin: 0;
}

.notif-actions {
  display: flex;
  gap: 8px;
  width: 100%;
}

.notif-btn {
  flex: 1;
  font-family: 'DM Sans', sans-serif;
  font-size: 13px;
  font-weight: 600;
  padding: 10px 16px;
  border-radius: 10px;
  border: 1.5px solid rgba(13, 11, 9, 0.12);
  background: #fff;
  color: #5A5550;
  cursor: pointer;
  transition: all 0.2s;
}

.notif-btn:hover {
  border-color: rgba(13, 11, 9, 0.2);
}

.notif-btn.primary {
  background: #2A9D8F;
  border-color: #2A9D8F;
  color: #fff;
}

.notif-btn.primary:hover {
  background: #238B7E;
}

.notif-close {
  position: absolute;
  top: 12px;
  right: 12px;
  background: none;
  border: none;
  color: #9A9590;
  cursor: pointer;
  padding: 4px;
  border-radius: 6px;
  transition: all 0.2s;
}

.notif-close:hover {
  background: rgba(0, 0, 0, 0.05);
  color: #5A5550;
}

/* Slide up animation */
.slide-up-enter-active,
.slide-up-leave-active {
  transition: all 0.4s cubic-bezier(0.16, 1, 0.3, 1);
}

.slide-up-enter-from {
  opacity: 0;
  transform: translateY(20px) scale(0.95);
}

.slide-up-leave-to {
  opacity: 0;
  transform: translateY(-10px) scale(0.98);
}

@media (max-width: 640px) {
  .location-notification {
    left: 16px;
    right: 16px;
    bottom: 16px;
    max-width: none;
  }
}
</style>
