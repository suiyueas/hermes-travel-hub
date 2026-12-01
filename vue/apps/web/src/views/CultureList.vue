<template>
  <div class="culture-page">
    <!-- ===== 页面头部 ===== -->
    <header class="page-hero">
      <div class="hero-content">
        <button class="back-home-btn" @click="router.push('/')" title="返回首页">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="19" y1="12" x2="5" y2="12"/><polyline points="12 19 5 12 12 5"/></svg>
          返回首页
        </button>
        <div class="hero-label">
          <span class="label-line"></span>
          <span class="label-text">Cultural Heritage</span>
        </div>
        <h1 class="hero-title">{{ t('page.cultureTitle') }}</h1>
        <p class="hero-desc">探索非遗、民俗与历史故事，感受千年文化传承的魅力</p>
      </div>
      <div class="hero-stats" v-if="total > 0">
        <div class="stat-item">
          <span class="stat-num">{{ total }}</span>
          <span class="stat-label">项文化内容</span>
        </div>
      </div>
    </header>

    <!-- ===== 分类导航 ===== -->
    <nav class="category-nav">
      <div class="nav-scroll">
        <button
          v-for="cat in categories"
          :key="cat.value"
          class="nav-item"
          :class="{ active: query.category === cat.value }"
          @click="selectCategory(cat.value)"
        >
          <span class="nav-icon">{{ cat.icon }}</span>
          <span class="nav-label">{{ cat.label }}</span>
        </button>
      </div>
    </nav>

    <!-- ===== 筛选栏 ===== -->
    <div class="filter-bar">
      <div class="filter-left">
        <!-- 地区筛选 -->
        <select v-model="query.region" class="filter-select" @change="doSearch">
          <option value="">全部地区</option>
          <option v-for="r in regions" :key="r" :value="r">{{ r }}</option>
        </select>
        
        <!-- 年代筛选 -->
        <select v-model="query.era" class="filter-select" @change="doSearch">
          <option value="">全部年代</option>
          <option value="古代">古代</option>
          <option value="近代">近代</option>
          <option value="现代">现代</option>
        </select>
        
        <!-- 状态筛选 -->
        <select v-model="query.status" class="filter-select" @change="doSearch">
          <option value="">全部状态</option>
          <option value="活态传承">活态传承</option>
          <option value="濒危">濒危</option>
          <option value="已保护">已保护</option>
        </select>
        
        <!-- 排序 -->
        <select v-model="query.sort" class="filter-select" @change="doSearch">
          <option value="latest">最新</option>
          <option value="hottest">最热</option>
          <option value="experience">最多体验</option>
          <option value="favorites">最多收藏</option>
        </select>
      </div>
      
      <div class="filter-right">
        <button class="rank-toggle" :class="{ active: showRank }" @click="showRank = !showRank">🏆 榜单</button>
        <!-- 搜索框 -->
        <div class="search-box">
          <svg class="search-icon" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/>
          </svg>
          <input
            v-model="query.keyword"
            class="search-input"
            placeholder="搜索文化内容、传承人、地区..."
            @keyup.enter="doSearch"
          />
          <button v-if="query.keyword" class="search-clear" @click="clearSearch">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
            </svg>
          </button>
        </div>
        <button class="search-btn" @click="doSearch">搜索</button>
      </div>
    </div>

    <!-- ===== 口碑榜单 ===== -->
    <LeaderboardPanel v-if="showRank" type="culture" :city="query.region" :cities="regions" :show-type-tabs="false" :limit="12" />

    <!-- ===== 内容网格 ===== -->
    <div class="content-area" v-loading="loading" v-if="!showRank">
      <div v-if="cultures.length > 0" class="culture-grid">
        <div
          v-for="(item, idx) in cultures"
          :key="item.id"
          class="culture-card"
          :class="getCardClass(item.category)"
          :style="{ '--ci': idx }"
          @click="goToDetail(item)"
        >
          <!-- 图片区 -->
          <div class="card-visual">
            <div
              class="card-img"
              :style="getItemImage(item) ? { backgroundImage: `url(${getItemImage(item)})` } : {}"
            >
              <div class="img-overlay"></div>
              
              <!-- 分类标签 -->
              <span class="category-badge" :class="getCategoryClass(item.category)">
                {{ item.category }}
              </span>
              
              <!-- 状态标签 -->
              <span v-if="item.status && item.status !== '活态传承'" class="status-badge" :class="getStatusClass(item.status)">
                {{ item.status }}
              </span>
              
              <!-- 悬停浮层 -->
              <div class="hover-overlay">
                <span class="explore-btn">立即体验</span>
              </div>
            </div>
          </div>

          <!-- 信息区 -->
          <div class="card-body">
            <h3 class="card-title">{{ item.title }}</h3>
            
            <p class="card-excerpt" v-if="item.content">
              {{ getExcerpt(item.content) }}
            </p>
            
            <!-- 地域信息 -->
            <div class="card-region" v-if="item.region">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/>
              </svg>
              <span>{{ item.region }}</span>
            </div>
            
            <!-- 传承人 -->
            <div class="card-inheritor" v-if="item.inheritors && item.inheritors.length">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>
              </svg>
              <span>传承人：{{ item.inheritors[0] }}</span>
            </div>
            
            <!-- 热度指标 -->
            <div class="card-stats">
              <span class="stat">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/>
                </svg>
                {{ formatNumber(item.views || 0) }}
              </span>
              <span class="stat">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
                </svg>
                {{ formatNumber(item.favoritesCount || 0) }}
              </span>
              <span class="stat">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/>
                </svg>
                {{ formatNumber(item.experienceCount || 0) }}体验
              </span>
            </div>
          </div>
        </div>
      </div>
      
      <!-- 空状态 -->
      <div v-else-if="!loading" class="empty-state">
        <svg width="64" height="64" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1">
          <rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/>
          <polyline points="21 15 16 10 5 21"/>
        </svg>
        <h3>暂无相关内容</h3>
        <p>尝试调整筛选条件或搜索其他关键词</p>
        <button class="reset-btn" @click="resetQuery">重置筛选</button>
      </div>
    </div>

    <!-- ===== 分页 ===== -->
    <div class="pagination-wrap" v-if="total > query.pageSize">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[12, 24, 48]"
        layout="total, sizes, prev, pager, next"
        @current-change="fetchCultures"
        @size-change="handleSizeChange"
      />
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { searchCultures } from '@tourist/api/culture'
import LeaderboardPanel from '../components/LeaderboardPanel.vue'
const { t } = useI18n()

