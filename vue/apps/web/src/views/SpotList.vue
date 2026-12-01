<template>
  <div class="explore-page">
    <!-- 页头 -->
    <header class="page-head">
      <div class="head-label">
        <span class="label-line" />
        <span class="label-text">Explore</span>
      </div>
      <h1 class="page-title">{{ pageMode === 'crowd' ? '避开人潮' : pageMode === 'nearby' ? '附近推荐' : '探索' }}</h1>
      <p class="page-desc">{{ pageMode === 'crowd' ? '按预测拥挤指数筛选清净景点' : pageMode === 'nearby' ? '发现你身边 3km 内的景点' : '发现景点、美食、文化的精彩' }}</p>
    </header>

    <div v-if="pageMode !== 'normal'" class="mode-banner">
      <span v-if="pageMode === 'crowd'">🌿 已开启「避开人潮」模式 · 列表按预测拥挤指数由低到高排序，指数为估算值，非实时人流</span>
      <span v-else>📍 已开启「附近推荐」模式 · 列表按距离排序；位置仅用于本次筛选，不会上传或保存</span>
    </div>

    <!-- 全局搜索 -->
    <div class="search-section">
      <div class="search-bar">
        <svg class="search-icon" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/>
        </svg>
        <input
          v-model="searchQuery"
          type="text"
          placeholder="搜索景点、美食、文化..."
          @keyup.enter="handleSearch"
        />
        <button v-if="searchQuery" class="clear-btn" @click="clearSearch">×</button>
      </div>
    </div>

    <!-- 搜索结果 -->
    <section v-if="searchQuery && hasSearchResults" class="search-results">
      <div class="results-header">
        <h3>搜索结果</h3>
        <span class="results-count">共 {{ totalResults }} 条</span>
      </div>
      
      <div v-if="searchResults.spots.length" class="result-group">
        <h4 class="group-title">🏔️ 景点 ({{ searchResults.spots.length }})</h4>
        <div class="result-list">
          <div v-for="item in searchResults.spots" :key="'spot-'+item.id" class="result-item" @click="goSpotDetail(item.id)">
            <img :src="getImage(item)" :alt="item.name" class="result-img" />
            <div class="result-info">
              <span class="result-name">{{ item.name }}</span>
              <span class="result-meta">{{ item.city }}</span>
            </div>
          </div>
        </div>
      </div>

      <div v-if="searchResults.foods.length" class="result-group">
        <h4 class="group-title">🍜 美食 ({{ searchResults.foods.length }})</h4>
        <div class="result-list">
          <div v-for="item in searchResults.foods" :key="'food-'+item.id" class="result-item" @click="goFoodDetail(item.id)">
            <img :src="getImage(item)" :alt="item.name" class="result-img" />
            <div class="result-info">
              <span class="result-name">{{ item.name }}</span>
              <span class="result-meta">{{ item.city }}</span>
            </div>
          </div>
        </div>
      </div>

      <div v-if="searchResults.cultures.length" class="result-group">
        <h4 class="group-title">🎭 文化 ({{ searchResults.cultures.length }})</h4>
        <div class="result-list">
          <div v-for="item in searchResults.cultures" :key="'culture-'+item.id" class="result-item" @click="goCultureDetail(item.id)">
            <img :src="getImage(item)" :alt="item.title" class="result-img" />
            <div class="result-info">
              <span class="result-name">{{ item.title }}</span>
              <span class="result-meta">{{ item.category }}</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section v-else-if="searchQuery && !searchLoading && !hasSearchResults" class="no-results">
      <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
      <p>未找到相关结果</p>
    </section>

    <!-- 三大模块入口 -->
    <section v-if="!searchQuery" class="modules-section">
      <div class="modules-grid">
        <div v-for="mod in modules" :key="mod.key" class="module-card" :class="{ active: activeModule === mod.key }" :style="{ '--mod-color': mod.color }" @click="switchModule(mod.key)">
          <span class="module-icon">{{ mod.icon }}</span>
          <div class="module-text">
            <span class="module-name">{{ mod.name }}</span>
            <span class="module-subtitle">{{ mod.subtitle }}</span>
          </div>
        </div>
      </div>
    </section>

    <!-- 二级分类标签 -->
    <nav v-if="!searchQuery" class="category-tabs">
      <div class="tabs-scroll">
        <button v-for="tag in currentTags" :key="tag" class="tab-item" :class="{ active: activeTag === tag }" @click="selectTag(tag)">{{ tag }}</button>
      </div>
    </nav>

    <!-- 排序栏 + 视图切换 -->
    <div v-if="!searchQuery" class="filter-bar">
      <div class="sort-tabs">
        <button v-for="sort in sortOptions" :key="sort.value" class="sort-btn" :class="{ active: activeSort === sort.value }" @click="changeSort(sort.value)">{{ sort.label }}</button>
      </div>
      <div class="view-switch" role="group" aria-label="视图切换">
        <button class="view-btn" :class="{ active: viewMode === 'list' }" @click="viewMode = 'list'">
          <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="8" y1="6" x2="21" y2="6"/><line x1="8" y1="12" x2="21" y2="12"/><line x1="8" y1="18" x2="21" y2="18"/><line x1="3" y1="6" x2="3.01" y2="6"/><line x1="3" y1="12" x2="3.01" y2="12"/><line x1="3" y1="18" x2="3.01" y2="18"/></svg>
          {{ t('trip.list') }}
        </button>
        <button class="view-btn" :class="{ active: viewMode === 'map' }" @click="viewMode = 'map'">
          <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="3 6 9 3 15 6 21 3 21 18 15 21 9 18 3 21 3 6"/><line x1="9" y1="3" x2="9" y2="18"/><line x1="15" y1="6" x2="15" y2="21"/></svg>
          {{ t('trip.map') }}
        </button>
        <button class="view-btn" :class="{ active: viewMode === 'rank' }" @click="viewMode = 'rank'">🏆 {{ t('trip.rank') }}</button>
      </div>
      <label class="crowd-filter" title="基于近 30 天点评/游记时间戳与节假日规则估算，非实时人流">
        <input type="checkbox" v-model="avoidCrowd" @change="applyCrowdFilter" />
        避开人潮（指数 ≤ 40）
      </label>
      <label class="nearby-filter" title="位置仅用于本次筛选，不会上传或保存">
        <input type="checkbox" :checked="nearbyMode" :disabled="locationLoading" @change="toggleNearby" />
        {{ locationLoading ? '定位中...' : '附近 3km' }}
      </label>
    </div>
    <p v-if="avoidCrowd" class="crowd-notice">拥挤指数为规则估算，不代表实时人流；数据来自近 30 天点评与游记时间戳。</p>
    <p v-if="nearbyMode" class="nearby-notice">🌍 位置仅用于本次筛选，不会上传或保存；拒绝授权则展示全部结果。</p>
    <p v-if="locationError" class="nearby-error">{{ locationError }}</p>

    <!-- 内容列表 -->
    <section v-if="!searchQuery" class="content-section">
      <!-- 地图视图：与列表共用同一份筛选结果，筛选条件实时同步 -->
      <template v-if="viewMode === 'map'">
        <div class="map-filter-bar">
          <span class="map-filter-text">当前：{{ moduleLabel }} · {{ activeTag === '全部' ? '全部分类' : activeTag }} · {{ sortLabel }}</span>
          <button class="map-filter-reset" @click="resetFilters">清除筛选</button>
        </div>
        <div class="map-layout">
          <PoiMap
            :points="mapPoints"
            :active-id="activePoiId"
            height="520px"
            :empty-text="mapLoading ? '正在解析坐标...' : '当前筛选结果暂无坐标数据'"
            @select="onMapSelect"
          />
          <div class="map-side-list">
            <div
              v-for="item in displayItems"
              :key="item.id"
              class="map-list-item"
              :class="{ active: activePoiId === poiKey(activeModule, item.id) }"
              :data-poi-id="poiKey(activeModule, item.id)"
              @click="onListItemSelect(item)"
            >
              <img :src="getImage(item)" :alt="item.name || item.title" loading="lazy" />
              <div class="map-list-info">
                <span class="map-list-name">{{ item.name || item.title }}</span>
                <span class="map-list-meta">{{ item.city || item.region || item.category || '—' }}<template v-if="item.rating"> · ★ {{ item.rating.toFixed(1) }}</template></span>
              </div>
              <button class="map-list-go" @click.stop="goModuleDetail(item)">查看</button>
            </div>
            <div v-if="!loading && displayItems.length === 0" class="map-list-empty">暂无匹配结果</div>
          </div>
        </div>
      </template>

      <template v-else-if="viewMode === 'rank'">
        <LeaderboardPanel
          :type="activeModule"
          :category="activeTag === '全部' ? '' : (tagKeywordMap[activeTag] || activeTag)"
          :sort-by="activeSort === 'default' ? '' : activeSort"
          :show-type-tabs="false"
          :limit="12"
        />
      </template>

      <template v-else>
        <div class="content-grid">
          <template v-if="loading">
            <div v-for="i in 6" :key="i" class="card skeleton-card"><div class="card-img shimmer"></div><div class="card-body"><div class="skeleton-line shimmer"></div></div></div>
          </template>

          <template v-else-if="activeModule === 'spots'">
            <div v-for="(item, idx) in displayItems" :key="item.id" class="card" :style="{ '--ci': idx }" @click="goSpotDetail(item.id)">
              <div class="card-img"><img :src="getImage(item)" :alt="item.name" loading="lazy" /><span class="card-badge spot-badge">{{ getSpotBadge(item) }}</span><span v-if="item.ticketPrice !== undefined" class="card-price" :class="{ free: item.ticketPrice === 0 }">{{ item.ticketPrice === 0 ? '免费' : '¥' + item.ticketPrice }}</span></div>
              <div class="card-body">
                <h3 class="card-name">{{ item.name }}</h3>
                <p class="card-location">{{ item.city }}</p>
                <div class="card-meta">
                  <span v-if="item.rating" class="card-rating">★ {{ item.rating.toFixed(1) }}</span>
                  <span class="card-count">{{ item.visitCount || 0 }}人去过</span>
                  <span v-if="item.crowdIndex !== undefined" class="crowd-chip" :class="crowdClass(item.crowdIndex)" :title="crowdHint(item)">预测拥挤 {{ item.crowdIndex }} · {{ item.crowdLabel }}</span>
                  <span v-if="item._distance !== undefined" class="distance-chip">距你 {{ (item._distance / 1000).toFixed(1) }} km</span>
                </div>
              </div>
            </div>
          </template>

          <template v-else-if="activeModule === 'foods'">
            <div v-for="(item, idx) in currentItems" :key="item.id" class="card" :style="{ '--ci': idx }" @click="goFoodDetail(item.id)">
              <div class="card-img"><img :src="getImage(item)" :alt="item.name" loading="lazy" /><span class="card-badge food-badge">{{ item.city || '特色' }}</span></div>
              <div class="card-body">
                <h3 class="card-name">{{ item.name }}</h3>
                <p class="card-location">{{ item.city }} · {{ item.flavor || '地方特色' }}</p>
                <div class="card-meta"><span v-if="item.rating" class="card-rating">★ {{ item.rating.toFixed(1) }}</span><span class="card-count">{{ item.eatCount || 0 }}人吃过</span></div>
              </div>
            </div>
          </template>

          <template v-else-if="activeModule === 'cultures'">
            <div v-for="(item, idx) in currentItems" :key="item.id" class="card" :style="{ '--ci': idx }" @click="goCultureDetail(item.id)">
              <div class="card-img"><img :src="getImage(item)" :alt="item.title" loading="lazy" /><span class="card-badge culture-badge">{{ item.category || '非遗' }}</span></div>
              <div class="card-body">
                <h3 class="card-name">{{ item.title }}</h3>
                <p class="card-location">{{ item.category }} · {{ item.region || '中国' }}</p>
                <div class="card-meta"><span v-if="item.rating" class="card-rating">★ {{ item.rating.toFixed(1) }}</span><span class="card-count">{{ item.views || 0 }}人体验</span></div>
              </div>
            </div>
          </template>

          <div v-if="!loading && displayItems.length === 0" class="empty-state"><p>暂无相关数据</p></div>
        </div>
      </template>

      <div class="load-more" v-if="currentItems.length > 0 && viewMode === 'list'">
        <div v-if="loading" class="loading-spinner"><div class="spinner"></div><span>加载中...</span></div>
        <div v-else-if="noMore" class="no-more"><span>已经到底了</span></div>
        <button v-else class="load-more-btn" @click="loadMore">加载更多</button>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { searchSpots } from '@tourist/api/spot'
