<template>
  <div class="my-travelogues-page">
    <!-- ═══ 页头 ═══ -->
    <header class="page-head">
      <div class="head-label">
        <span class="label-line" />
        <span class="label-text">My Travelogues</span>
      </div>
      <h1 class="page-title">{{ t('page.myTravelogues') }}</h1>
      <p class="page-desc">管理你的旅行故事</p>
    </header>

    <!-- ═══ 统计概览 ═══ -->
    <div class="stats-overview">
      <div class="stat-card">
        <span class="stat-num">{{ travelogues.length }}</span>
        <span class="stat-label">共发布</span>
      </div>
      <div class="stat-card">
        <span class="stat-num">{{ totalLikes }}</span>
        <span class="stat-label">获赞总数</span>
      </div>
      <div class="stat-card">
        <span class="stat-num">{{ totalViews }}</span>
        <span class="stat-label">总浏览量</span>
      </div>
    </div>

    <!-- ═══ 操作栏 ═══ -->
    <div class="action-bar">
      <div class="tab-group">
        <button
          v-for="tab in tabs"
          :key="tab.value"
          class="tab-btn"
          :class="{ active: activeTab === tab.value }"
          @click="activeTab = tab.value"
        >
          {{ tab.label }}
          <span class="tab-count" v-if="getTabCount(tab.value) > 0">{{ getTabCount(tab.value) }}</span>
        </button>
      </div>
      <button class="write-btn" @click="router.push('/travelogues/create')">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
          <line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/>
        </svg>
        写游记
      </button>
    </div>

    <!-- ═══ 游记列表 ═══ -->
    <div class="tlog-list" v-loading="loading">
      <div
        v-for="item in filteredTravelogues"
        :key="item.id"
        class="tlog-item"
      >
        <div class="item-main" @click="router.push(`/travelogues/${item.id}`)">
          <div class="item-cover" v-if="parseImages(item.images).length">
            <img :src="parseImages(item.images)[0]" alt="封面" />
          </div>
          <div class="item-cover placeholder" v-else>
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
              <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/>
            </svg>
          </div>
          <div class="item-info">
            <div class="item-header">
              <h3 class="item-title">{{ item.title || '无标题' }}</h3>
              <span class="item-status" :class="item.status.toLowerCase()">
                {{ getStatusLabel(item.status) }}
              </span>
            </div>
            <p class="item-preview">{{ getPreview(item.content) }}</p>
            <div class="item-meta">
              <span class="meta-style" v-if="item.style">{{ item.style }}</span>
              <span class="meta-ai" v-if="item.isAiGenerated">AI 生成</span>
              <span class="meta-time">{{ formatDate(item.updatedAt || item.createdAt) }}</span>
              <span class="meta-views">{{ item.views }} 次阅读</span>
            </div>
          </div>
        </div>
        <div class="item-actions">
          <button
            v-if="item.status === 'DRAFT' || item.status === 'REJECTED'"
            class="action-btn submit"
            @click="handleSubmit(item)"
            :disabled="submitting === item.id"
          >
            {{ submitting === item.id ? '提交中...' : '提交审核' }}
          </button>
          <button
            v-if="item.status === 'DRAFT' || item.status === 'REJECTED'"
            class="action-btn edit"
            @click="router.push(`/travelogues/edit/${item.id}`)"
          >
            编辑
          </button>
          <button
            class="action-btn delete"
            @click="handleDelete(item)"
          >
            删除
          </button>
        </div>
      </div>

      <!-- 空状态 -->
      <div v-if="!loading && filteredTravelogues.length === 0" class="empty-state">
        <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1" stroke-linecap="round">
          <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/>
        </svg>
        <h3>{{ activeTab === 'ALL' ? '暂无游记' : `暂无${getStatusLabel(activeTab)}的游记` }}</h3>
        <p>开始记录你的旅行故事吧</p>
        <button class="write-btn" @click="router.push('/travelogues/create')">写游记</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { getMyTravelogues, submitForReview, deleteTravelogue } from '@tourist/api/travelogue'
import { ElMessage, ElMessageBox } from 'element-plus'
const { t } = useI18n()

const router = useRouter()
const route = useRoute()
const travelogues = ref([])
const loading = ref(false)
const activeTab = ref(route.query.tab || 'ALL')
const submitting = ref(null)

const tabs = [
  { value: 'ALL', label: '全部' },
  { value: 'DRAFT', label: '草稿' },
  { value: 'PENDING', label: '待审核' },
  { value: 'PUBLISHED', label: '已发布' },
  { value: 'REJECTED', label: '已拒绝' }
]

const filteredTravelogues = computed(() => {
  if (activeTab.value === 'ALL') return travelogues.value
  return travelogues.value.filter(t => t.status === activeTab.value)
})

const totalLikes = computed(() => {
  return travelogues.value.reduce((sum, t) => sum + (t.likesCount || 0), 0)
})

const totalViews = computed(() => {
  return travelogues.value.reduce((sum, t) => sum + (t.views || 0), 0)
})