const router = useRouter()
const route = useRoute()
const cultures = ref([])
const total = ref(0)
const loading = ref(false)
const showRank = ref(false)

// 分类配置
const categories = [
  { value: '', label: '全部', icon: '🌏' },
  { value: '非遗', label: '非遗', icon: '🏛️' },
  { value: '民俗', label: '民俗', icon: '🎎' },
  { value: '历史故事', label: '历史故事', icon: '📜' },
  { value: '传统技艺', label: '传统技艺', icon: '🎨' },
  { value: '地方戏曲', label: '地方戏曲', icon: '🎭' },
  { value: '传统节日', label: '传统节日', icon: '🏮' },
  { value: '民间文学', label: '民间文学', icon: '📖' }
]

// 地区列表
const regions = [
  '北京', '上海', '天津', '重庆',
  '河北', '山西', '辽宁', '吉林', '黑龙江',
  '江苏', '浙江', '安徽', '福建', '江西', '山东',
  '河南', '湖北', '湖南', '广东', '海南',
  '四川', '贵州', '云南', '陕西', '甘肃',
  '青海', '台湾', '内蒙古', '广西', '西藏',
  '宁夏', '新疆'
]

// 查询条件
const query = reactive({
  keyword: '',
  category: '',
  region: '',
  era: '',
  status: '',
  sort: 'latest',
  pageNum: 1,
  pageSize: 12
})

// 获取数据
async function fetchCultures() {
  loading.value = true
  try {
    const res = await searchCultures(query)
    cultures.value = res.data?.rows || []
    total.value = res.data?.total || 0
    // 更新URL参数
    updateUrlParams()
  } catch (e) {
    console.error('加载文化内容失败', e)
  } finally {
    loading.value = false
  }
}

// 搜索
function doSearch() {
  query.pageNum = 1
  fetchCultures()
}

// 选择分类
function selectCategory(cat) {
  query.category = query.category === cat ? '' : cat
  doSearch()
}

// 清除搜索
function clearSearch() {
  query.keyword = ''
  doSearch()
}

// 重置查询
function resetQuery() {
  query.keyword = ''
  query.category = ''
  query.region = ''
  query.era = ''
  query.status = ''
  query.sort = 'latest'
  query.pageNum = 1
  fetchCultures()
}

// 处理分页大小变化
function handleSizeChange() {
  query.pageNum = 1
  fetchCultures()
}

// 跳转详情
function goToDetail(item) {
  router.push(`/cultures/${item.id}`)
}