import { searchFoods } from '@tourist/api/food'
import { searchCultures } from '@tourist/api/culture'
import PoiMap from '../components/PoiMap.vue'
import LeaderboardPanel from '../components/LeaderboardPanel.vue'
import { buildPoiPoints, poiKey } from '../utils/poi'
import { getCurrentPosition, haversine } from '../utils/location'
import { useI18n } from 'vue-i18n'
const { t } = useI18n()


const router = useRouter()
const route = useRoute()

const searchQuery = ref('')
const searchLoading = ref(false)
const searchResults = ref({ spots: [], foods: [], cultures: [] })
let searchTimer = null

const modules = [
  { key: 'spots', name: '景点', subtitle: '发现绝美风景', icon: '🏔️', color: '#2A9D8F' },
  { key: 'foods', name: '美食', subtitle: '品味地道风味', icon: '🍜', color: '#F28F3B' },
  { key: 'cultures', name: '文化', subtitle: '探索千年传承', icon: '🎭', color: '#7B68EE' }
]

const moduleTags = {
  spots: ['全部', '自然风光', '历史古迹', '亲子游', '海岛度假', '城市探索', '户外冒险', '文化体验'],
  foods: ['全部', '杭帮菜', '川菜', '粤菜', '云南菜', '甜品', '网红打卡', '非遗美食'],
  cultures: ['全部', '非遗传承', '传统技艺', '民俗节庆', '艺术演出', '博物馆', '手工艺体验']
}

