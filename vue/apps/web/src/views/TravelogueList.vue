<template>
  <div class="travelogue-page">
    <!-- ═══ 页头 ═══ -->
    <header class="page-head">
      <div class="head-label">
        <span class="label-line" />
        <span class="label-text">Travelogues</span>
      </div>
      <h1 class="page-title">{{ t('page.travelogueTitle') }}</h1>
      <p class="page-desc">发现旅途中的精彩故事</p>
      <!-- 风格分类标签 -->
      <div class="style-tabs">
        <button
          v-for="tab in styleTabs"
          :key="tab.value"
          class="style-tab"
          :class="{ active: activeStyle === tab.value }"
          @click="activeStyle = tab.value; pageNum = 1; fetchTravelogues()"
        >
          <span class="tab-icon">{{ tab.icon }}</span>
          {{ tab.label }}
        </button>
      </div>
    </header>

    <!-- ═══ 游记网格 ═══ -->
    <div v-loading="loading" class="tlog-grid" v-if="travelogues.length > 0">
      <TransitionGroup name="card-in" appear>
        <article
          v-for="(item, idx) in travelogues"
          :key="item.id"
          class="tlog-card"
          :class="{ featured: idx === 0 }"
          :style="{ '--ci': idx }"
          @click="router.push(`/travelogues/${item.id}`)"
        >
          <!-- 图片区（第一篇大图） -->
          <div class="card-visual" v-if="parseImages(item.images).length || idx === 0">
            <div class="card-img" :style="getImageStyle(item, idx)">
              <div class="img-overlay" />
            </div>
          </div>

          <div class="card-body">
            <!-- 标签行 -->
            <div class="card-tags">
              <span class="tag-style" v-if="item.style">{{ item.style }}</span>
              <span class="tag-ai" v-if="item.isAiGenerated">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round">
                  <path d="M12 2L2 7l10 5 10-5-10-5z"/>
                </svg>
                AI 生成
              </span>
              <span class="tag-views">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                  <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/>
                </svg>
                {{ item.views }}
              </span>
            </div>

            <h2 class="card-title">{{ item.title || '无标题' }}</h2>

            <p class="card-preview">{{ getPreview(item.content) }}</p>

            <div class="card-footer">
              <span class="card-author">用户 #{{ item.userId }}</span>
              <span class="card-dot">·</span>
              <span class="card-time">{{ formatDate(item.createdAt) }}</span>
              <span class="card-dot">·</span>
              <span class="card-read">{{ estimateRead(item.content) }} 分钟阅读</span>
            </div>
          </div>
        </article>
      </TransitionGroup>
    </div>

    <!-- 空状态 -->
    <div v-if="!loading && travelogues.length === 0" class="empty-state">
      <svg width="56" height="56" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1">
        <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/><polyline points="10 9 9 9 8 9"/>
      </svg>
      <h3>{{ activeStyle ? `暂无${activeStyle}风格的游记` : '暂无游记' }}</h3>
      <p>{{ activeStyle ? '试试其他风格分类' : '还没有人分享旅行故事' }}</p>
    </div>

    <!-- 分页 -->
    <div class="pagination" v-if="total > 12">
      <button
        class="page-btn"
        :disabled="pageNum <= 1"
        @click="pageNum--; fetchTravelogues()"
      >
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
          <polyline points="15 18 9 12 15 6"/>
        </svg>
      </button>
      <span class="page-info">{{ pageNum }} / {{ Math.ceil(total / 12) }}</span>
      <button
        class="page-btn"
        :disabled="pageNum >= Math.ceil(total / 12)"
        @click="pageNum++; fetchTravelogues()"
      >
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
          <polyline points="9 18 15 12 9 6"/>
        </svg>
      </button>
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getPublishedTravelogues } from '@tourist/api/travelogue'
const { t } = useI18n()

