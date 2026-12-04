<template>
  <div class="member-center-page">
    <!-- ═══ 页头 ═══ -->
    <header class="page-head">
      <div class="head-top">
        <button class="back-btn" @click="router.push('/profile')">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <polyline points="15 18 9 12 15 6"/>
          </svg>
        </button>
        <div class="head-label">
          <span class="label-line"></span>
          <span class="label-text">MEMBER CENTER</span>
        </div>
      </div>
      <h1 class="page-title">{{ t('page.memberCenter') }}</h1>
    </header>

    <!-- ═══ 会员等级卡片 ═══ -->
    <div class="level-card" v-loading="loading">
      <div class="level-card-bg" :style="{ background: levelGradient }"></div>
      <div class="level-card-content">
        <div class="level-info">
          <div class="level-icon">{{ currentLevel?.icon || '🌱' }}</div>
          <div class="level-text">
            <h2 class="level-name">{{ currentLevel?.levelName || '普通会员' }}</h2>
            <p class="level-desc">{{ currentLevel?.description || '注册即享基础权益' }}</p>
          </div>
        </div>
        <div class="level-progress">
          <div class="progress-info">
            <span class="progress-label">距离{{ nextLevel?.levelName || '最高等级' }}</span>
            <span class="progress-value">{{ memberInfo?.currentPoints || 0 }} / {{ nextLevel?.minPoints || '∞' }}</span>
          </div>
          <div class="progress-bar">
            <div class="progress-fill" :style="{ width: progressPercent + '%' }"></div>
          </div>
          <p class="progress-tip" v-if="nextLevel">
            还需 <strong>{{ memberInfo?.pointsToNextLevel || 0 }}</strong> 积分升级
          </p>
          <p class="progress-tip" v-else>
            恭喜您已达最高等级！
          </p>
        </div>
      </div>
    </div>

    <!-- ═══ 每日签到 ═══ -->
    <div class="section checkin-section">
      <div class="checkin-head">
        <div>
          <h3 class="section-title">{{ t('page.checkin') }}</h3>
          <p class="checkin-desc">连续签到积分递增，断签后重新从第 1 天计算</p>
        </div>
        <button
          class="checkin-btn"
          :disabled="checkinState.checkedInToday || checking"
          @click="handleCheckin"
        >
          {{ checking ? '签到中...' : checkinState.checkedInToday ? '今日已签到' : '签到 +10' }}
        </button>
      </div>
      <div class="streak-row">
        <span>当前连签 <strong>{{ checkinState.streak }}</strong> 天</span>
        <span>最长连签 <strong>{{ checkinState.maxStreak }}</strong> 天</span>
        <span v-if="lastCheckinPoints">本次 +{{ lastCheckinPoints }} 积分</span>
      </div>
    </div>

    <!-- ═══ 等级说明 ═══ -->
    <div class="section">
      <h3 class="section-title">
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <circle cx="12" cy="12" r="10"/><path d="M12 16v-4"/><path d="M12 8h.01"/>
        </svg>
        等级说明
      </h3>
      <div class="levels-grid">
        <div 
          v-for="level in allLevels" 
          :key="level.id" 
          class="level-item"
          :class="{ active: level.id === currentLevel?.id }"
        >
          <div class="level-item-icon" :style="{ background: level.color + '20', color: level.color }">
            {{ level.icon }}
          </div>
          <div class="level-item-info">
            <h4>{{ level.levelName }}</h4>
            <p>{{ level.minPoints }}积分</p>
          </div>
          <div class="level-item-multiplier">
            {{ level.pointMultiplier }}x
          </div>
        </div>
      </div>
    </div>

    <!-- ═══ 等级勋章 ═══ -->
    <div class="section">
      <h3 class="section-title">
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <circle cx="12" cy="8" r="6"/><path d="M8.5 13L7 22l5-3 5 3-1.5-9"/>
        </svg>
        等级勋章
      </h3>
      <div class="badges-grid">
        <div
          v-for="level in allLevels"
          :key="level.id"
          class="badge-item"
          :class="{ unlocked: (memberInfo?.currentPoints || 0) >= level.minPoints, current: level.id === currentLevel?.id }"
        >
          <span class="badge-icon" :style="{ background: level.color + '20', color: level.color }">{{ level.icon }}</span>
          <span class="badge-name">{{ level.levelName }}</span>
          <span class="badge-tag">{{ (memberInfo?.currentPoints || 0) >= level.minPoints ? '已解锁' : level.minPoints + '分解锁' }}</span>
        </div>
      </div>
    </div>

    <!-- ═══ 我的权益 ═══ -->
    <div class="section">
      <h3 class="section-title">
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/>
        </svg>
        我的权益
      </h3>
      <div class="benefits-grid">
        <div v-for="benefit in benefits" :key="benefit.id" class="benefit-card">
          <div class="benefit-icon">{{ benefit.icon || '🎁' }}</div>
          <div class="benefit-info">
            <h4>{{ benefit.benefitName }}</h4>
            <p>{{ benefit.description }}</p>
          </div>
          <div class="benefit-limit">
            <span v-if="benefit.benefitLimit === -1">不限</span>
            <span v-else>{{ benefit.benefitLimit }}{{ benefitUnit(benefit) }}</span>
          </div>
        </div>
      </div>
      <div class="empty-benefits" v-if="benefits.length === 0 && !loading">
        <p>暂无权益信息</p>
      </div>
      <p class="benefit-note">
        等级权益随积分自动升级并即时生效；PDF 导出、去水印等为付费订阅专属权益，需单独开通。
      </p>
    </div>

    <!-- ═══ 积分记录 ═══ -->
    <div class="section">
      <h3 class="section-title">
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/>
        </svg>
        积分记录
      </h3>
      <div class="points-log" v-loading="logLoading">
        <div v-for="log in pointsLog" :key="log.id" class="log-item">
          <div class="log-info">
            <h4>{{ log.description }}</h4>
            <p>{{ formatDate(log.createdAt) }}</p>
          </div>
          <div class="log-points" :class="{ positive: log.points > 0, negative: log.points < 0 }">
            {{ log.points > 0 ? '+' : '' }}{{ log.points }}
          </div>
        </div>
        <div class="empty-log" v-if="pointsLog.length === 0 && !logLoading">
          <p>暂无积分记录</p>
        </div>
      </div>
      <div class="log-pagination" v-if="logTotal > pageSize">
        <el-pagination
          v-model:current-page="currentPage"
          :page-size="pageSize"
          :total="logTotal"
          layout="prev, pager, next"
          @current-change="loadPointsLog"
        />
      </div>
    </div>

    <UpgradeCelebration
      :visible="showCelebration"
      :level="celebrationLevel"
      @close="showCelebration = false"
    />
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getMemberInfo, getMemberLevels, getUserBenefits, getPointsLog } from '@tourist/api/member'
import { getCheckinStatus, checkin as apiCheckin } from '@tourist/api/user'
import UpgradeCelebration from '../components/UpgradeCelebration.vue'
import { ElMessage } from 'element-plus'
const { t } = useI18n()