// 标签→搜索关键词映射（标签名可能包含额外后缀，需提取核心词进行模糊匹配）
const tagKeywordMap = {
  '非遗传承': '非遗',
  '传统技艺': '传统',
  '民俗节庆': '民俗',
  '艺术演出': '艺术',
  '手工艺体验': '手工艺',
  '自然风光': '自然',
  '历史古迹': '历史',
  '亲子游': '亲子',
  '海岛度假': '海岛',
  '城市探索': '城市',
  '户外冒险': '户外',
  '文化体验': '文化',
  '杭帮菜': '杭帮',
  '川菜': '川',
  '粤菜': '粤',
  '云南菜': '云南',
  '网红打卡': '网红',
  '非遗美食': '非遗'
}

const sortOptions = [
  { label: '综合', value: 'default' },
  { label: '评分', value: 'rating' },
  { label: '人少优先', value: 'crowd' },
  { label: '小众优先', value: 'quiet' },
  { label: '最新', value: 'newest' }
]

// 首页三条入口的专属落地状态：/avoid-crowd、/nearby 不再复用通用探索页外观
const pageMode = computed(() => {
  if (route.path === '/avoid-crowd') return 'crowd'
  if (route.path === '/nearby') return 'nearby'
  return 'normal'
})

const activeModule = ref('spots')
const activeTag = ref('全部')
const activeSort = ref('default')
const avoidCrowd = ref(false)
const nearbyMode = ref(false)
const userLocation = ref(null)
const locationLoading = ref(false)
const locationError = ref('')
const loading = ref(false)
const noMore = ref(false)
const currentItems = ref([])
const pageNum = ref(1)
const total = ref(0)

