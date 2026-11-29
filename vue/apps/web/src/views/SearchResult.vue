<template>
  <div class="search-result-page">
    <!-- 搜索头部 -->
    <header class="search-header">
      <div class="header-content">
        <button class="back-btn" @click="router.back()">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M19 12H5"/><polyline points="12 19 5 12 12 5"/>
          </svg>
        </button>
        
        <div class="search-input-wrap">
          <svg class="search-icon" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/>
          </svg>
          <input
            v-model="keyword"
            type="text"
            class="search-input"
            placeholder="搜索景点、美食、文化、游记..."
            @keydown.enter="doSearch"
            autofocus
          />
          <button v-if="keyword" class="clear-btn" @click="keyword = ''">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
            </svg>
          </button>
        </div>
        
        <button class="search-btn" @click="doSearch">搜索</button>
      </div>
    </header>

    <!-- 类型过滤标签 -->
    <div class="filter-tabs" v-if="searchResult && searchResult.totalCount > 0">
      <div class="filter-content">
        <button
          v-for="tab in filterTabs"
          :key="tab.value"
          class="filter-tab"
          :class="{ active: activeType === tab.value }"
          @click="switchType(tab.value)"
        >
          {{ tab.label }}
          <span v-if="tab.count > 0" class="tab-count">{{ tab.count }}</span>
        </button>
      </div>
    </div>

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-state">
      <div class="loading-spinner" />
      <p>正在搜索中...</p>
    </div>

    <!-- AI 搜索加载状态 -->
    <div v-if="aiLoading" class="loading-state ai-loading">
      <div class="loading-spinner" />
      <p>AI 正在理解您的需求...</p>
    </div>

    <!-- 搜索结果 -->
    <main v-else-if="searchResult" class="result-content">
      <!-- 结果统计 -->
      <div class="result-stats">
        <span class="stats-text">
          找到 <strong>{{ searchResult.totalCount }}</strong> 个相关结果
        </span>
        <span class="stats-keyword">「{{ searchResult.keyword }}」</span>
        <span v-if="searchResult.aiGenerated" class="ai-badge">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/>
          </svg>
          AI 智能搜索
        </span>
      </div>

      <!-- AI 解读文案 -->
      <div v-if="searchResult.aiExplanation" class="ai-explanation">
        <div class="ai-explanation-icon">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/>
          </svg>
        </div>
        <p>{{ searchResult.aiExplanation }}</p>
      </div>

      <!-- 景点结果 -->
      <section v-if="searchResult.spots?.length" class="result-section">
        <div class="section-header">
          <h3 class="section-title">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/>
            </svg>
            景点
          </h3>
          <span class="section-count">{{ searchResult.spots.length }} 个</span>
        </div>
        <div class="result-grid spots-grid">
          <div
            v-for="spot in searchResult.spots"
            :key="spot.id"
            class="result-card spot-card"
            @click="router.push(`/spots/${spot.id}`)"
          >
            <div class="card-body">
              <h4 class="card-title">{{ spot.name }}</h4>
              <p class="card-location">{{ spot.province }} · {{ spot.city }}</p>
              <div v-if="spot.highlight" class="card-highlight" v-html="safeHighlight(spot.highlight)"></div>
              <div class="card-meta">
                <span class="card-rating">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="currentColor">
                    <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>
                  </svg>
                  {{ spot.rating }}
                </span>
                <span v-if="spot.ticketPrice" class="card-price">¥{{ spot.ticketPrice }}</span>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 美食结果 -->
      <section v-if="searchResult.foods?.length" class="result-section">
        <div class="section-header">
          <h3 class="section-title">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M18 8h1a4 4 0 0 1 0 8h-1"/><path d="M2 8h16v9a4 4 0 0 1-4 4H6a4 4 0 0 1-4-4V8z"/><line x1="6" y1="1" x2="6" y2="4"/><line x1="10" y1="1" x2="10" y2="4"/><line x1="14" y1="1" x2="14" y2="4"/>
            </svg>
            美食
          </h3>
          <span class="section-count">{{ searchResult.foods.length }} 个</span>
        </div>
        <div class="result-grid foods-grid">
          <div
            v-for="food in searchResult.foods"
            :key="food.id"
            class="result-card food-card"
            @click="router.push(`/foods?highlight=${food.id}`)"
          >
            <div class="card-body">
              <h4 class="card-title">{{ food.name }}</h4>
              <p class="card-location">{{ food.city }}</p>
              <div v-if="food.highlight" class="card-highlight" v-html="safeHighlight(food.highlight)"></div>
              <p v-else-if="food.description" class="card-desc">{{ food.description }}</p>
            </div>
          </div>
        </div>
      </section>

      <!-- 文化结果 -->
      <section v-if="searchResult.cultures?.length" class="result-section">
        <div class="section-header">
          <h3 class="section-title">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z"/><path d="M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z"/>
            </svg>
            文化
          </h3>
          <span class="section-count">{{ searchResult.cultures.length }} 个</span>
        </div>
        <div class="result-grid cultures-grid">
          <div
            v-for="culture in searchResult.cultures"
            :key="culture.id"
            class="result-card culture-card"
            @click="router.push(`/cultures?highlight=${culture.id}`)"
          >
            <div class="card-body">
              <span class="card-tag">{{ culture.category }}</span>
              <h4 class="card-title">{{ culture.title }}</h4>
              <div v-if="culture.highlight" class="card-highlight" v-html="safeHighlight(culture.highlight)"></div>
              <p v-else-if="culture.summary" class="card-desc">{{ culture.summary }}</p>
            </div>
          </div>
        </div>
      </section>

      <!-- 游记结果 -->
      <section v-if="searchResult.travelogues?.length" class="result-section">
        <div class="section-header">
          <h3 class="section-title">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M12 20h9"/><path d="M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z"/>
            </svg>
            游记
          </h3>
          <span class="section-count">{{ searchResult.travelogues.length }} 篇</span>
        </div>
        <div class="result-grid travelogues-grid">
          <div
            v-for="travelogue in searchResult.travelogues"
            :key="travelogue.id"
            class="result-card travelogue-card"
            @click="router.push(`/travelogues/${travelogue.id}`)"
          >
            <div class="card-body">
              <h4 class="card-title">{{ travelogue.title }}</h4>
              <span v-if="travelogue.travelStyle" class="card-tag">{{ travelogue.travelStyle }}</span>
              <div v-if="travelogue.highlight" class="card-highlight" v-html="safeHighlight(travelogue.highlight)"></div>
            </div>
          </div>
        </div>
      </section>

      <!-- 分页导航 -->
      <div v-if="searchResult.totalPages > 1" class="pagination">
        <button
          class="page-btn"
          :disabled="searchResult.page <= 1"
          @click="goPage(searchResult.page - 1)"
        >
          上一页
        </button>
        <template v-for="p in paginationRange" :key="p">
          <span v-if="p === '...'" class="page-ellipsis">...</span>
          <button
            v-else
            class="page-btn"
            :class="{ active: p === searchResult.page }"
            @click="goPage(p)"
          >
            {{ p }}
          </button>
        </template>
        <button
          class="page-btn"
          :disabled="searchResult.page >= searchResult.totalPages"
          @click="goPage(searchResult.page + 1)"
        >
          下一页
        </button>
      </div>

      <!-- 无结果 -->
      <div v-if="searchResult.totalCount === 0" class="empty-state">
        <svg width="80" height="80" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1">
          <circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/>
          <line x1="8" y1="8" x2="14" y2="14"/><line x1="14" y1="8" x2="8" y2="14"/>
        </svg>
        <h3>未找到相关结果</h3>
        <p>换个关键词试试？</p>
        <button class="ai-search-btn" @click="doAiSearch" :disabled="aiLoading">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/>
          </svg>
          AI 智能搜索
        </button>
      </div>
    </main>

    <!-- 初始状态 -->
    <div v-else class="initial-state">
      <svg width="100" height="100" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="0.8">
        <circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/>
      </svg>
      <h3>搜索你感兴趣的内容</h3>
      <p>景点、美食、文化、游记，一站搞定</p>
      
      <div class="hot-keywords">
        <p class="hot-title">热门搜索</p>
        <div class="hot-tags">
          <button
            v-for="tag in hotKeywords"
            :key="tag"
            class="hot-tag"
            @click="keyword = tag; doSearch()"
          >
            {{ tag }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { globalSearch, aiSearch } from '@tourist/api/search'
import { ElMessage } from 'element-plus'
import { sanitizeHtml } from '../utils/sanitize'

// ES 高亮片段只允许 <em>，其余一律转义
const safeHighlight = (text) => sanitizeHtml(text || '', 'highlight')

const router = useRouter()
const route = useRoute()

const keyword = ref('')
const searchResult = ref(null)
const loading = ref(false)
const aiLoading = ref(false)
const activeType = ref('')
const currentPage = ref(1)

const hotKeywords = ['故宫', '三亚', '云南美食', '古镇', '亲子游', '海边', '登山', '历史文化']

const filterTabs = computed(() => {
  if (!searchResult.value) return []
  const r = searchResult.value
  return [
    { label: '全部', value: '', count: r.totalCount },
    { label: '景点', value: 'spot', count: r.spots?.length || 0 },
    { label: '美食', value: 'food', count: r.foods?.length || 0 },
    { label: '文化', value: 'culture', count: r.cultures?.length || 0 },
    { label: '游记', value: 'travelogue', count: r.travelogues?.length || 0 }
  ]
})

const paginationRange = computed(() => {
  if (!searchResult.value) return []
  const { page, totalPages } = searchResult.value
  const range = []
  const delta = 2

  for (let i = Math.max(1, page - delta); i <= Math.min(totalPages, page + delta); i++) {
    range.push(i)
  }

  if (range[0] > 1) {
    if (range[0] > 2) range.unshift('...')
    range.unshift(1)
  }
  if (range[range.length - 1] < totalPages) {
    if (range[range.length - 1] < totalPages - 1) range.push('...')
    range.push(totalPages)
  }

  return range
})

function getImageUrl(images) {
  if (!images) return ''
  try {
    const arr = JSON.parse(images)
    return Array.isArray(arr) ? arr[0] : images
  } catch {
    return images
  }
}

async function doSearch() {
  const q = keyword.value.trim()
  if (!q) return

  loading.value = true
  activeType.value = ''
  currentPage.value = 1
  try {
    const res = await globalSearch(q, 1, 10)
    searchResult.value = res.data
  } catch (e) {
    ElMessage.error('搜索失败，请重试')
    console.error(e)
  } finally {
    loading.value = false
  }
}

async function doAiSearch() {
  const q = keyword.value.trim()
  if (!q) return

  aiLoading.value = true
  try {
    const res = await aiSearch(q)
    searchResult.value = res.data
    if (res.data.totalCount === 0) {
      ElMessage.info('AI 也未能找到匹配结果，请尝试其他关键词')
    }
  } catch (e) {
    ElMessage.error('AI 搜索失败，请重试')
    console.error(e)
  } finally {
    aiLoading.value = false
  }
}

async function switchType(type) {
  activeType.value = type
  currentPage.value = 1
  const q = keyword.value.trim()
  if (!q) return

  loading.value = true
  try {
    const res = await globalSearch(q, 1, 10, type)
    searchResult.value = res.data
  } catch (e) {
    ElMessage.error('搜索失败，请重试')
    console.error(e)
  } finally {
    loading.value = false
  }
}

async function goPage(page) {
  const q = keyword.value.trim()
  if (!q) return

  loading.value = true
  currentPage.value = page
  try {
    const res = await globalSearch(q, page, 10, activeType.value)
    searchResult.value = res.data
    window.scrollTo({ top: 0, behavior: 'smooth' })
  } catch (e) {
    ElMessage.error('搜索失败，请重试')
    console.error(e)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  const q = route.query.q
  if (q) {
    keyword.value = q
    doSearch()
  }
})
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Noto+Serif+SC:wght@400;600;700&display=swap');

.search-result-page {
  min-height: 100vh;
  background: #FAF6F1;
  font-family: 'Noto Serif SC', serif;
}

/* 搜索头部 */
.search-header {
  position: sticky;
  top: 0;
  z-index: 100;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
  padding: 16px 24px;
}

.header-content {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  gap: 12px;
}

.back-btn {
  background: none;
  border: none;
  cursor: pointer;
  color: #666;
  padding: 8px;
  border-radius: 8px;
  transition: all 0.2s;
}

.back-btn:hover {
  background: rgba(0, 0, 0, 0.05);
  color: #333;
}

.search-input-wrap {
  flex: 1;
  max-width: 600px;
  position: relative;
  display: flex;
  align-items: center;
}

.search-icon {
  position: absolute;
  left: 16px;
  color: #999;
}

.search-input {
  width: 100%;
  height: 48px;
  padding: 0 40px 0 44px;
  border: 2px solid #E8E0D8;
  border-radius: 24px;
  font-size: 16px;
  font-family: inherit;
  color: #333;
  background: #FAF6F1;
  transition: all 0.3s;
}

.search-input:focus {
  outline: none;
  border-color: #C8553D;
  background: #fff;
  box-shadow: 0 0 0 4px rgba(200, 85, 61, 0.1);
}

.clear-btn {
  position: absolute;
  right: 12px;
  background: none;
  border: none;
  cursor: pointer;
  color: #999;
  padding: 4px;
  border-radius: 50%;
  transition: all 0.2s;
}

.clear-btn:hover {
  background: rgba(0, 0, 0, 0.05);
  color: #666;
}

.search-btn {
  height: 48px;
  padding: 0 24px;
  background: linear-gradient(135deg, #C8553D, #E87461);
  color: #fff;
  border: none;
  border-radius: 24px;
  font-size: 16px;
  font-weight: 500;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.3s;
}

.search-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 16px rgba(200, 85, 61, 0.3);
}

/* 类型过滤标签 */
.filter-tabs {
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
  padding: 0 24px;
}

.filter-content {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  gap: 4px;
  overflow-x: auto;
  padding: 12px 0;
}

.filter-tab {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 18px;
  background: none;
  border: 1.5px solid transparent;
  border-radius: 20px;
  font-size: 14px;
  font-family: inherit;
  color: #666;
  cursor: pointer;
  white-space: nowrap;
  transition: all 0.2s;
}

.filter-tab:hover {
  background: rgba(200, 85, 61, 0.06);
  color: #C8553D;
}

.filter-tab.active {
  background: rgba(200, 85, 61, 0.1);
  border-color: rgba(200, 85, 61, 0.3);
  color: #C8553D;
  font-weight: 500;
}

.tab-count {
  font-size: 12px;
  background: rgba(200, 85, 61, 0.12);
  color: #C8553D;
  padding: 1px 7px;
  border-radius: 10px;
}

/* 加载状态 */
.loading-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 50vh;
  color: #999;
}

