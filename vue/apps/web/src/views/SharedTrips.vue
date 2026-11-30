<template>
  <div class="shared-page">
    <header class="page-head">
      <button class="back-btn" @click="router.push(tripId ? '/trips/share' : '/trips')">← 返回</button>
      <div class="head-label"><span class="label-line" /><span class="label-text">Trip Square</span></div>
      <h1 class="page-title">{{ tripId ? t('page.publicTrip') : t('page.tripSquare') }}</h1>
      <p class="page-desc">{{ tripId ? '来自其他旅行者的公开路线' : '发现可匿名查看、可一键复制的真实行程' }}</p>
    </header>

    <!-- 列表 -->
    <template v-if="!tripId">
      <div v-if="loading" class="loading-state">加载中...</div>
      <div v-else-if="trips.length" class="trip-grid">
        <div v-for="trip in trips" :key="trip.id" class="trip-card">
          <div class="card-cover" @click="router.push(`/trips/share/${trip.id}`)">
            <img v-if="trip.coverImage" :src="trip.coverImage" :alt="trip.title" />
            <div v-else class="cover-placeholder">🗺️</div>
          </div>
          <div class="card-body">
            <h3 @click="router.push(`/trips/share/${trip.id}`)">{{ trip.title }}</h3>
            <p>{{ trip.startDate || '日期未定' }} · {{ trip.days || 0 }} 天</p>
            <div class="card-actions">
              <button @click="router.push(`/trips/share/${trip.id}`)">查看详情</button>
              <button v-if="!isGuest" class="copy-btn" @click="handleCopy(trip.id)">复制行程</button>
            </div>
          </div>
        </div>
      </div>
      <div v-else class="empty-state">还没有公开行程，成为第一个分享者吧</div>
      <div class="pagination" v-if="total > pageSize">
        <el-pagination
          v-model:current-page="pageNum"
          :page-size="pageSize"
          :total="total"
          layout="prev, pager, next"
          @current-change="loadTrips"
        />
      </div>
    </template>

    <!-- 详情 -->
    <template v-else>
      <div v-if="loading" class="loading-state">加载中...</div>
      <template v-else-if="trip">
        <div class="detail-head">
          <div>
            <h2>{{ trip.title }}</h2>
            <p>{{ trip.startDate || '日期未定' }} · {{ trip.days || 0 }} 天 · 预算 ¥{{ trip.budgetTotal || 0 }}</p>
          </div>
          <button v-if="!isGuest" class="copy-btn" @click="handleCopy(trip.id)">复制到我的行程</button>
        </div>
        <div v-for="(day, idx) in plan" :key="idx" class="day-block">
          <h3>第 {{ idx + 1 }} 天</h3>
          <div v-if="day.spots?.length" class="spot-list">
            <div v-for="(spot, si) in day.spots" :key="si" class="spot-item">
              <span class="spot-index">{{ si + 1 }}</span>
              <div>
                <strong>{{ spot.spot_name || spot.name || '未命名景点' }}</strong>
                <small v-if="spot.description || spot.note">{{ spot.description || spot.note }}</small>
              </div>
            </div>
          </div>
          <p v-else class="no-spots">当天暂无景点安排</p>
        </div>
        <p v-if="!plan.length" class="empty-state">该行程暂未公开每日安排</p>
      </template>
      <div v-else class="empty-state">行程不存在或尚未发布</div>
    </template>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getPublishedTrips, getPublishedTrip, copyTrip as apiCopyTrip } from '@tourist/api/trip'
import { useUserStore } from '../stores/user'
import { ElMessage } from 'element-plus'
const { t } = useI18n()

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
// 游客只读：公开行程可看，复制等个人操作不可用
const isGuest = computed(() => !userStore.isLoggedIn)

const tripId = computed(() => route.params.id)
const trips = ref([])
const trip = ref(null)
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(12)
const loading = ref(false)

const plan = computed(() => {
  if (!trip.value?.planData) return []
  try {
    const data = JSON.parse(trip.value.planData)
    return Array.isArray(data) ? data : [data]
  } catch {
    return []
  }
})

async function loadTrips() {
  loading.value = true
  try {
    const res = await getPublishedTrips({ pageNum: pageNum.value, pageSize: pageSize.value })
    trips.value = res.data?.rows || []
    total.value = res.data?.total || 0
  } catch {
    trips.value = []
  } finally {
    loading.value = false
  }
}