const viewMode = ref('list')
const activePoiId = ref(null)
const mapPoints = ref([])
const mapLoading = ref(false)
let mapRefreshSeq = 0

const displayItems = computed(() => {
  if (!nearbyMode.value || !userLocation.value) return currentItems.value
  return currentItems.value
    .map(item => {
      const lat = Number(item.latitude ?? item.lat)
      const lng = Number(item.longitude ?? item.lng)
      if (!Number.isFinite(lat) || !Number.isFinite(lng)) return { ...item, _distance: Infinity }
      return { ...item, _distance: haversine(userLocation.value.lat, userLocation.value.lng, lat, lng) }
    })
    .filter(item => item._distance <= 3000)
    .sort((a, b) => a._distance - b._distance)
})

const currentTags = computed(() => moduleTags[activeModule.value] || [])
const moduleLabel = computed(() => modules.find(m => m.key === activeModule.value)?.name || '')
const sortLabel = computed(() => sortOptions.find(s => s.value === activeSort.value)?.label || '综合')
const hasSearchResults = computed(() => searchResults.value.spots.length > 0 || searchResults.value.foods.length > 0 || searchResults.value.cultures.length > 0)
const totalResults = computed(() => searchResults.value.spots.length + searchResults.value.foods.length + searchResults.value.cultures.length)

function switchModule(key) {
  activeModule.value = key
  activeTag.value = '全部'
  activePoiId.value = null
  pageNum.value = 1
  currentItems.value = []
  noMore.value = false
  loadModuleData()
}

function selectTag(tag) {
  activeTag.value = tag
  activePoiId.value = null
  pageNum.value = 1
  currentItems.value = []
  noMore.value = false
  loadModuleData()
}

function changeSort(value) {
  if (activeSort.value === value) return
  activeSort.value = value
  pageNum.value = 1
  currentItems.value = []
  noMore.value = false
  loadModuleData()
}

function applyCrowdFilter() {
  activePoiId.value = null
  pageNum.value = 1
  currentItems.value = []
  noMore.value = false
  loadModuleData()
}

