<template>
  <div class="dashboard">
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title">仪表盘</h2>
        <span class="page-subtitle">数据概览与快捷入口</span>
      </div>
    </div>

    <!-- 数据看板 -->
    <div class="stat-grid">
      <div class="stat-card" v-for="(stat, idx) in stats" :key="stat.label" :style="{ animationDelay: `${0.1 + idx * 0.06}s` }" @click="router.push(stat.path)">
        <div class="stat-accent" :style="{ background: stat.accent }" />
        <div class="stat-icon" :style="{ background: stat.bg, color: stat.accent }"><span v-html="stat.icon" /></div>
        <div class="stat-info"><span class="stat-num">{{ stat.value }}</span><span class="stat-label">{{ stat.label }}</span></div>
        <button class="stat-detail" @click.stop="router.push(stat.path)">详情</button>
      </div>
    </div>

    <!-- 图表化数据 -->
    <div class="charts-row">
      <div class="section-block chart-card">
        <h3 class="section-title">近 7 天趋势</h3>
        <div class="bar-chart">
          <template v-if="!trendEmpty">
            <div v-for="point in trend" :key="point.day" class="bar-group">
              <div class="bars">
                <div class="bar user" :style="{ height: barHeight(point.users) }" :title="`新增用户 ${point.users}`" />
                <div class="bar trip" :style="{ height: barHeight(point.trips) }" :title="`新建行程 ${point.trips}`" />
              </div>
              <span class="bar-label">{{ point.day }}</span>
            </div>
          </template>
          <div v-else class="empty-state">近 7 天暂无新增用户或行程</div>
        </div>
        <div class="chart-legend">
          <span><i class="legend-dot user" /> 新增用户</span>
          <span><i class="legend-dot trip" /> 新建行程</span>
        </div>
      </div>

      <div class="section-block chart-card">
        <h3 class="section-title">留存与转化</h3>
        <div class="metric-block">
          <div class="metric-head"><span :title="retention.note">新用户 7 日活跃率（估算）</span><strong>{{ retention.rate }}%</strong></div>
          <div class="metric-bar"><div :style="{ width: retention.rate + '%' }" /></div>
          <small>{{ retention.activeNewUsers }} / {{ retention.newUsers }} 人 · {{ retention.note }}</small>
        </div>
        <div class="metric-block">
          <div class="metric-head"><span title="有收藏记录的用户中，同时创建过行程的比例（估算）">收藏→行程转化（估算）</span><strong>{{ conversion.rate }}%</strong></div>
          <div class="metric-bar conversion"><div :style="{ width: conversion.rate + '%' }" /></div>
          <small>{{ conversion.convertedUsers }} / {{ conversion.favoriteUsers }} 位收藏用户创建过行程</small>
        </div>
      </div>

      <div class="section-block chart-card">
        <h3 class="section-title">AI 调用量</h3>
        <div class="ai-metrics">
          <div><span>今日</span><strong>{{ aiStats.today || 0 }}</strong></div>
          <div><span>累计</span><strong>{{ aiStats.total || 0 }}</strong></div>
        </div>
        <div class="ai-daily">
          <div v-for="d in aiStats.daily || []" :key="d.day" class="ai-daily-row">
            <span>{{ d.day }}</span>
            <div class="metric-bar"><div :style="{ width: aiBarWidth(d.count) }" /></div>
            <strong>{{ d.count }}</strong>
          </div>
          <div v-if="!(aiStats.daily || []).length" class="empty-state">近 7 天无调用记录{{ aiStats.total ? `（累计 ${aiStats.total} 次）` : '' }}</div>
        </div>
      </div>
    </div>

    <!-- 快捷操作 -->
    <div class="section-block">
      <h3 class="section-title">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M13 2L3 14h9l-1 8 10-12h-9l1-8z"/></svg>
        快捷操作
      </h3>
      <div class="quick-grid">
        <button class="quick-card" v-for="(q, idx) in quickLinks" :key="q.label" :style="{ animationDelay: `${0.35 + idx * 0.06}s` }" @click="router.push(q.path)">
          <span class="quick-icon">{{ q.icon }}</span><span class="quick-label">{{ q.label }}</span>
        </button>
      </div>
    </div>

    <div class="content-row">
      <!-- 待办与预警 -->
      <div class="section-block todo-block">
        <h3 class="section-title">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>
          待办与预警
        </h3>
        <div class="todo-list">
          <div v-for="item in todoItems" :key="item.id" class="todo-item" :class="item.type">
            <div class="todo-dot" />
            <div class="todo-content"><span class="todo-text">{{ item.text }}</span><span class="todo-time">{{ item.time }}</span></div>
            <button class="todo-action" @click="router.push(item.path)">处理</button>
          </div>
          <div v-if="!todoItems.length" class="empty-state">暂无待办事项</div>
        </div>
      </div>

      <!-- 最新动态 -->
      <div class="section-block activity-block">
        <h3 class="section-title">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>
          最新动态
        </h3>
        <div class="timeline">
          <div v-for="(log, idx) in activityLogs" :key="idx" class="timeline-item" @click="router.push(log.path)">
            <div class="timeline-dot" :style="{ background: log.color }" />
            <div class="timeline-content"><span class="timeline-text">{{ log.text }}</span><span class="timeline-time">{{ log.time }}</span></div>
          </div>
          <div v-if="!activityLogs.length" class="empty-state">暂无动态记录</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getAdminStats } from '@tourist/api/stats'