.loading-spinner {
  width: 40px;
  height: 40px;
  border: 3px solid #E8E0D8;
  border-top-color: #C8553D;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  margin-bottom: 16px;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.ai-loading p {
  color: #C8553D;
  font-weight: 500;
}

/* 结果内容 */
.result-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px;
}

.result-stats {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 24px;
  font-size: 14px;
  color: #666;
  flex-wrap: wrap;
}

.stats-keyword {
  color: #C8553D;
  font-weight: 500;
}

.ai-badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 12px;
  background: linear-gradient(135deg, rgba(200, 85, 61, 0.1), rgba(242, 143, 59, 0.1));
  border-radius: 12px;
  font-size: 12px;
  color: #C8553D;
  font-weight: 500;
}

/* AI 解读文案 */
.ai-explanation {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 16px 20px;
  background: linear-gradient(135deg, rgba(200, 85, 61, 0.05), rgba(242, 143, 59, 0.05));
  border: 1px solid rgba(200, 85, 61, 0.15);
  border-radius: 12px;
  margin-bottom: 24px;
}

.ai-explanation-icon {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  background: linear-gradient(135deg, #C8553D, #F28F3B);
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
}

.ai-explanation p {
  margin: 0;
  font-size: 14px;
  color: #555;
  line-height: 1.6;
}

/* 结果区块 */
.result-section {
  margin-bottom: 40px;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
  padding-bottom: 12px;
  border-bottom: 2px solid #E8E0D8;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 20px;
  font-weight: 600;
  color: #333;
  margin: 0;
}

.section-title svg {
  color: #C8553D;
}

.section-count {
  font-size: 14px;
  color: #999;
}

/* 结果网格 */
.result-grid {
  display: grid;
  gap: 16px;
}

.spots-grid {
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
}

.foods-grid {
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
}

.cultures-grid {
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
}

.travelogues-grid {
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
}

/* 结果卡片 */
.result-card {
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.3s;
  border: 1px solid rgba(0, 0, 0, 0.06);
}

.result-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.1);
}