async function toggleNearby() {
  if (nearbyMode.value) {
    nearbyMode.value = false
    userLocation.value = null
    locationError.value = ''
    return
  }
  locationError.value = ''
  locationLoading.value = true
  try {
    userLocation.value = await getCurrentPosition()
    nearbyMode.value = true
  } catch (e) {
    // 拒绝授权 / 超时：保留全部结果作为兜底
    nearbyMode.value = false
    userLocation.value = null
    locationError.value = (e && e.code === 1)
      ? '你拒绝了位置授权，已展示全部景点；可在浏览器设置中重新开启。'
      : '定位失败，已展示全部景点。'
  } finally {
    locationLoading.value = false
  }
}

function crowdClass(index) {
  return index < 30 ? 'quiet' : index < 60 ? 'moderate' : 'busy'
}

function crowdHint(item) {
  return `${item.name}：预测拥挤指数 ${item.crowdIndex}（${item.crowdLabel}）。基于近 30 天点评/游记时间戳与节假日规则估算，非实时人流。`
}

async function loadModuleData(append = false) {
  loading.value = true
  try {
    const tag = activeTag.value === '全部' ? '' : activeTag.value
    // 标签→搜索关键词映射，提取核心词进行模糊匹配
    const categoryKeyword = tagKeywordMap[tag] || tag
    let params = { pageNum: pageNum.value, pageSize: 12 }
    
    // 根据模块类型设置不同的筛选参数（标签筛选仅传 category，不传 keyword 避免 AND 条件过滤）
    if (activeModule.value === 'spots') {
      params.category = categoryKeyword
      if (activeSort.value !== 'default') params.sortBy = activeSort.value
      if (avoidCrowd.value) params.maxCrowd = 40
    } else if (activeModule.value === 'foods') {
      params.category = categoryKeyword
      if (activeSort.value !== 'default') params.sortBy = activeSort.value
    } else {
      params.category = categoryKeyword
      if (activeSort.value !== 'default') params.sortBy = activeSort.value
    }
    
    let res
    if (activeModule.value === 'spots') res = await searchSpots(params)
    else if (activeModule.value === 'foods') res = await searchFoods(params)
    else res = await searchCultures(params)
    
    const rows = res.data?.rows || res.data?.records || res.data || []
    currentItems.value = append ? [...currentItems.value, ...rows] : rows
    total.value = res.data?.total || 0
    noMore.value = currentItems.value.length >= total.value
  } catch (e) {
    console.error('Load error:', e)
    if (!append) currentItems.value = []
  } finally {
    loading.value = false
  }
}

function loadMore() {
  if (loading.value || noMore.value) return
  pageNum.value++
  loadModuleData(true)
}

// 地图点位由当前筛选结果派生，筛选/分页变化后自动刷新
async function refreshMapPoints() {
  if (viewMode.value !== 'map') return
  const seq = ++mapRefreshSeq
  mapLoading.value = true
  try {
    const points = await buildPoiPoints(displayItems.value, activeModule.value)
    if (seq === mapRefreshSeq) mapPoints.value = points
  } catch (e) {
    console.error('Map points error:', e)
    if (seq === mapRefreshSeq) mapPoints.value = []
  } finally {
    if (seq === mapRefreshSeq) mapLoading.value = false
  }
}
watch([viewMode, displayItems, activeModule, activeSort], refreshMapPoints, { deep: true })

function scrollSideListTo(rawId) {
  nextTick(() => {
    const key = poiKey(activeModule.value, rawId)
    const el = document.querySelector(`[data-poi-id="${key}"]`)
    if (el) el.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
  })
}

// 地图 → 列表：点击 marker 高亮并滚动到对应的卡片
function onMapSelect(point) {
  activePoiId.value = point.id
  scrollSideListTo(point.rawId)
}

// 列表 → 地图：点击卡片定位并高亮对应 marker
function onListItemSelect(item) {
  activePoiId.value = poiKey(activeModule.value, item.id)
}

function goModuleDetail(item) {
  if (activeModule.value === 'spots') goSpotDetail(item.id)
  else if (activeModule.value === 'foods') goFoodDetail(item.id)
  else goCultureDetail(item.id)
}

function resetFilters() {
  activeTag.value = '全部'
  activeSort.value = 'default'
  activePoiId.value = null
  pageNum.value = 1
  currentItems.value = []
  noMore.value = false
  loadModuleData()
}

function handleSearch() {
  if (!searchQuery.value.trim()) return
  performSearch()
}

function clearSearch() {
  searchQuery.value = ''
  searchResults.value = { spots: [], foods: [], cultures: [] }
}