function getTabCount(status) {
  if (status === 'ALL') return travelogues.value.length
  return travelogues.value.filter(t => t.status === status).length
}

function getStatusLabel(status) {
  const map = {
    'DRAFT': '草稿',
    'PENDING': '待审核',
    'PUBLISHED': '已发布',
    'REJECTED': '已拒绝',
    'ALL': '全部'
  }
  return map[status] || status
}

function getPreview(content) {
  if (!content) return '暂无内容预览...'
  const text = content.replace(/<[^>]*>/g, '').replace(/\s+/g, ' ').trim()
  return text.length > 100 ? text.substring(0, 100) + '...' : text
}

function formatDate(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const now = new Date()
  const diff = now - d
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  if (diff < 604800000) return Math.floor(diff / 86400000) + '天前'
  return d.toLocaleDateString()
}

function parseImages(images) {
  if (!images) return []
  if (Array.isArray(images)) return images
  try {
    const parsed = JSON.parse(images)
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return []
  }
}

async function fetchTravelogues() {
  loading.value = true
  try {
    const res = await getMyTravelogues()
    travelogues.value = res.data || []
  } catch (e) {
    ElMessage.error('加载游记失败')
  } finally {
    loading.value = false
  }
}

async function handleSubmit(item) {
  try {
    await ElMessageBox.confirm(
      '确定要提交审核吗？审核通过后将在游记广场公开展示。',
      '提交审核',
      { confirmButtonText: '确定提交', cancelButtonText: '取消' }
    )
    submitting.value = item.id
    await submitForReview(item.id)
    ElMessage.success('已提交审核，请等待管理员审核')
    // 提交后自动切换到"待审核"标签，让用户立刻看到结果
    activeTab.value = 'PENDING'
    await fetchTravelogues()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('提交失败，请重试')
    }
  } finally {
    submitting.value = null
  }
}

async function handleDelete(item) {
  try {
    await ElMessageBox.confirm(
      '确定要删除这篇游记吗？删除后不可恢复。',
      '删除游记',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' }
    )
    await deleteTravelogue(item.id)
    ElMessage.success('删除成功')
    await fetchTravelogues()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('删除失败，请重试')
    }
  }
}

onMounted(() => {
  fetchTravelogues()
})
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Fraunces:ital,opsz,wght@0,9..144,300;0,9..144,500;0,9..144,700;1,9..144,400&family=DM+Sans:wght@300;400;500;600&family=Noto+Serif+SC:wght@400;600;700&display=swap');

/* ═══════════════════════════════════════════════════ */
/* 变量 */
/* ═══════════════════════════════════════════════════ */
.my-travelogues-page {
  --c-bg: #F7F5F2;
  --c-surface: #FFFFFF;
  --c-text: #1A1614;
  --c-text2: #5A5550;
  --c-text3: #9A9590;
  --c-accent: #D4856A;
  --c-accent2: #E8A87C;
  --c-green: #5A8F6A;
  --c-border: rgba(13, 11, 9, 0.06);

  --font-display: 'Fraunces', 'Noto Serif SC', Georgia, serif;
  --font-body: 'DM Sans', 'Noto Serif SC', -apple-system, sans-serif;

  /* 与全站主流列表页（Profile / FavoriteList / SearchResult）保持一致，
     不再比顶部导航（1400px）窄一大截，避免两侧留白过多 */
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px 80px;
}

/* ═══════════════════════════════════════════════════ */
/* 页头 */
/* ═══════════════════════════════════════════════════ */
.page-head {
  margin-bottom: 40px;
  padding-top: 36px;
}

.head-label {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.label-line {
  width: 28px;
  height: 2px;
  background: var(--c-accent);
  border-radius: 1px;
}

.label-text {
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.18em;
  color: var(--c-accent);
}

.page-title {
  font-family: var(--font-display);
  font-size: clamp(26px, 4vw, 36px);
  font-weight: 500;
  color: var(--c-text);
  margin-bottom: 6px;
  line-height: 1.2;
}

.page-desc {
  font-family: var(--font-body);
  font-size: 15px;
  font-weight: 300;
  color: var(--c-text3);
}

/* ═══════════════════════════════════════════════════ */
/* 统计概览 */
/* ═══════════════════════════════════════════════════ */
.stats-overview {
  display: flex;
  gap: 16px;
  margin-bottom: 32px;
}

.stat-card {
  flex: 1;
  background: var(--c-surface);
  border: 1px solid var(--c-border);
  border-radius: 16px;
  padding: 20px;
  text-align: center;
}

.stat-num {
  display: block;
  font-family: var(--font-display);
  font-size: 28px;
  font-weight: 600;
  color: var(--c-text);
  margin-bottom: 4px;
}

.stat-label {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text3);
}

/* ═══════════════════════════════════════════════════ */
/* 操作栏 */
/* ═══════════════════════════════════════════════════ */
.action-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 32px;
}

.tab-group {
  display: flex;
  gap: 4px;
  background: var(--c-surface);
  padding: 4px;
  border-radius: 12px;
  border: 1px solid var(--c-border);
}