// 更新URL参数
function updateUrlParams() {
  const params = {}
  if (query.keyword) params.keyword = query.keyword
  if (query.category) params.category = query.category
  if (query.region) params.region = query.region
  if (query.era) params.era = query.era
  if (query.status) params.status = query.status
  if (query.sort !== 'latest') params.sort = query.sort
  if (query.pageNum > 1) params.page = query.pageNum
  
  router.replace({ query: params })
}

// 从URL读取参数
function readUrlParams() {
  query.keyword = route.query.keyword || ''
  query.category = route.query.category || ''
  query.region = route.query.region || ''
  query.era = route.query.era || ''
  query.status = route.query.status || ''
  query.sort = route.query.sort || 'latest'
  query.pageNum = parseInt(route.query.page) || 1
}

// 获取图片
function getItemImage(item) {
  if (item.images && item.images.length > 0) {
    return item.images[0]
  }
  return null
}

// 获取摘要
function getExcerpt(html) {
  if (!html) return ''
  const text = html.replace(/<[^>]*>/g, '')
  return text.length > 80 ? text.substring(0, 80) + '...' : text
}

// 格式化数字
function formatNumber(num) {
  if (num >= 10000) {
    return (num / 10000).toFixed(1) + 'w'
  }
  if (num >= 1000) {
    return (num / 1000).toFixed(1) + 'k'
  }
  return num
}

// 获取卡片类名
function getCardClass(category) {
  const classMap = {
    '非遗': 'card-large',
    '民俗': 'card-medium'
  }
  return classMap[category] || 'card-standard'
}

// 获取分类类名
function getCategoryClass(category) {
  const classMap = {
    '非遗': 'cat-intangible',
    '民俗': 'cat-folklore',
    '历史故事': 'cat-history',
    '传统技艺': 'cat-craft',
    '地方戏曲': 'cat-opera',
    '传统节日': 'cat-festival',
    '民间文学': 'cat-literature'
  }
  return classMap[category] || 'cat-default'
}

// 获取状态类名
function getStatusClass(status) {
  const classMap = {
    '濒危': 'status-endangered',
    '已保护': 'status-protected'
  }
  return classMap[status] || ''
}

onMounted(() => {
  readUrlParams()
  fetchCultures()
})
</script>

<style scoped>
.culture-page {
  --primary: #C8553D;
  --accent: #F28F3B;
  --font-display: 'DM Serif Display', 'Noto Serif SC', Georgia, serif;
  --font-body: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 24px 80px;
}

/* ===== 页面头部 ===== */
.page-hero {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  padding: 40px 0 32px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
  margin-bottom: 28px;
}

.back-home-btn {
  display: inline-flex; align-items: center; gap: 6px; padding: 6px 14px;
  border: 1px solid rgba(0, 0, 0, 0.1); border-radius: 100px; background: #fff;
  font-family: var(--font-body); font-size: 13px; color: #5A5550;
  cursor: pointer; margin-bottom: 14px; transition: all 0.2s;
}
.back-home-btn:hover { border-color: var(--primary); color: var(--primary); }