async function performSearch() {
  searchLoading.value = true
  try {
    const keyword = searchQuery.value.trim()
    const params = { keyword, pageSize: 5 }
    const [spotsRes, foodsRes, culturesRes] = await Promise.all([
      searchSpots(params).catch(() => ({ data: [] })),
      searchFoods(params).catch(() => ({ data: [] })),
      searchCultures(params).catch(() => ({ data: [] }))
    ])
    searchResults.value = {
      spots: spotsRes.data?.rows || spotsRes.data || [],
      foods: foodsRes.data?.rows || foodsRes.data || [],
      cultures: culturesRes.data?.rows || culturesRes.data || []
    }
  } catch (e) {
    searchResults.value = { spots: [], foods: [], cultures: [] }
  } finally {
    searchLoading.value = false
  }
}

watch(searchQuery, (val) => {
  if (searchTimer) clearTimeout(searchTimer)
  if (!val.trim()) { searchResults.value = { spots: [], foods: [], cultures: [] }; return }
  searchTimer = setTimeout(() => performSearch(), 300)
})

function parseImages(images) {
  if (!images) return []
  if (Array.isArray(images)) return images
  try { return JSON.parse(images) } catch { return [] }
}

function parseTags(tags) {
  if (!tags) return []
  if (Array.isArray(tags)) return tags
  try { return JSON.parse(tags) } catch { return [] }
}

function getImage(item) {
  if (item.coverImage) return item.coverImage
  const imgs = parseImages(item.images)
  return imgs[0] || '/images/placeholder.png'
}

function getSpotBadge(item) {
  const tags = parseTags(item.tags)
  if (tags.includes('自然风光')) return '自然风光'
  if (tags.includes('历史古迹')) return '历史古迹'
  return tags[0] || '景点'
}

function goSpotDetail(id) { router.push(`/spots/${id}`) }
function goFoodDetail(id) { router.push(`/foods/${id}`) }
function goCultureDetail(id) { router.push(`/cultures/${id}`) }

function onScroll() {
  if (window.innerHeight + window.scrollY >= document.body.offsetHeight - 200) loadMore()
}

onMounted(() => {
  if (pageMode.value === 'crowd' || route.query.avoidCrowd === '1') {
    activeModule.value = 'spots'
    activeTag.value = '全部'
    avoidCrowd.value = true
    activeSort.value = 'crowd'
  }
  loadModuleData()
  if (pageMode.value === 'nearby' || route.query.nearby === '1') toggleNearby()
  window.addEventListener('scroll', onScroll)
})
// 同一组件实例在两个专属路由间切换时，重新应用对应模式
watch(pageMode, (mode) => {
  if (mode === 'crowd') {
    activeModule.value = 'spots'
    activeTag.value = '全部'
    avoidCrowd.value = true
    activeSort.value = 'crowd'
    loadModuleData()
  } else if (mode === 'nearby') {
    avoidCrowd.value = false
    activeSort.value = 'default'
    loadModuleData()
    toggleNearby()
  } else {
    avoidCrowd.value = false
    activeSort.value = 'default'
    loadModuleData()
  }
})

onUnmounted(() => { window.removeEventListener('scroll', onScroll) })
</script>

<style scoped>
.explore-page {
  --primary: #C8553D;
  --accent: #F28F3B;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px 80px;
  font-family: -apple-system, 'Noto Serif SC', Georgia, serif;
}