const router = useRouter()
const travelogues = ref([])
const total = ref(0)
const pageNum = ref(1)
const loading = ref(false)
const activeStyle = ref('')

const styleTabs = [
  { value: '', label: '全部', icon: '📚' },
  { value: '文艺', label: '文艺', icon: '✍️' },
  { value: '幽默', label: '幽默', icon: '😄' },
  { value: '攻略', label: '攻略', icon: '📋' }
]

// 占位图色板
const gradients = [
  'linear-gradient(135deg, #2a1f1a 0%, #4a3528 100%)',
  'linear-gradient(135deg, #1a2a1f 0%, #284a35 100%)',
  'linear-gradient(135deg, #1a1f2a 0%, #28354a 100%)',
  'linear-gradient(135deg, #2a1a24 0%, #4a2838 100%)',
]

function parseImages(images) {
  if (!images) return []
  if (Array.isArray(images)) return images
  if (typeof images === 'string') {
    try {
      const parsed = JSON.parse(images)
      return Array.isArray(parsed) ? parsed : []
    } catch {
      return []
    }
  }
  return []
}

function getImageStyle(item, idx) {
  const list = parseImages(item.images)
  const url = list[0]
  if (url) {
    return { backgroundImage: `url(${url})` }
  }
  return { background: gradients[idx % gradients.length] }
}

function getPreview(content) {
  if (!content) return '暂无内容预览...'
  // 去除 HTML 标签
  const text = content.replace(/<[^>]*>/g, '').replace(/\s+/g, ' ').trim()
  return text.length > 120 ? text.substring(0, 120) + '...' : text
}

function formatDate(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const months = ['1月', '2月', '3月', '4月', '5月', '6月', '7月', '8月', '9月', '10月', '11月', '12月']
  return `${months[d.getMonth()]} ${d.getDate()}, ${d.getFullYear()}`
}

function estimateRead(content) {
  if (!content) return 1
  const text = content.replace(/<[^>]*>/g, '')
  return Math.max(1, Math.ceil(text.length / 400))
}