.card-body {
  padding: 16px;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  margin: 0 0 8px 0;
  line-height: 1.4;
}

.card-location {
  font-size: 14px;
  color: #888;
  margin: 0 0 8px 0;
}

.card-desc {
  font-size: 13px;
  color: #999;
  margin: 0;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* 高亮片段 */
.card-highlight {
  font-size: 13px;
  color: #666;
  margin: 8px 0;
  line-height: 1.6;
  background: #FDF8F5;
  padding: 8px 12px;
  border-radius: 8px;
  border-left: 3px solid #C8553D;
}

.card-highlight :deep(em) {
  color: #C8553D;
  font-style: normal;
  font-weight: 600;
  background: rgba(200, 85, 61, 0.08);
  padding: 0 2px;
  border-radius: 2px;
}

.card-meta {
  display: flex;
  align-items: center;
  gap: 12px;
}

.card-rating {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 14px;
  color: #F28F3B;
  font-weight: 500;
}

.card-price {
  font-size: 14px;
  color: #C8553D;
  font-weight: 500;
}

.card-tag {
  display: inline-block;
  padding: 4px 10px;
  background: rgba(200, 85, 61, 0.08);
  border-radius: 12px;
  font-size: 12px;
  color: #C8553D;
  margin-bottom: 8px;
}

/* 分页导航 */
.pagination {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-top: 40px;
  padding: 24px 0;
}

.page-btn {
  min-width: 40px;
  height: 40px;
  padding: 0 14px;
  background: #fff;
  border: 1.5px solid #E8E0D8;
  border-radius: 10px;
  font-size: 14px;
  font-family: inherit;
  color: #555;
  cursor: pointer;
  transition: all 0.2s;
}

.page-btn:hover:not(:disabled) {
  border-color: #C8553D;
  color: #C8553D;
  background: rgba(200, 85, 61, 0.04);
}

.page-btn.active {
  background: linear-gradient(135deg, #C8553D, #E87461);
  color: #fff;
  border-color: transparent;
  font-weight: 600;
}

.page-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.page-ellipsis {
  color: #999;
  font-size: 14px;
  padding: 0 4px;
}

/* AI 搜索按钮 */
.ai-search-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 20px;
  padding: 12px 28px;
  background: linear-gradient(135deg, #C8553D, #F28F3B);
  color: #fff;
  border: none;
  border-radius: 24px;
  font-size: 15px;
  font-weight: 500;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.3s;
}

.ai-search-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(200, 85, 61, 0.35);
}

.ai-search-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* 空状态和初始状态 */
.empty-state,
.initial-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 50vh;
  text-align: center;
  color: #999;
}