.page-head { padding-top: 32px; margin-bottom: 28px; }
.head-label { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; }
.label-line { width: 28px; height: 2px; background: var(--accent); }
.label-text { font-size: 12px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.18em; color: var(--accent); }
.page-title { font-size: 32px; font-weight: 500; color: #1A1614; margin: 0 0 6px; }
.page-desc { font-size: 15px; color: #9A9590; }
.mode-banner {
  max-width: 1200px; margin: 0 auto 16px; padding: 12px 18px;
  border-radius: 12px; font-size: 13px; line-height: 1.6;
  background: linear-gradient(135deg, #eef7f4, #f7fbf9);
  border: 1px solid rgba(42,157,143,.25); color: #2A9D8F;
}

.search-section { margin-bottom: 24px; }
.search-bar { display: flex; align-items: center; gap: 10px; background: #fff; border: 1.5px solid rgba(0,0,0,0.08); border-radius: 16px; padding: 12px 18px; }
.search-bar:focus-within { border-color: var(--primary); box-shadow: 0 4px 20px rgba(200,85,61,0.1); }
.search-icon { color: #9A9590; }
.search-bar input { flex: 1; border: none; outline: none; font-size: 15px; background: transparent; }
.clear-btn { background: none; border: none; font-size: 20px; color: #9A9590; cursor: pointer; }

.search-results { margin-bottom: 32px; }
.results-header { display: flex; justify-content: space-between; margin-bottom: 16px; }
.results-header h3 { font-size: 20px; }
.results-count { font-size: 14px; color: #9A9590; }
.result-group { margin-bottom: 24px; }
.group-title { font-size: 16px; font-weight: 600; margin-bottom: 12px; padding-bottom: 8px; border-bottom: 1px solid rgba(0,0,0,0.06); }
.result-list { display: flex; flex-direction: column; gap: 10px; }
.result-item { display: flex; gap: 14px; padding: 12px; background: #fff; border-radius: 14px; cursor: pointer; }
.result-item:hover { box-shadow: 0 4px 16px rgba(0,0,0,0.06); }
.result-img { width: 60px; height: 60px; border-radius: 12px; object-fit: cover; }
.result-info { display: flex; flex-direction: column; gap: 4px; }
.result-name { font-weight: 600; }
.result-meta { font-size: 13px; color: #9A9590; }

.no-results { text-align: center; padding: 60px; color: #9A9590; }
.no-results svg { opacity: 0.3; margin-bottom: 16px; }

.modules-section { margin-bottom: 24px; }
.modules-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px; }
.module-card { display: flex; align-items: center; gap: 14px; padding: 18px 20px; min-height: 76px; background: #fff; border-radius: 16px; border: 2px solid rgba(0,0,0,0.06); cursor: pointer; transition: all 0.3s; }
.module-card:hover { border-color: var(--mod-color); transform: translateY(-2px); }
.module-card.active { border-color: var(--mod-color); background: rgba(200,85,61,0.04); }
.module-card.active .module-name { color: var(--mod-color); }
.module-icon { font-size: 30px; }
.module-text { display: flex; flex-direction: column; gap: 2px; }
.module-name { font-size: 15px; font-weight: 600; }
.module-subtitle { font-size: 12px; color: #9A9590; }

.category-tabs { margin-bottom: 20px; }
.tabs-scroll { display: flex; gap: 8px; overflow-x: auto; scrollbar-width: none; }
.tabs-scroll::-webkit-scrollbar { display: none; }
.tab-item { padding: 8px 18px; border-radius: 100px; border: 1.5px solid rgba(0,0,0,0.08); background: #fff; font-size: 13px; cursor: pointer; white-space: nowrap; }
.tab-item:hover { border-color: var(--primary); color: var(--primary); }
.tab-item.active { background: var(--primary); border-color: var(--primary); color: #fff; }

.filter-bar { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 20px; }
.sort-tabs { display: inline-flex; gap: 4px; background: #fff; border-radius: 100px; padding: 4px; border: 1px solid rgba(0,0,0,0.06); }
.sort-btn { font-size: 13px; color: #9A9590; background: none; border: none; border-radius: 100px; padding: 6px 16px; cursor: pointer; }
.sort-btn:hover { color: #1A1614; }
.sort-btn.active { background: var(--primary); color: #fff; }

.view-switch { display: inline-flex; gap: 2px; background: #fff; border-radius: 100px; padding: 4px; border: 1px solid rgba(0,0,0,0.06); }
.view-btn { display: inline-flex; align-items: center; gap: 6px; font-size: 13px; color: #9A9590; background: none; border: none; border-radius: 100px; padding: 6px 14px; cursor: pointer; transition: all .2s; }
.view-btn:hover { color: #1A1614; }
.view-btn.active { background: var(--primary); color: #fff; }

.crowd-filter { display: inline-flex; align-items: center; gap: 6px; font-size: 12px; color: #5A5550; cursor: pointer; white-space: nowrap; }
.crowd-filter input { accent-color: var(--primary); cursor: pointer; }
.crowd-notice { margin: -8px 0 16px; font-size: 12px; color: #2A9D8F; }
.crowd-chip { display: inline-block; font-size: 11px; padding: 2px 8px; border-radius: 100px; white-space: nowrap; }
.crowd-chip.quiet { background: rgba(42,157,143,.12); color: #2A9D8F; }
.crowd-chip.moderate { background: rgba(242,143,59,.14); color: #C97B27; }
.crowd-chip.busy { background: rgba(200,85,61,.12); color: var(--primary); }
.nearby-filter { display: inline-flex; align-items: center; gap: 6px; font-size: 12px; color: #2A9D8F; cursor: pointer; white-space: nowrap; }
.nearby-filter input { accent-color: #2A9D8F; cursor: pointer; }
.nearby-notice { margin: -8px 0 16px; font-size: 12px; color: #2A9D8F; }
.nearby-error { margin: -8px 0 16px; font-size: 12px; color: #C8553D; }
.distance-chip { display: inline-block; font-size: 11px; padding: 2px 8px; border-radius: 100px; background: rgba(42,157,143,.12); color: #2A9D8F; white-space: nowrap; }

.map-filter-bar { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 12px; }
.map-filter-text { font-size: 13px; color: #9A9590; }
.map-filter-reset { font-size: 13px; color: var(--primary); background: none; border: none; cursor: pointer; }
.map-filter-reset:hover { text-decoration: underline; }
.map-layout { display: grid; grid-template-columns: minmax(0, 1fr) 320px; gap: 16px; align-items: start; }
.map-side-list { max-height: 520px; overflow-y: auto; display: flex; flex-direction: column; gap: 8px; padding-right: 4px; scrollbar-width: thin; }
.map-list-item { display: flex; align-items: center; gap: 10px; padding: 10px; background: #fff; border: 1px solid rgba(0,0,0,.05); border-radius: 14px; cursor: pointer; transition: all .2s; }
.map-list-item:hover { box-shadow: 0 4px 14px rgba(0,0,0,.07); }
.map-list-item.active { border-color: var(--primary); box-shadow: 0 0 0 2px rgba(200,85,61,.12); }
.map-list-item img { width: 48px; height: 48px; border-radius: 10px; object-fit: cover; flex-shrink: 0; }
.map-list-info { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 3px; }
.map-list-name { font-size: 14px; font-weight: 600; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.map-list-meta { font-size: 12px; color: #9A9590; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.map-list-go { font-size: 12px; color: var(--primary); background: none; border: none; cursor: pointer; flex-shrink: 0; }
.map-list-empty { text-align: center; padding: 60px 0; color: #9A9590; font-size: 14px; }

.content-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 18px; }
.card { background: #fff; border-radius: 20px; overflow: hidden; cursor: pointer; transition: all 0.35s; border: 1px solid rgba(0,0,0,0.04); }
.card:hover { transform: translateY(-6px); box-shadow: 0 16px 40px rgba(0,0,0,0.1); }
.card-img { position: relative; height: 180px; overflow: hidden; }
.card-img img { width: 100%; height: 100%; object-fit: cover; }
.card-badge { position: absolute; top: 12px; left: 12px; font-size: 11px; font-weight: 600; color: #fff; padding: 4px 12px; border-radius: 100px; }
.spot-badge { background: rgba(42,157,143,0.9); }
.food-badge { background: rgba(230,57,70,0.9); }
.culture-badge { background: rgba(123,104,238,0.9); }
.card-price { position: absolute; top: 12px; right: 12px; font-size: 12px; font-weight: 600; color: #fff; background: rgba(0,0,0,0.5); padding: 4px 10px; border-radius: 100px; }
.card-price.free { background: rgba(42,157,143,0.9); }
.card-body { padding: 16px 18px; }
.card-name { font-size: 16px; font-weight: 500; margin: 0 0 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.card-location { font-size: 13px; color: #9A9590; margin: 0 0 10px; }
.card-meta { display: flex; gap: 12px; }
.card-rating { font-weight: 600; color: #F28F3B; }
.card-count { font-size: 12px; color: #9A9590; }

.skeleton-card { pointer-events: none; }
.shimmer { background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%); background-size: 400px 100%; animation: shimmer 1.5s infinite; }
.skeleton-line { height: 14px; border-radius: 6px; margin-top: 12px; }
@keyframes shimmer { 0% { background-position: -200px 0; } 100% { background-position: 200px 0; } }

.empty-state { grid-column: 1 / -1; text-align: center; padding: 80px; color: #9A9590; }
.load-more { text-align: center; padding: 32px 0; }
.loading-spinner { display: flex; justify-content: center; gap: 10px; color: #9A9590; }
.spinner { width: 20px; height: 20px; border: 2px solid rgba(0,0,0,0.1); border-top-color: var(--primary); border-radius: 50%; animation: spin 0.8s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }
.no-more { color: #B0A8A0; font-size: 13px; }
.load-more-btn { padding: 10px 32px; border-radius: 100px; border: 1px solid rgba(0,0,0,0.1); background: #fff; cursor: pointer; }
.load-more-btn:hover { border-color: var(--primary); color: var(--primary); }

@media (max-width: 900px) {
  .content-grid { grid-template-columns: repeat(2, 1fr); }
  .map-layout { grid-template-columns: 1fr; }
  .map-side-list { max-height: 300px; }
}
@media (max-width: 640px) {
  .explore-page { padding: 0 16px 60px; }
  .modules-grid { gap: 10px; }
  .module-card { padding: 14px; min-height: 68px; gap: 10px; }
  .module-icon { font-size: 24px; }
  .content-grid { grid-template-columns: 1fr; }
}
</style>