async function fetchTravelogues() {
  loading.value = true
  try {
    const params = { pageNum: pageNum.value, pageSize: 12 }
    if (activeStyle.value) {
      params.style = activeStyle.value
    }
    const res = await getPublishedTravelogues(params)
    travelogues.value = res.data?.rows || []
    total.value = res.data?.total || 0
  } catch (e) {
    // 忽略
  } finally {
    loading.value = false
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
.travelogue-page {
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

  --radius: 18px;
  --radius-sm: 12px;
  --radius-pill: 100px;
  
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px 80px;
}

/* ═══════════════════════════════════════════════════ */
/* 页头 */
/* ═══════════════════════════════════════════════════ */
.page-head {
  margin-bottom: 40px;
}

.head-label {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

/* 风格分类标签 */
.style-tabs {
  display: flex;
  gap: 8px;
  margin-top: 24px;
  flex-wrap: wrap;
}

.style-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 500;
  color: var(--c-text3);
  background: var(--c-surface);
  border: 1.5px solid var(--c-border);
  padding: 8px 18px;
  border-radius: 100px;
  cursor: pointer;
  transition: all 0.25s;
}

.style-tab:hover {
  border-color: rgba(212, 133, 106, 0.3);
  color: var(--c-text);
}

.style-tab.active {
  border-color: var(--c-accent);
  color: var(--c-accent);
  background: rgba(212, 133, 106, 0.06);
}

.tab-icon {
  font-size: 16px;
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
  font-size: clamp(30px, 5vw, 42px);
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
/* 游记网格 — 杂志风 */
/* ═══════════════════════════════════════════════════ */
.tlog-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 24px;
}

/* 第一篇跨两列 */
.tlog-card.featured {
  grid-column: 1 / 3;
}

.tlog-card {
  background: var(--c-surface);
  border-radius: var(--radius);
  overflow: hidden;
  border: 1px solid var(--c-border);
  cursor: pointer;
  transition: all 0.4s cubic-bezier(0.16, 1, 0.3, 1);
  animation: cardReveal 0.6s cubic-bezier(0.16, 1, 0.3, 1) both;
  animation-delay: calc(0.1s + var(--ci, 0) * 0.06s);
}

@keyframes cardReveal {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.tlog-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 12px 40px rgba(13, 11, 9, 0.1);
  border-color: rgba(212, 133, 106, 0.15);
}

/* 入场动画 */
.card-in-enter-active {
  transition: all 0.6s cubic-bezier(0.16, 1, 0.3, 1);
  transition-delay: calc(var(--ci, 0) * 60ms);
}
.card-in-enter-from {
  opacity: 0;
  transform: translateY(20px);
}

/* 图片区 */
.card-visual {
  position: relative;
  overflow: hidden;
}

.card-img {
  height: 200px;
  background-size: cover;
  background-position: center;
  background-color: #2a2520;
  transition: transform 0.6s cubic-bezier(0.16, 1, 0.3, 1);
}

.featured .card-img {
  height: 320px;
}

.tlog-card:hover .card-img {
  transform: scale(1.05);
}

.img-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(to top, rgba(26, 22, 20, 0.5) 0%, transparent 60%);
}

/* 内容区 */
.card-body {
  padding: 20px 22px 24px;
}

.card-tags {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.tag-style {
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 600;
  color: var(--c-accent);
  background: rgba(212, 133, 106, 0.1);
  padding: 3px 10px;
  border-radius: var(--radius-pill);
}

.tag-ai {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 600;
  color: var(--c-green);
  background: rgba(90, 143, 106, 0.1);
  padding: 3px 10px;
  border-radius: var(--radius-pill);
}

.tag-views {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
}

.card-title {
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 500;
  color: var(--c-text);
  margin-bottom: 10px;
  line-height: 1.35;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.featured .card-title {
  font-size: 26px;
}

.card-preview {
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text2);
  line-height: 1.7;
  margin-bottom: 14px;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-footer {
  display: flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
}

.card-dot {
  opacity: 0.3;
}

.card-read {
  color: var(--c-accent);
}

/* ═══════════════════════════════════════════════════ */
/* 空状态 */
/* ═══════════════════════════════════════════════════ */
.empty-state {
  text-align: center;
  padding: 100px 20px;
  color: var(--c-text3);
}

.empty-state svg {
  opacity: 0.25;
  margin-bottom: 20px;
}

.empty-state h3 {
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 500;
  color: var(--c-text);
  margin-bottom: 6px;
}

.empty-state p {
  font-family: var(--font-body);
  font-size: 14px;
}

/* ═══════════════════════════════════════════════════ */
/* 分页 */
/* ═══════════════════════════════════════════════════ */
.pagination {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  margin-top: 48px;
}

.page-btn {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  border: 1.5px solid var(--c-border);
  background: var(--c-surface);
  color: var(--c-text);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.25s;
}

.page-btn:hover:not(:disabled) {
  border-color: rgba(212, 133, 106, 0.3);
  color: var(--c-accent);
}

.page-btn:disabled {
  opacity: 0.3;
  cursor: not-allowed;
}

.page-info {
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 500;
  color: var(--c-text2);
  min-width: 60px;
  text-align: center;
}

/* ═══════════════════════════════════════════════════ */
/* 响应式 */
/* ═══════════════════════════════════════════════════ */
@media (max-width: 1024px) {
  .tlog-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .tlog-card.featured {
    grid-column: 1 / 3;
  }
}

@media (max-width: 640px) {
  .tlog-grid {
    grid-template-columns: 1fr;
    gap: 16px;
  }
  .tlog-card.featured {
    grid-column: 1;
  }
  .featured .card-img {
    height: 220px;
  }
  .featured .card-title {
    font-size: 22px;
  }
}
</style>