.hero-label {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.label-line {
  width: 32px;
  height: 2px;
  background: var(--primary);
}

.label-text {
  font-family: var(--font-body);
  font-size: 12px;
  letter-spacing: 0.15em;
  text-transform: uppercase;
  color: var(--primary);
}

.hero-title {
  font-family: var(--font-display);
  font-size: 36px;
  font-weight: 600;
  color: #1A1614;
  margin-bottom: 8px;
}

.hero-desc {
  font-family: var(--font-body);
  font-size: 15px;
  color: #8A8580;
  max-width: 480px;
}

.hero-stats {
  display: flex;
  gap: 24px;
}

.stat-item {
  text-align: center;
}

.stat-num {
  display: block;
  font-family: var(--font-display);
  font-size: 28px;
  font-weight: 600;
  color: var(--primary);
}

.stat-label {
  font-family: var(--font-body);
  font-size: 12px;
  color: #8A8580;
}

/* ===== 分类导航 ===== */
.category-nav {
  margin-bottom: 24px;
  overflow-x: auto;
  -webkit-overflow-scrolling: touch;
}

.nav-scroll {
  display: flex;
  gap: 10px;
  padding-bottom: 4px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 10px 20px;
  border: 1px solid rgba(0, 0, 0, 0.08);
  border-radius: 100px;
  background: #fff;
  font-family: var(--font-body);
  font-size: 14px;
  color: #4A4540;
  cursor: pointer;
  transition: all 0.25s;
  white-space: nowrap;
}

.nav-item:hover {
  border-color: var(--primary);
  color: var(--primary);
}

.nav-item.active {
  background: var(--primary);
  border-color: var(--primary);
  color: #fff;
}

.nav-icon {
  font-size: 16px;
}

/* ===== 筛选栏 ===== */
.filter-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 28px;
  padding: 16px 20px;
  background: #fff;
  border-radius: 14px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

.filter-left {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.filter-select {
  padding: 8px 32px 8px 14px;
  border: 1px solid rgba(0, 0, 0, 0.1);
  border-radius: 8px;
  font-family: var(--font-body);
  font-size: 13px;
  color: #4A4540;
  background: #fff;
  cursor: pointer;
  appearance: none;
  background-image: url("data:image/svg+xml,%3Csvg width='10' height='6' viewBox='0 0 10 6' fill='none' xmlns='http://www.w3.org/2000/svg'%3E%3Cpath d='M1 1L5 5L9 1' stroke='%238A8580' stroke-width='1.5' stroke-linecap='round'/%3E%3C/svg%3E");
  background-repeat: no-repeat;
  background-position: right 10px center;
}

.filter-select:focus {
  outline: none;
  border-color: var(--primary);
}

.filter-right {
  display: flex;
  gap: 10px;
}

.search-box {
  position: relative;
  display: flex;
  align-items: center;
}

.search-icon {
  position: absolute;
  left: 12px;
  color: #8A8580;
}

.search-input {
  width: 260px;
  padding: 8px 36px 8px 36px;
  border: 1px solid rgba(0, 0, 0, 0.1);
  border-radius: 8px;
  font-family: var(--font-body);
  font-size: 13px;
  color: #1A1614;
  transition: all 0.2s;
}

.search-input:focus {
  outline: none;
  border-color: var(--primary);
  box-shadow: 0 0 0 3px rgba(200, 85, 61, 0.1);
}

.search-input::placeholder {
  color: #A8A29E;
}

.search-clear {
  position: absolute;
  right: 8px;
  padding: 4px;
  border: none;
  background: none;
  color: #8A8580;
  cursor: pointer;
}

.search-btn {
  padding: 8px 20px;
  border: none;
  border-radius: 8px;
  background: var(--primary);
  color: #fff;
  font-family: var(--font-body);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}

.search-btn:hover {
  background: #B54832;
}

.rank-toggle {
  padding: 8px 16px;
  border: 1px solid rgba(0,0,0,.08);
  border-radius: 8px;
  background: #fff;
  color: #5A5550;
  font-family: var(--font-body);
  font-size: 13px;
  cursor: pointer;
  white-space: nowrap;
}
.rank-toggle:hover, .rank-toggle.active {
  border-color: var(--primary);
  color: var(--primary);
}
.rank-toggle.active { background: rgba(200,85,61,.06); }

/* ===== 内容网格 ===== */
.culture-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 24px;
}

/* 大卡片 - 非遗类 */
.culture-card.card-large {
  grid-column: span 2;
}

/* 中卡片 - 民俗类 */
.culture-card.card-medium {
  grid-column: span 1;
}

/* 标准卡片 */
.culture-card.card-standard {
  grid-column: span 1;
}

.culture-card {
  background: #fff;
  border-radius: 16px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.35s cubic-bezier(0.16, 1, 0.3, 1);
  animation: cardReveal 0.6s cubic-bezier(0.16, 1, 0.3, 1) both;
  animation-delay: calc(var(--ci) * 0.05s);
}

@keyframes cardReveal {
  from {
    opacity: 0;
    transform: translateY(24px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.culture-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 16px 48px rgba(0, 0, 0, 0.1);
}

/* 图片区 */
.card-visual {
  position: relative;
  overflow: hidden;
}

.card-img {
  position: relative;
  background-size: cover;
  background-position: center;
  background-color: #F5F0EB;
  transition: transform 0.5s cubic-bezier(0.16, 1, 0.3, 1);
}

.card-large .card-img {
  height: 280px;
}

.card-medium .card-img {
  height: 240px;
}

.card-standard .card-img {
  height: 200px;
}

.culture-card:hover .card-img {
  transform: scale(1.05);
}

.img-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(to bottom, rgba(0,0,0,0) 50%, rgba(0,0,0,0.3));
  pointer-events: none;
}

/* 分类标签 */
.category-badge {
  position: absolute;
  top: 14px;
  left: 14px;
  padding: 5px 14px;
  border-radius: 100px;
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 500;
  color: #fff;
  z-index: 2;
}

.cat-intangible { background: linear-gradient(135deg, #B8860B, #DAA520); }
.cat-folklore { background: linear-gradient(135deg, #2A9D8F, #40B5A8); }
.cat-history { background: linear-gradient(135deg, #E76F51, #F4845F); }
.cat-craft { background: linear-gradient(135deg, #7B68EE, #9B8FFF); }
.cat-opera { background: linear-gradient(135deg, #E63946, #FF6B6B); }
.cat-festival { background: linear-gradient(135deg, #FF6B35, #FF9F1C); }
.cat-literature { background: linear-gradient(135deg, #457B9D, #6BA3BE); }
.cat-default { background: linear-gradient(135deg, #C8553D, #F28F3B); }

/* 状态标签 */
.status-badge {
  position: absolute;
  top: 14px;
  right: 14px;
  padding: 4px 10px;
  border-radius: 6px;
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 500;
  color: #fff;
  z-index: 2;
}

.status-endangered { background: #E63946; }
.status-protected { background: #2A9D8F; }

/* 悬停浮层 */
.hover-overlay {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(0, 0, 0, 0.4);
  opacity: 0;
  transition: opacity 0.3s;
  z-index: 3;
}

.culture-card:hover .hover-overlay {
  opacity: 1;
}

.explore-btn {
  padding: 10px 28px;
  border: 2px solid #fff;
  border-radius: 100px;
  color: #fff;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 500;
  letter-spacing: 0.05em;
  transform: translateY(10px);
  transition: transform 0.3s;
}

.culture-card:hover .explore-btn {
  transform: translateY(0);
}

/* 信息区 */
.card-body {
  padding: 18px 20px 22px;
}

.card-title {
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 600;
  color: #1A1614;
  margin-bottom: 8px;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-large .card-title {
  font-size: 22px;
}

.card-excerpt {
  font-family: var(--font-body);
  font-size: 13px;
  color: #8A8580;
  line-height: 1.6;
  margin-bottom: 12px;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-region,
.card-inheritor {
  display: flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 12px;
  color: #6B6560;
  margin-bottom: 6px;
}

.card-region svg,
.card-inheritor svg {
  color: var(--primary);
  flex-shrink: 0;
}

.card-stats {
  display: flex;
  gap: 14px;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid rgba(0, 0, 0, 0.05);
}

.card-stats .stat {
  display: flex;
  align-items: center;
  gap: 4px;
  font-family: var(--font-body);
  font-size: 12px;
  color: #A8A29E;
}

.card-stats .stat svg {
  color: #C4BFBA;
}

/* ===== 空状态 ===== */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80px 20px;
  text-align: center;
  color: #A8A29E;
}

.empty-state svg {
  margin-bottom: 20px;
  opacity: 0.4;
}

.empty-state h3 {
  font-family: var(--font-display);
  font-size: 20px;
  color: #1A1614;
  margin-bottom: 8px;
}

.empty-state p {
  font-family: var(--font-body);
  font-size: 14px;
  margin-bottom: 20px;
}

.reset-btn {
  padding: 10px 24px;
  border: 1.5px solid rgba(0, 0, 0, 0.12);
  border-radius: 10px;
  background: #fff;
  font-family: var(--font-body);
  font-size: 14px;
  color: #1A1614;
  cursor: pointer;
  transition: all 0.2s;
}

.reset-btn:hover {
  border-color: var(--primary);
  color: var(--primary);
}

/* ===== 分页 ===== */
.pagination-wrap {
  display: flex;
  justify-content: center;
  margin-top: 40px;
}

/* ===== 响应式 ===== */
@media (max-width: 1024px) {
  .culture-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .culture-card.card-large {
    grid-column: span 2;
  }
}

@media (max-width: 768px) {
  .culture-page {
    padding: 0 16px 60px;
  }
  
  .page-hero {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
    padding: 24px 0 20px;
  }
  
  .hero-title {
    font-size: 28px;
  }
  
  .filter-bar {
    flex-direction: column;
    gap: 12px;
  }
  
  .filter-left {
    width: 100%;
  }
  
  .filter-select {
    flex: 1;
    min-width: 0;
  }
  
  .filter-right {
    width: 100%;
  }
  
  .search-box {
    flex: 1;
  }
  
  .search-input {
    width: 100%;
  }
  
  .culture-grid {
    grid-template-columns: 1fr;
  }
  
  .culture-card.card-large {
    grid-column: span 1;
  }
  
  .card-large .card-img {
    height: 220px;
  }
}
</style>