async function loadDetail() {
  loading.value = true
  try {
    const res = await getPublishedTrip(tripId.value)
    trip.value = res.data
  } catch {
    trip.value = null
  } finally {
    loading.value = false
  }
}

async function handleCopy(id) {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录后再复制行程')
    router.push('/login')
    return
  }
  try {
    const res = await apiCopyTrip(id)
    ElMessage.success('已复制到我的行程')
    router.push(`/trips/${res.data?.id || id}`)
  } catch {
    // 拦截器已提示
  }
}

watch(tripId, (id) => {
  if (id) loadDetail()
  else loadTrips()
})

onMounted(() => {
  if (tripId.value) loadDetail()
  else loadTrips()
})
</script>

<style scoped>
.shared-page { --primary: #C8553D; max-width: 1100px; margin: 0 auto; padding: 0 24px 80px; font-family: -apple-system, 'Noto Serif SC', Georgia, serif; }
.page-head { padding: 28px 0; }
.back-btn { display: inline-block; margin-bottom: 14px; padding: 6px 14px; border: 1px solid rgba(0,0,0,.1); border-radius: 100px; background: #fff; color: #5A5550; font-size: 13px; cursor: pointer; }
.head-label { display: flex; align-items: center; gap: 10px; margin-bottom: 6px; }
.label-line { width: 28px; height: 2px; background: #F28F3B; }
.label-text { font-size: 12px; font-weight: 600; letter-spacing: .18em; color: #F28F3B; }
.page-title { font-size: 32px; color: #1A1614; margin: 0 0 6px; }
.page-desc { color: #9A9590; font-size: 14px; margin: 0; }

.trip-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 18px; }
.trip-card { background: #fff; border: 1px solid rgba(0,0,0,.05); border-radius: 18px; overflow: hidden; }
.card-cover { height: 170px; overflow: hidden; cursor: pointer; }
.card-cover img { width: 100%; height: 100%; object-fit: cover; }
.cover-placeholder { display: flex; align-items: center; justify-content: center; height: 100%; background: #F2EFEA; font-size: 44px; }
.card-body { padding: 16px; }
.card-body h3 { font-size: 16px; margin: 0 0 6px; cursor: pointer; }
.card-body p { font-size: 13px; color: #9A9590; margin: 0 0 14px; }
.card-actions { display: flex; gap: 8px; }
.card-actions button { flex: 1; padding: 8px; border: 1px solid rgba(0,0,0,.09); border-radius: 100px; background: #fff; font-size: 13px; color: #5A5550; cursor: pointer; }
.copy-btn { padding: 10px 22px; border: none; border-radius: 100px; background: var(--primary); color: #fff; font-size: 13px; cursor: pointer; }
.copy-btn:hover { background: #B54832; }
.card-actions .copy-btn { padding: 8px; flex: 1; }

.detail-head { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 20px; background: #fff; border-radius: 18px; margin-bottom: 20px; }
.detail-head h2 { margin: 0 0 6px; font-size: 24px; }
.detail-head p { margin: 0; color: #9A9590; font-size: 13px; }
.day-block { background: #fff; border-radius: 16px; padding: 18px 20px; margin-bottom: 12px; }
.day-block h3 { margin: 0 0 12px; font-size: 17px; color: var(--primary); }
.spot-list { display: flex; flex-direction: column; gap: 10px; }
.spot-item { display: flex; gap: 12px; align-items: flex-start; }
.spot-index { display: flex; align-items: center; justify-content: center; width: 24px; height: 24px; border-radius: 50%; background: rgba(200,85,61,.1); color: var(--primary); font-size: 12px; font-weight: 700; flex-shrink: 0; }
.spot-item strong { font-size: 14px; }
.spot-item small { display: block; color: #9A9590; font-size: 12px; margin-top: 3px; }
.no-spots { color: #9A9590; font-size: 13px; }
.loading-state, .empty-state { text-align: center; padding: 80px 20px; color: #9A9590; }
.pagination { display: flex; justify-content: center; margin-top: 24px; }
@media (max-width: 900px) { .trip-grid { grid-template-columns: repeat(2, 1fr); } }
@media (max-width: 640px) { .trip-grid { grid-template-columns: 1fr; } .detail-head { flex-direction: column; align-items: flex-start; } }
</style>