const router = useRouter()

const stats = ref([
  { label: '景点总数', value: 0, icon: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/></svg>', bg: 'rgba(42,157,143,0.08)', accent: '#2A9D8F', path: '/spots' },
  { label: '美食总数', value: 0, icon: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M18 8h1a4 4 0 0 1 0 8h-1"/><path d="M2 8h16v9a4 4 0 0 1-4 4H6a4 4 0 0 1-4-4V8z"/><line x1="6" y1="1" x2="6" y2="4"/><line x1="10" y1="1" x2="10" y2="4"/><line x1="14" y1="1" x2="14" y2="4"/></svg>', bg: 'rgba(200,85,61,0.08)', accent: '#C8553D', path: '/foods' },
  { label: '文化总数', value: 0, icon: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z"/><path d="M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z"/></svg>', bg: 'rgba(123,104,238,0.08)', accent: '#7B68EE', path: '/cultures' },
  { label: '评价总数', value: 0, icon: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>', bg: 'rgba(242,143,59,0.08)', accent: '#F28F3B', path: '/reviews' },
  { label: '游记总数', value: 0, icon: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/></svg>', bg: 'rgba(69,123,157,0.08)', accent: '#457B9D', path: '/travelogues' },
  { label: '用户总数', value: 0, icon: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>', bg: 'rgba(184,134,11,0.08)', accent: '#B8860B', path: '/users' }
])

const quickLinks = [
  { icon: '🏔️', label: '景点管理', path: '/spots' },
  { icon: '🍜', label: '美食管理', path: '/foods' },
  { icon: '🎭', label: '文化管理', path: '/cultures' },
  { icon: '⭐', label: '评价管理', path: '/reviews' },
  { icon: '📝', label: '游记审核', path: '/travelogues' },
  { icon: '👤', label: '用户管理', path: '/users' },
  { icon: '🔔', label: '通知管理', path: '/notifications' },
  { icon: '💬', label: '评论审核', path: '/comments' },
  { icon: '📚', label: '知识库', path: '/rag' }
]

const todoItems = ref([])
const activityLogs = ref([])
const trend = ref([])
const retention = ref({ rate: 0, activeNewUsers: 0, newUsers: 0, note: '' })
const conversion = ref({ rate: 0, convertedUsers: 0, favoriteUsers: 0 })
const aiStats = ref({ today: 0, total: 0, daily: [] })

const maxTrend = computed(() => Math.max(1, ...trend.value.flatMap(p => [p.users || 0, p.trips || 0])))
const maxAiDaily = computed(() => Math.max(1, ...(aiStats.value.daily || []).map(d => Number(d.count) || 0)))
const trendEmpty = computed(() => !trend.value.length || trend.value.every(p => !p.users && !p.trips))

const barHeight = (value) => `${Math.max(3, (Number(value) || 0) / maxTrend.value * 100)}%`
const aiBarWidth = (value) => `${Math.max(3, (Number(value) || 0) / maxAiDaily.value * 100)}%`

const ACTIVITY_PATHS = { review: '/reviews', travelogue: '/travelogues', user: '/users' }
const ACTIVITY_COLORS = { review: '#F28F3B', travelogue: '#C8553D', user: '#B8860B' }

function formatRelative(ts) {
  const minutes = Math.floor((Date.now() - Number(ts)) / 60000)
  if (minutes < 1) return '刚刚'
  if (minutes < 60) return `${minutes} 分钟前`
  const hours = Math.floor(minutes / 60)
  if (hours < 24) return `${hours} 小时前`
  const days = Math.floor(hours / 24)
  if (days < 30) return `${days} 天前`
  return new Date(Number(ts)).toLocaleDateString('zh-CN')
}

onMounted(async () => {
  try {
    // 看板所有数据来自单一聚合接口，替换原先 6 个分散请求
    const res = await getAdminStats()
    const data = res.data || {}
    const values = [data.spotCount, data.foodCount, data.cultureCount, data.reviewCount, data.travelogueCount, data.userCount]
    values.forEach((value, idx) => { stats.value[idx].value = value || 0 })

    trend.value = data.trend || []
    retention.value = data.retention || retention.value
    conversion.value = data.conversion || conversion.value
    aiStats.value = data.ai || aiStats.value

    const todos = [
      { key: 'pendingReviewCount', text: '条评价待审核', path: '/reviews', type: 'warning' },
      { key: 'pendingTravelogueCount', text: '篇游记待审核', path: '/travelogues', type: 'warning' },
      { key: 'pendingCommentCount', text: '条评论待审核', path: '/comments', type: 'warning' }
    ]
    todoItems.value = todos
      .filter(item => (data[item.key] || 0) > 0)
      .map((item, idx) => ({
        id: idx + 1,
        text: `${data[item.key]} ${item.text}`,
        time: '请及时处理',
        type: item.type,
        path: item.path
      }))

    activityLogs.value = (data.recentActivities || []).map(item => ({
      text: `${item.label} · ${item.subject || '—'}`,
      time: formatRelative(item.timestamp),
      color: ACTIVITY_COLORS[item.type] || '#8A8580',
      path: ACTIVITY_PATHS[item.type] || '/dashboard'
    }))
  } catch (e) { console.error('加载统计数据失败', e) }
})
</script>

<style scoped>
@keyframes revealUp { from { opacity: 0; transform: translateY(20px); } to { opacity: 1; transform: translateY(0); } }
.dashboard { --primary: #C8553D; --accent: #F28F3B; --font-display: 'DM Serif Display', 'Noto Serif SC', Georgia, serif; --font-body: 'Crimson Pro', 'Noto Serif SC', Georgia, serif; padding-bottom: 32px; }

.page-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 28px; animation: revealUp 0.6s cubic-bezier(0.16, 1, 0.3, 1) both; }
.page-title { font-family: var(--font-display); font-size: 32px; color: #1A1614; margin: 0 0 6px; position: relative; display: inline-block; }
.page-title::after { content: ''; position: absolute; bottom: -4px; left: 0; width: 48px; height: 3px; border-radius: 2px; background: linear-gradient(90deg, var(--primary), var(--accent)); }
.page-subtitle { display: block; font-family: var(--font-body); font-size: 15px; color: #8A8580; margin-top: 10px; }

.stat-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 16px; margin-bottom: 28px; }
.stat-card { background: #fff; border-radius: 14px; padding: 20px; display: flex; align-items: center; gap: 14px; border: 1px solid rgba(0,0,0,0.04); position: relative; overflow: hidden; cursor: pointer; transition: transform 0.35s cubic-bezier(0.16, 1, 0.3, 1), box-shadow 0.35s; animation: revealUp 0.6s cubic-bezier(0.16, 1, 0.3, 1) both; }
.stat-accent { position: absolute; left: 0; top: 0; bottom: 0; width: 4px; border-radius: 0 4px 4px 0; opacity: 0.7; transition: opacity 0.3s; }
.stat-card:hover { transform: translateY(-4px); box-shadow: 0 12px 32px rgba(0,0,0,0.07); }
.stat-card:hover .stat-accent { opacity: 1; }
.stat-icon { width: 46px; height: 46px; border-radius: 12px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; transition: transform 0.3s cubic-bezier(0.34, 1.56, 0.64, 1); }
.stat-card:hover .stat-icon { transform: scale(1.08); }
.stat-num { display: block; font-family: var(--font-display); font-size: 26px; color: #1A1614; line-height: 1; }
.stat-label { font-family: var(--font-body); font-size: 13px; color: #8A8580; }
.stat-detail { position: absolute; right: 16px; bottom: 16px; font-family: var(--font-body); font-size: 12px; color: var(--primary); background: none; border: none; cursor: pointer; opacity: 0; transform: translateX(-8px); transition: all 0.3s; }
.stat-card:hover .stat-detail { opacity: 0.8; transform: translateX(0); }

.section-block { background: #fff; border-radius: 16px; padding: 24px; border: 1px solid rgba(0,0,0,0.04); margin-bottom: 24px; animation: revealUp 0.6s cubic-bezier(0.16, 1, 0.3, 1) 0.2s both; }
.section-title { font-family: var(--font-display); font-size: 18px; color: #1A1614; margin: 0 0 20px; display: flex; align-items: center; gap: 10px; }
.section-title svg { color: var(--primary); }
.quick-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(130px, 1fr)); gap: 16px; }
.quick-card { background: #F8F7F5; border: 1px solid rgba(0,0,0,0.04); border-radius: 14px; padding: 20px 12px; display: flex; flex-direction: column; align-items: center; gap: 10px; cursor: pointer; transition: all 0.3s cubic-bezier(0.16, 1, 0.3, 1); animation: revealUp 0.6s cubic-bezier(0.16, 1, 0.3, 1) both; }
.quick-card:hover { background: #fff; border-color: rgba(200,85,61,0.15); transform: translateY(-4px); box-shadow: 0 12px 32px rgba(200,85,61,0.08); }
.quick-icon { font-size: 28px; transition: transform 0.3s cubic-bezier(0.34, 1.56, 0.64, 1); }
.quick-card:hover .quick-icon { transform: scale(1.15); }
.quick-label { font-family: var(--font-body); font-size: 13px; color: #4A4540; font-weight: 600; }

.content-row { display: grid; grid-template-columns: 1fr 1fr; gap: 24px; }
.todo-list { display: flex; flex-direction: column; gap: 12px; }
.todo-item { display: flex; align-items: center; gap: 12px; padding: 12px; border-radius: 10px; background: #F8F7F5; transition: background 0.2s; }
.todo-item:hover { background: #F0EFED; }
.todo-item.warning .todo-dot { background: #F28F3B; }
.todo-item.error .todo-dot { background: #E63946; }
.todo-item.info .todo-dot { background: #457B9D; }
.todo-dot { width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; }
.todo-text { display: block; font-family: var(--font-body); font-size: 14px; color: #1A1614; margin-bottom: 2px; }
.todo-time { font-family: var(--font-body); font-size: 12px; color: #8A8580; }
.todo-action { font-family: var(--font-body); font-size: 12px; font-weight: 600; color: var(--primary); background: rgba(200,85,61,0.08); border: none; padding: 6px 14px; border-radius: 6px; cursor: pointer; transition: all 0.2s; flex-shrink: 0; }
.todo-action:hover { background: var(--primary); color: #fff; }

.timeline { display: flex; flex-direction: column; gap: 16px; max-height: 360px; overflow-y: auto; padding-right: 8px; }
.timeline::-webkit-scrollbar { width: 4px; }
.timeline::-webkit-scrollbar-thumb { background: rgba(0,0,0,0.1); border-radius: 2px; }
.timeline-item { display: flex; gap: 12px; cursor: pointer; padding: 8px; border-radius: 8px; transition: background 0.2s; }
.timeline-item:hover { background: #F8F7F5; }
.timeline-dot { width: 10px; height: 10px; border-radius: 50%; flex-shrink: 0; margin-top: 4px; }
.timeline-text { display: block; font-family: var(--font-body); font-size: 14px; color: #1A1614; margin-bottom: 2px; }
.timeline-time { font-family: var(--font-body); font-size: 12px; color: #8A8580; }
.empty-state { text-align: center; padding: 32px; font-family: var(--font-body); font-size: 14px; color: #8A8580; }

.charts-row { display: grid; grid-template-columns: 1.4fr 1fr 1fr; gap: 20px; }
.chart-card { margin-bottom: 24px; }
.bar-chart { display: flex; align-items: flex-end; gap: 10px; height: 150px; padding-top: 10px; }
.bar-group { flex: 1; display: flex; flex-direction: column; align-items: center; gap: 6px; height: 100%; }
.bars { flex: 1; width: 100%; display: flex; align-items: flex-end; justify-content: center; gap: 4px; }
.bar { width: 16px; min-height: 3px; border-radius: 4px 4px 0 0; transition: height .5s; }
.bar.user { background: #2A9D8F; }
.bar.trip { background: #C8553D; }
.bar-label { font-family: var(--font-body); font-size: 11px; color: #8A8580; }
.chart-legend { display: flex; gap: 16px; margin-top: 12px; font-size: 12px; color: #5A5550; }
.legend-dot { display: inline-block; width: 8px; height: 8px; border-radius: 50%; margin-right: 5px; }
.legend-dot.user { background: #2A9D8F; }
.legend-dot.trip { background: #C8553D; }
.metric-block { margin-bottom: 18px; }
.metric-head { display: flex; justify-content: space-between; font-size: 13px; color: #5A5550; margin-bottom: 8px; }
.metric-head strong { color: #1A1614; font-size: 16px; }
.metric-bar { height: 8px; background: #F0EFED; border-radius: 8px; overflow: hidden; }
.metric-bar > div { height: 100%; background: #2A9D8F; border-radius: 8px; transition: width .5s; }
.metric-bar.conversion > div { background: #7B68EE; }
.metric-block small { display: block; margin-top: 6px; font-size: 11px; color: #9A9590; }
.ai-metrics { display: flex; gap: 24px; margin-bottom: 16px; }
.ai-metrics div { display: flex; flex-direction: column; }
.ai-metrics span { font-size: 12px; color: #9A9590; }
.ai-metrics strong { font-size: 24px; color: #1A1614; }
.ai-daily { display: flex; flex-direction: column; gap: 8px; }
.ai-daily-row { display: grid; grid-template-columns: 42px 1fr 30px; align-items: center; gap: 8px; font-size: 12px; color: #5A5550; }
.ai-daily-row strong { text-align: right; color: #1A1614; }
@media (max-width: 1200px) { .stat-grid { grid-template-columns: repeat(3, 1fr); } .quick-grid { grid-template-columns: repeat(3, 1fr); } .content-row { grid-template-columns: 1fr; } .charts-row { grid-template-columns: 1fr; } }
@media (max-width: 768px) { .stat-grid { grid-template-columns: repeat(2, 1fr); } .quick-grid { grid-template-columns: repeat(3, 1fr); } .page-title { font-size: 24px; } .stat-num { font-size: 22px; } }
</style>