.tab-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 500;
  color: var(--c-text3);
  background: none;
  border: none;
  padding: 8px 14px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.tab-btn:hover {
  color: var(--c-text);
  background: rgba(13, 11, 9, 0.04);
}

.tab-btn.active {
  color: var(--c-text);
  background: rgba(13, 11, 9, 0.06);
}

.tab-count {
  font-size: 11px;
  font-weight: 600;
  background: rgba(13, 11, 9, 0.08);
  padding: 1px 6px;
  border-radius: 100px;
}

.write-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: #fff;
  background: var(--c-text);
  border: none;
  padding: 10px 20px;
  border-radius: 100px;
  cursor: pointer;
  transition: all 0.25s;
  white-space: nowrap;
}

.write-btn:hover {
  background: #2a2520;
  transform: translateY(-1px);
  box-shadow: 0 4px 16px rgba(26, 22, 20, 0.2);
}

/* ═══════════════════════════════════════════════════ */
/* 游记列表 */
/* ═══════════════════════════════════════════════════ */
.tlog-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.tlog-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  background: var(--c-surface);
  border: 1px solid var(--c-border);
  border-radius: 16px;
  padding: 20px;
  transition: all 0.25s;
}

.tlog-item:hover {
  border-color: rgba(212, 133, 106, 0.15);
  box-shadow: 0 4px 20px rgba(13, 11, 9, 0.06);
}

.item-main {
  display: flex;
  gap: 20px;
  flex: 1;
  min-width: 0;
  cursor: pointer;
}

.item-cover {
  width: 100px;
  height: 75px;
  border-radius: 12px;
  overflow: hidden;
  flex-shrink: 0;
}

.item-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.item-cover.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #f0ece8, #e8e2dc);
  color: var(--c-text3);
}

.item-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.item-header {
  display: flex;
  align-items: center;
  gap: 12px;
}

.item-title {
  font-family: var(--font-display);
  font-size: 17px;
  font-weight: 500;
  color: var(--c-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.item-status {
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 600;
  padding: 3px 10px;
  border-radius: 100px;
  white-space: nowrap;
}

.item-status.draft {
  color: var(--c-text3);
  background: rgba(13, 11, 9, 0.06);
}

.item-status.pending {
  color: #b8860b;
  background: rgba(184, 134, 11, 0.1);
}

.item-status.published {
  color: var(--c-green);
  background: rgba(90, 143, 106, 0.1);
}

.item-status.rejected {
  color: #c8503c;
  background: rgba(200, 80, 60, 0.1);
}

.item-preview {
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text3);
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.item-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
}

.meta-style {
  color: var(--c-accent);
  font-weight: 500;
}

.meta-ai {
  color: var(--c-green);
  font-weight: 500;
}

/* ═══════════════════════════════════════════════════ */
/* 操作按钮 */
/* ═══════════════════════════════════════════════════ */
.item-actions {
  display: flex;
  gap: 10px;
  flex-shrink: 0;
}

.action-btn {
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 500;
  padding: 8px 16px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.action-btn.submit {
  background: var(--c-text);
  color: #fff;
  border: none;
}

.action-btn.submit:hover:not(:disabled) {
  background: #2a2520;
}

.action-btn.edit {
  background: none;
  color: var(--c-text2);
  border: 1px solid var(--c-border);
}

.action-btn.edit:hover {
  border-color: rgba(13, 11, 9, 0.2);
  color: var(--c-text);
}

.action-btn.delete {
  background: none;
  color: var(--c-text3);
  border: none;
}

.action-btn.delete:hover {
  color: #c8503c;
}

.action-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* ═══════════════════════════════════════════════════ */
/* 空状态 */
/* ═══════════════════════════════════════════════════ */
.empty-state {
  text-align: center;
  padding: 80px 20px;
  color: var(--c-text3);
}

.empty-state svg {
  opacity: 0.25;
  margin-bottom: 20px;
}

.empty-state h3 {
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 500;
  color: var(--c-text);
  margin-bottom: 8px;
}

.empty-state p {
  font-family: var(--font-body);
  font-size: 14px;
  margin-bottom: 24px;
}

/* ═══════════════════════════════════════════════════ */
/* 响应式 */
/* ═══════════════════════════════════════════════════ */
@media (max-width: 640px) {
  .my-travelogues-page {
    padding: 0 20px 60px;
  }

  .page-head {
    padding-top: 24px;
    margin-bottom: 28px;
  }

  .stats-overview {
    gap: 10px;
  }

  .stat-card {
    padding: 14px 10px;
  }

  .stat-num {
    font-size: 22px;
  }

  .action-bar {
    flex-direction: column;
    align-items: stretch;
  }

  .tab-group {
    overflow-x: auto;
    -webkit-overflow-scrolling: touch;
  }

  .tlog-item {
    flex-direction: column;
    align-items: stretch;
    padding: 16px;
  }

  .item-main {
    flex-direction: column;
    gap: 12px;
  }

  .item-cover {
    width: 100%;
    height: 140px;
  }

  .item-actions {
    justify-content: flex-end;
    padding-top: 8px;
    border-top: 1px solid var(--c-border);
  }
}
</style>