.empty-state h3,
.initial-state h3 {
  font-size: 20px;
  color: #666;
  margin: 20px 0 8px 0;
}

.empty-state p,
.initial-state p {
  font-size: 14px;
  margin: 0;
}

.hot-keywords {
  margin-top: 40px;
}

.hot-title {
  font-size: 14px;
  color: #999;
  margin-bottom: 16px;
}

.hot-tags {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 10px;
}

.hot-tag {
  padding: 10px 20px;
  background: rgba(200, 85, 61, 0.06);
  border: 1px solid rgba(200, 85, 61, 0.15);
  border-radius: 24px;
  font-size: 14px;
  color: #666;
  cursor: pointer;
  transition: all 0.2s;
  font-family: inherit;
}

.hot-tag:hover {
  background: rgba(200, 85, 61, 0.12);
  color: #C8553D;
  border-color: rgba(200, 85, 61, 0.3);
}

/* 响应式 */
@media (max-width: 768px) {
  .search-header {
    padding: 12px 16px;
  }

  .search-input {
    height: 40px;
    font-size: 14px;
  }

  .search-btn {
    height: 40px;
    padding: 0 16px;
    font-size: 14px;
  }

  .result-content {
    padding: 16px;
  }

  .spots-grid,
  .foods-grid,
  .cultures-grid,
  .travelogues-grid {
    grid-template-columns: 1fr;
  }

  .filter-content {
    gap: 2px;
  }

  .filter-tab {
    padding: 6px 12px;
    font-size: 13px;
  }
}
</style>