const router = useRouter()
const loading = ref(false)
const logLoading = ref(false)
const memberInfo = ref(null)
const allLevels = ref([])
const benefits = ref([])
const pointsLog = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const logTotal = ref(0)

const checkinState = ref({ checkedInToday: false, streak: 0, maxStreak: 0 })
const checking = ref(false)
const lastCheckinPoints = ref(0)
const showCelebration = ref(false)
const celebrationLevel = ref(null)

const currentLevel = computed(() => memberInfo.value?.currentLevel)
const nextLevel = computed(() => memberInfo.value?.nextLevel)

const progressPercent = computed(() => {
  if (!memberInfo.value) return 0
  return memberInfo.value.progress || 0
})

const levelGradient = computed(() => {
  const color = currentLevel.value?.color || '#6b7280'
  return `linear-gradient(135deg, ${color}, ${color}88)`
})

function formatDate(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

// AI 权益按每日额度统计，其余按每月；与后端配额校验保持一致
function benefitUnit(benefit) {
  const code = benefit.benefitCode || ''
  return code.startsWith('AI_CHAT') || code.startsWith('AI_TRIP') ? '次/日' : '次/月'
}

async function loadMemberInfo() {
  try {
    const res = await getMemberInfo()
    memberInfo.value = res.data
  } catch (e) {
    console.error('获取会员信息失败', e)
  }
}

async function loadLevels() {
  try {
    const res = await getMemberLevels()
    allLevels.value = res.data || []
  } catch (e) {
    console.error('获取等级列表失败', e)
  }
}

async function loadBenefits() {
  try {
    const res = await getUserBenefits()
    benefits.value = res.data || []
  } catch (e) {
    console.error('获取权益列表失败', e)
  }
}

async function loadPointsLog() {
  logLoading.value = true
  try {
    const res = await getPointsLog({
      pageNum: currentPage.value,
      pageSize: pageSize.value
    })
    pointsLog.value = res.data?.records || []
    logTotal.value = res.data?.total || 0
  } catch (e) {
    console.error('获取积分日志失败', e)
  } finally {
    logLoading.value = false
  }
}

async function loadCheckinStatus() {
  try {
    const res = await getCheckinStatus()
    checkinState.value = res.data || checkinState.value
  } catch (e) {
    console.error('获取签到状态失败', e)
  }
}

async function handleCheckin() {
  if (checking.value || checkinState.value.checkedInToday) return
  checking.value = true
  try {
    const res = await apiCheckin()
    const data = res.data || {}
    if (data.alreadyCheckedIn) {
      ElMessage.info('今天已经签到过啦')
      return
    }
    lastCheckinPoints.value = data.points || 0
    checkinState.value = {
      checkedInToday: true,
      streak: data.streak || 0,
      maxStreak: data.maxStreak || 0
    }
    ElMessage.success(`签到成功，+${data.points || 0} 积分`)
    if (data.levelUp) {
      celebrationLevel.value = data.level || currentLevel.value
      showCelebration.value = true
    }
    await Promise.all([loadMemberInfo(), loadPointsLog()])
  } catch (e) {
    console.error('签到失败', e)
  } finally {
    checking.value = false
  }
}

onMounted(async () => {
  loading.value = true
  try {
    await Promise.all([
      loadMemberInfo(),
      loadLevels(),
      loadBenefits(),
      loadPointsLog(),
      loadCheckinStatus()
    ])
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.member-center-page {
  --primary: #C8553D;
  --primary-light: #E87461;
  --accent: #F28F3B;
  --gold: #D4A853;
  --bg-warm: #FAF6F1;
  --text-dark: #1A1614;
  --text-body: #4A4540;
  --text-muted: #8A8580;
  --font-display: 'DM Serif Display', 'Noto Serif SC', Georgia, serif;
  --font-body: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px 80px;
}

/* ═══ 页头 ═══ */
.page-head {
  margin-bottom: 32px;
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
  color: var(--text-dark);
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
  margin-bottom: 8px;
}

.label-line {
  width: 32px;
  height: 2px;
  background: var(--primary);
  border-radius: 1px;
}

.label-text {
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.15em;
  color: var(--primary);
}

.page-title {
  font-family: var(--font-display);
  font-size: clamp(28px, 4vw, 38px);
  color: var(--text-dark);
}

/* ═══ 会员等级卡片 ═══ */
.level-card {
  border-radius: 20px;
  overflow: hidden;
  margin-bottom: 32px;
  position: relative;
}

.level-card-bg {
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, #1a1614, #2a2520);
}

.level-card-content {
  position: relative;
  z-index: 1;
  padding: 32px;
  color: #fff;
}

.level-info {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 32px;
}

.level-icon {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  background: rgba(255,255,255,0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 40px;
}

.level-name {
  font-family: var(--font-display);
  font-size: 28px;
  margin-bottom: 4px;
}

.level-desc {
  font-family: var(--font-body);
  font-size: 14px;
  opacity: 0.7;
}

.level-progress {
  background: rgba(255,255,255,0.1);
  border-radius: 12px;
  padding: 20px;
}

.progress-info {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
  font-family: var(--font-body);
  font-size: 14px;
}

.progress-value {
  font-weight: 600;
}

.progress-bar {
  height: 8px;
  background: rgba(255,255,255,0.2);
  border-radius: 4px;
  overflow: hidden;
  margin-bottom: 12px;
}

.progress-fill {
  height: 100%;
  background: linear-gradient(90deg, var(--gold), var(--accent));
  border-radius: 4px;
  transition: width 0.5s ease;
}

.progress-tip {
  font-family: var(--font-body);
  font-size: 13px;
  opacity: 0.7;
  text-align: center;
}

.progress-tip strong {
  color: var(--gold);
  font-size: 16px;
}

/* ═══ 通用区块 ═══ */
.section {
  margin-bottom: 32px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-family: var(--font-display);
  font-size: 22px;
  color: var(--text-dark);
  margin-bottom: 20px;
}

.section-title svg {
  color: var(--primary);
}

/* ═══ 每日签到 / 勋章 ═══ */
.checkin-head { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 18px 20px; background: linear-gradient(135deg, #fff7f4, #fff); border: 1px solid rgba(200,85,61,.12); border-radius: 16px; }
.checkin-head .section-title { margin-bottom: 4px; }
.checkin-desc { margin: 0; font-size: 13px; color: #9A9590; }
.checkin-btn { padding: 10px 24px; border: none; border-radius: 100px; background: var(--primary); color: #fff; font-size: 14px; cursor: pointer; white-space: nowrap; }
.checkin-btn:hover:not(:disabled) { background: var(--primary-light); }
.checkin-btn:disabled { background: #E8E2DD; color: #9A9590; cursor: default; }
.streak-row { display: flex; flex-wrap: wrap; gap: 20px; margin-top: 12px; padding: 0 4px; font-size: 13px; color: #5A5550; }
.streak-row strong { color: var(--primary); font-size: 15px; }

.badges-grid { display: grid; grid-template-columns: repeat(5, 1fr); gap: 12px; }
.badge-item { display: flex; flex-direction: column; align-items: center; gap: 6px; padding: 16px 8px; background: #fff; border: 1px solid rgba(0,0,0,.06); border-radius: 16px; opacity: .55; filter: grayscale(.7); transition: all .2s; }
.badge-item.unlocked { opacity: 1; filter: none; }
.badge-item.current { border-color: var(--primary); box-shadow: 0 0 0 2px rgba(200,85,61,.1); }
.badge-icon { display: flex; align-items: center; justify-content: center; width: 52px; height: 52px; border-radius: 50%; font-size: 28px; }
.badge-name { font-size: 13px; font-weight: 600; color: var(--text-dark); }
.badge-tag { font-size: 11px; color: #9A9590; }
@media (max-width: 900px) { .badges-grid { grid-template-columns: repeat(3, 1fr); } }
@media (max-width: 640px) { .badges-grid { grid-template-columns: repeat(2, 1fr); } .checkin-head { flex-direction: column; align-items: flex-start; } }

/* ═══ 等级说明 ═══ */
.levels-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 16px;
}

.level-item {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  text-align: center;
  border: 2px solid transparent;
  transition: all 0.3s;
}

.level-item.active {
  border-color: var(--primary);
  box-shadow: 0 4px 12px rgba(200, 85, 61, 0.15);
}

.level-item-icon {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  margin: 0 auto 12px;
}

.level-item-info h4 {
  font-family: var(--font-display);
  font-size: 16px;
  color: var(--text-dark);
  margin-bottom: 4px;
}

.level-item-info p {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--text-muted);
}

.level-item-multiplier {
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 700;
  color: var(--primary);
  margin-top: 8px;
}

/* ═══ 权益列表 ═══ */
.benefits-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}

.benefit-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 16px;
  transition: all 0.3s;
}

.benefit-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0,0,0,0.08);
}

.benefit-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  background: rgba(200, 85, 61, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  flex-shrink: 0;
}

.benefit-info {
  flex: 1;
}

.benefit-info h4 {
  font-family: var(--font-display);
  font-size: 16px;
  color: var(--text-dark);
  margin-bottom: 4px;
}

.benefit-info p {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--text-muted);
}

.benefit-limit {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--primary);
  font-weight: 600;
  flex-shrink: 0;
}

.empty-benefits,
.empty-log {
  text-align: center;
  padding: 40px;
  background: #fff;
  border-radius: 12px;
}

.empty-benefits p,
.empty-log p {
  font-family: var(--font-body);
  color: var(--text-muted);
}

.benefit-note {
  margin: 12px 2px 0;
  font-family: var(--font-body);
  font-size: 12px;
  line-height: 1.6;
  color: var(--text-muted);
}

/* ═══ 积分记录 ═══ */
.points-log {
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
}

.log-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid rgba(0,0,0,0.04);
}

.log-item:last-child {
  border-bottom: none;
}

.log-info h4 {
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--text-dark);
  margin-bottom: 4px;
}

.log-info p {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--text-muted);
}

.log-points {
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 700;
}

.log-points.positive {
  color: #5A8F6A;
}

.log-points.negative {
  color: #dc3545;
}

.log-pagination {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}

/* ═══ 响应式 ═══ */
@media (max-width: 768px) {
  .member-center-page {
    padding: 0 16px 60px;
  }

  .levels-grid {
    grid-template-columns: repeat(3, 1fr);
  }

  .benefits-grid {
    grid-template-columns: 1fr;
  }

  .level-info {
    flex-direction: column;
    text-align: center;
  }
}

@media (max-width: 480px) {
  .levels-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
