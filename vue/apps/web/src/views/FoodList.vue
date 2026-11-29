<template>
  <div class="food-list-page">
    <!-- 页头 -->
    <header class="page-head">
      <div class="head-label">
        <span class="label-line" />
        <span class="label-text">Food Discovery</span>
      </div>
      <h1 class="page-title">{{ t('page.foodTitle') }}</h1>
      <p class="page-desc">发现各地特色美食，开启味蕾之旅</p>
    </header>

    <!-- 智能筛选栏 -->
    <div class="filter-section">
      <!-- 搜索框 -->
      <div class="search-bar">
        <svg class="search-icon" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/>
        </svg>
        <input
          v-model="query.keyword"
          type="text"
          placeholder="搜索美食名称、城市..."
          @keyup.enter="doSearch"
        />
        <button v-if="query.keyword" class="clear-btn" @click="query.keyword = ''; doSearch()">×</button>
      </div>

      <!-- 城市标签 -->
      <div class="tag-row">
        <span class="tag-label">城市</span>
        <div class="tag-scroll">
          <button
            v-for="city in hotCities"
            :key="city"
            class="filter-tag"
            :class="{ active: query.city === city }"
            @click="toggleCity(city)"
          >
            {{ city }}
          </button>
        </div>
      </div>

      <!-- 快捷筛选 -->
      <div class="tag-row">
        <span class="tag-label">发现</span>
        <div class="tag-scroll">
          <button
            v-for="f in quickFilters"
            :key="f.value"
            class="filter-tag accent"
            :class="{ active: activeFilter === f.value }"
            @click="toggleFilter(f.value)"
          >
            <span class="tag-emoji">{{ f.icon }}</span>
            {{ f.label }}
          </button>
        </div>
      </div>

      <!-- 列表 / 地图切换 -->
      <div class="view-switch-row">
        <div class="view-switch" role="group" aria-label="视图切换">
          <button class="view-btn" :class="{ active: viewMode === 'list' }" @click="viewMode = 'list'">
            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="8" y1="6" x2="21" y2="6"/><line x1="8" y1="12" x2="21" y2="12"/><line x1="8" y1="18" x2="21" y2="18"/><line x1="3" y1="6" x2="3.01" y2="6"/><line x1="3" y1="12" x2="3.01" y2="12"/><line x1="3" y1="18" x2="3.01" y2="18"/></svg>
            列表
          </button>
          <button class="view-btn" :class="{ active: viewMode === 'map' }" @click="viewMode = 'map'">
            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="3 6 9 3 15 6 21 3 21 18 15 21 9 18 3 21 3 6"/><line x1="9" y1="3" x2="9" y2="18"/><line x1="15" y1="6" x2="15" y2="21"/></svg>
            地图
          </button>
          <button class="view-btn" :class="{ active: viewMode === 'rank' }" @click="viewMode = 'rank'">🏆 榜单</button>
        </div>
        <span class="view-hint" v-if="viewMode === 'map'">美食按首个关联景点定位</span>
      </div>
    </div>

    <!-- 地图视图：与瀑布流共用同一份筛选结果 -->
    <div v-if="viewMode === 'map'" class="map-view">
      <div class="map-filter-bar">
        <span class="map-filter-text">当前：{{ query.city || '全部城市' }} · {{ activeFilter ? filterLabel : '全部发现' }}<template v-if="query.keyword"> · {{ query.keyword }}</template></span>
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
            v-for="food in foods"
            :key="food.id"
            class="map-list-item"
            :class="{ active: activePoiId === poiKey('food', food.id) }"
            :data-poi-id="poiKey('food', food.id)"
            @click="onListItemSelect(food)"
          >
            <img :src="getImage(food)" :alt="food.name" loading="lazy" />
            <div class="map-list-info">
              <span class="map-list-name">{{ food.name }}</span>
              <span class="map-list-meta">{{ food.city || '特色美食' }}</span>
            </div>
            <button
              class="map-list-fav"
              :class="{ active: favSet.has(`food_${food.id}`) }"
              @click.stop="toggleFav(food)"
              aria-label="收藏"
            >♥</button>
            <button class="map-list-go" @click.stop="goDetail(food.id)">查看</button>
          </div>
          <div v-if="!loading && foods.length === 0" class="map-list-empty">暂无匹配结果</div>
        </div>
      </div>
    </div>

    <!-- 口碑榜单 -->
    <div v-else-if="viewMode === 'rank'" class="rank-view">
      <LeaderboardPanel type="food" :city="query.city" :cities="hotCities" :show-type-tabs="false" :limit="12" />
    </div>

    <!-- 双列瀑布流 -->
    <div class="masonry-container" ref="masonryRef" v-else>
      <div class="masonry-col" v-for="col in 2" :key="col">
        <div
          v-for="(food, idx) in getColumnFoods(col - 1)"
          :key="food.id"
          class="food-card"
          :class="{ 'card-tall': idx % 3 === 0 }"
          :style="{ animationDelay: `${(idx * 0.05)}s` }"
          @click="goDetail(food.id)"
        >
          <!-- 图片区 -->
          <div class="card-image-wrap">
            <img
              :src="getImage(food)"
              :alt="food.name"
              loading="lazy"
              @error="e => e.target.src = '/foods/placeholder.png'"
            />
            <!-- 城市角标 -->
            <span class="city-badge" v-if="food.city">{{ food.city }}</span>
            <!-- 收藏按钮 -->
            <button
              class="fav-btn"
              :class="{ active: favSet.has(`food_${food.id}`) }"
              @click.stop="toggleFav(food)"
              aria-label="收藏"
            >
              <svg width="18" height="18" viewBox="0 0 24 24" :fill="favSet.has(`food_${food.id}`) ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="2">
                <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
              </svg>
            </button>
          </div>

          <!-- 信息区 -->
          <div class="card-body">
            <h3 class="card-name">{{ food.name }}</h3>
            <p class="card-summary" v-if="food.summary">{{ truncate(food.summary, 50) }}</p>
            <div class="card-meta">
              <span class="meta-city" v-if="food.city">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/></svg>
                {{ food.city }}
              </span>
              <span class="meta-spots" v-if="food.relatedSpots?.length">
                关联 {{ food.relatedSpots.length }} 个景点
              </span>
            </div>
          </div>
        </div>
      </div>

      <!-- 骨架屏 -->
      <template v-if="loading && foods.length === 0">
        <div class="masonry-col" v-for="col in 2" :key="'sk-' + col">
          <div class="food-card skeleton" v-for="i in 4" :key="i">
            <div class="card-image-wrap"><div class="sk-img" /></div>
            <div class="card-body">
              <div class="sk-line w60" />
              <div class="sk-line w80" />
              <div class="sk-line w40" />
            </div>
          </div>
        </div>
      </template>
    </div>

    <!-- 加载更多 / 到底提示 -->
    <div class="load-more" v-if="foods.length > 0 && viewMode === 'list'">
      <div v-if="loading" class="loading-spinner">
        <div class="spinner" />
        <span>加载中...</span>
      </div>
      <div v-else-if="noMore" class="no-more">
        <span class="no-more-line" />
        <span>已经到底了</span>
        <span class="no-more-line" />
      </div>
      <button v-else class="load-more-btn" @click="loadMore">加载更多</button>
    </div>

    <!-- 空状态 -->
    <div v-if="viewMode === 'list' && !loading && foods.length === 0" class="empty-state">
      <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1">
        <path d="M18 8h1a4 4 0 0 1 0 8h-1"/><path d="M2 8h16v9a4 4 0 0 1-4 4H6a4 4 0 0 1-4-4V8z"/><line x1="6" y1="1" x2="6" y2="4"/><line x1="10" y1="1" x2="10" y2="4"/><line x1="14" y1="1" x2="14" y2="4"/>
      </svg>
      <h3>暂无美食数据</h3>
      <p>换个关键词试试？</p>
    </div>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, reactive, computed, watch, nextTick, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { searchFoods } from '@tourist/api/food'
import { addFavoriteItem, removeFavoriteItem, checkFavoriteItem } from '@tourist/api/favorite'
import { useUserStore } from '../stores/user'
import PoiMap from '../components/PoiMap.vue'
import LeaderboardPanel from '../components/LeaderboardPanel.vue'
import { buildPoiPoints, poiKey } from '../utils/poi'
import { ElMessage } from 'element-plus'
const { t } = useI18n()

const router = useRouter()
const userStore = useUserStore()

const foods = ref([])
const total = ref(0)
const loading = ref(false)
const noMore = ref(false)
const favSet = ref(new Set())
const activeFilter = ref('')

const viewMode = ref('list')
const activePoiId = ref(null)
const mapPoints = ref([])
const mapLoading = ref(false)
let mapRefreshSeq = 0

const hotCities = ['北京', '杭州', '成都', '重庆', '西安', '三亚', '丽江', '厦门']

const quickFilters = [
  { icon: '🔥', label: '热门必吃', value: 'hot' },
  { icon: '📸', label: '拍照圣地', value: 'photo' },
  { icon: '💰', label: '人均50以下', value: 'cheap' },
  { icon: '🍜', label: '地方小吃', value: 'snack' }
]

const query = reactive({
  keyword: '',
  city: '',
  pageNum: 1,
  pageSize: 20
})

const filterLabel = computed(() => quickFilters.find(f => f.value === activeFilter.value)?.label || '')

// 双列分配
function getColumnFoods(colIdx) {
  return foods.value.filter((_, i) => i % 2 === colIdx)
}

function getImage(food) {
  const imgs = parseImages(food.images)
  return imgs[0] || '/foods/placeholder.png'
}

function truncate(text, len) {
  if (!text) return ''
  return text.length > len ? text.slice(0, len) + '...' : text
}

function parseImages(images) {
  if (!images) return []
  if (Array.isArray(images)) return images
  try {
    const p = JSON.parse(images)
    return Array.isArray(p) ? p : []
  } catch { return [] }
}

// 数据获取
async function fetchFoods(append = false) {
  loading.value = true
  try {
    const res = await searchFoods(query)
    const rows = res.data?.rows || res.data || []
    if (append) {
      foods.value = [...foods.value, ...rows]
    } else {
      foods.value = rows
    }
    total.value = res.data?.total || 0
    noMore.value = foods.value.length >= total.value
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

function loadMore() {
  if (loading.value || noMore.value) return
  query.pageNum++
  fetchFoods(true)
}

function doSearch() {
  query.pageNum = 1
  noMore.value = false
  activePoiId.value = null
  fetchFoods()
}

// 地图点位由当前筛选结果派生，筛选/分页变化后自动刷新
async function refreshMapPoints() {
  if (viewMode.value !== 'map') return
  const seq = ++mapRefreshSeq
  mapLoading.value = true
  try {
    const points = await buildPoiPoints(foods.value, 'food')
    if (seq === mapRefreshSeq) mapPoints.value = points
  } catch (e) {
    console.error('Map points error:', e)
    if (seq === mapRefreshSeq) mapPoints.value = []
  } finally {
    if (seq === mapRefreshSeq) mapLoading.value = false
  }
}
watch([viewMode, foods], refreshMapPoints)

function scrollSideListTo(foodId) {
  nextTick(() => {
    const el = document.querySelector(`[data-poi-id="${poiKey('food', foodId)}"]`)
    if (el) el.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
  })
}

// 地图 → 列表：点击 marker 高亮并滚动到对应卡片
function onMapSelect(point) {
  activePoiId.value = point.id
  scrollSideListTo(point.rawId)
}

// 列表 → 地图：点击卡片定位并高亮对应 marker
function onListItemSelect(food) {
  activePoiId.value = poiKey('food', food.id)
}

function resetFilters() {
  query.keyword = ''
  query.city = ''
  activeFilter.value = ''
  doSearch()
}

function toggleCity(city) {
  query.city = query.city === city ? '' : city
  doSearch()
}

function toggleFilter(val) {
  activeFilter.value = activeFilter.value === val ? '' : val
  query.keyword = activeFilter.value ? quickFilters.find(f => f.value === val)?.label || '' : ''
  doSearch()
}

function goDetail(id) {
  router.push(`/foods/${id}`)
}

// 收藏
async function toggleFav(food) {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }
  const key = `food_${food.id}`
  try {
    if (favSet.value.has(key)) {
      await removeFavoriteItem('food', food.id)
      favSet.value.delete(key)
      ElMessage.success('已取消收藏')
    } else {
      await addFavoriteItem({ itemType: 'food', itemId: food.id })
      favSet.value.add(key)
      ElMessage.success('已收藏')
    }
    // 触发响应式
    favSet.value = new Set(favSet.value)
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

async function loadFavStatus() {
  if (!userStore.isLoggedIn) return
  for (const food of foods.value) {
    try {
      const res = await checkFavoriteItem('food', food.id)
      if (res.data?.favorited) favSet.value.add(`food_${food.id}`)
    } catch { /* ignore */ }
  }
  favSet.value = new Set(favSet.value)
}

// 无限滚动
function onScroll() {
  const scrollH = document.documentElement.scrollHeight
  const scrollTop = document.documentElement.scrollTop
  const clientH = document.documentElement.clientHeight
  if (scrollTop + clientH >= scrollH - 200) {
    loadMore()
  }
}

onMounted(() => {
  fetchFoods()
  window.addEventListener('scroll', onScroll, { passive: true })
})

onUnmounted(() => {
  window.removeEventListener('scroll', onScroll)
})
</script>

<style scoped>
@keyframes revealUp {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}

@keyframes shimmer {
  0% { background-position: -200px 0; }
  100% { background-position: 200px 0; }
}

.food-list-page {
  --primary: #C8553D;
  --accent: #F28F3B;
  --font-display: 'DM Serif Display', 'Noto Serif SC', Georgia, serif;
  --font-body: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  max-width: 900px;
  margin: 0 auto;
  padding: 0 24px 80px;
}

/* ===== 页头 ===== */
.page-head { padding-top: 32px; margin-bottom: 28px; animation: revealUp 0.5s both; }
.head-label { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; }
.label-line { width: 28px; height: 2px; background: var(--accent); border-radius: 1px; }
.label-text { font-family: var(--font-body); font-size: 12px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.18em; color: var(--accent); }
.page-title { font-family: var(--font-display); font-size: clamp(26px, 4vw, 36px); font-weight: 500; color: #1A1614; margin: 0 0 6px; }
.page-desc { font-family: var(--font-body); font-size: 15px; color: #9A9590; }

/* ===== 筛选栏 ===== */
.filter-section { margin-bottom: 28px; animation: revealUp 0.5s 0.05s both; }

.search-bar {
  display: flex; align-items: center; gap: 10px;
  background: #fff; border: 1px solid rgba(0,0,0,0.08); border-radius: 14px;
  padding: 10px 16px; margin-bottom: 16px; transition: border-color 0.2s;
}
.search-bar:focus-within { border-color: var(--primary); box-shadow: 0 0 0 3px rgba(200,85,61,0.08); }
.search-icon { color: #9A9590; flex-shrink: 0; }
.search-bar input { flex: 1; border: none; outline: none; font-family: var(--font-body); font-size: 14px; color: #1A1614; background: transparent; }
.search-bar input::placeholder { color: #B0A8A0; }
.clear-btn { background: none; border: none; font-size: 18px; color: #9A9590; cursor: pointer; padding: 0 4px; }

.tag-row { display: flex; align-items: flex-start; gap: 10px; margin-bottom: 12px; }
.tag-label { font-family: var(--font-body); font-size: 12px; font-weight: 600; color: #9A9590; padding-top: 7px; flex-shrink: 0; min-width: 32px; }
.tag-scroll { display: flex; gap: 8px; flex-wrap: wrap; }

.filter-tag {
  font-family: var(--font-body); font-size: 13px; font-weight: 500;
  padding: 6px 14px; border-radius: 100px; border: 1px solid rgba(0,0,0,0.08);
  background: #fff; color: #5A5550; cursor: pointer; transition: all 0.2s;
  white-space: nowrap; display: inline-flex; align-items: center; gap: 4px;
}
.filter-tag:hover { border-color: var(--primary); color: var(--primary); }
.filter-tag.active { background: var(--primary); color: #fff; border-color: var(--primary); }
.filter-tag.accent.active { background: #1A1614; border-color: #1A1614; }
.tag-emoji { font-size: 14px; }

/* ===== 视图切换 / 地图 ===== */
.view-switch-row { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
.view-switch { display: inline-flex; gap: 2px; background: #fff; border-radius: 100px; padding: 4px; border: 1px solid rgba(0,0,0,0.08); }
.view-btn {
  display: inline-flex; align-items: center; gap: 6px;
  font-family: var(--font-body); font-size: 13px; font-weight: 500;
  color: #9A9590; background: none; border: none; border-radius: 100px;
  padding: 6px 14px; cursor: pointer; transition: all .2s;
}
.view-btn:hover { color: #1A1614; }
.view-btn.active { background: var(--primary); color: #fff; }
.view-hint { font-family: var(--font-body); font-size: 12px; color: #B0A8A0; }

.map-view { animation: revealUp 0.5s 0.1s both; }
.map-filter-bar { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 12px; }
.map-filter-text { font-family: var(--font-body); font-size: 13px; color: #9A9590; }
.map-filter-reset { font-family: var(--font-body); font-size: 13px; color: var(--primary); background: none; border: none; cursor: pointer; }
.map-filter-reset:hover { text-decoration: underline; }
.map-layout { display: grid; grid-template-columns: minmax(0, 1fr) 280px; gap: 16px; align-items: start; }
.map-side-list { max-height: 520px; overflow-y: auto; display: flex; flex-direction: column; gap: 8px; padding-right: 4px; scrollbar-width: thin; }
.map-list-item {
  display: flex; align-items: center; gap: 8px; padding: 8px;
  background: #fff; border: 1px solid rgba(0,0,0,.05); border-radius: 14px;
  cursor: pointer; transition: all .2s;
}
.map-list-item:hover { box-shadow: 0 4px 14px rgba(0,0,0,.07); }
.map-list-item.active { border-color: var(--primary); box-shadow: 0 0 0 2px rgba(200,85,61,.12); }
.map-list-item img { width: 44px; height: 44px; border-radius: 10px; object-fit: cover; flex-shrink: 0; }
.map-list-info { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
.map-list-name { font-family: var(--font-display); font-size: 14px; color: #1A1614; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.map-list-meta { font-family: var(--font-body); font-size: 12px; color: #9A9590; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.map-list-fav { font-size: 16px; color: #D8D2CB; background: none; border: none; cursor: pointer; flex-shrink: 0; }
.map-list-fav.active { color: #E63946; }
.map-list-go { font-family: var(--font-body); font-size: 12px; color: var(--primary); background: none; border: none; cursor: pointer; flex-shrink: 0; }
.map-list-empty { text-align: center; padding: 60px 0; color: #9A9590; font-family: var(--font-body); font-size: 14px; }

/* ===== 瀑布流 ===== */
.masonry-container {
  display: flex; gap: 16px; animation: revealUp 0.5s 0.1s both;
}
.masonry-col { flex: 1; display: flex; flex-direction: column; gap: 16px; }

.food-card {
  background: #fff; border-radius: 16px; overflow: hidden;
  border: 1px solid rgba(0,0,0,0.04); cursor: pointer;
  transition: transform 0.3s, box-shadow 0.3s;
  animation: revealUp 0.5s both;
}
.food-card:hover { transform: translateY(-4px); box-shadow: 0 12px 32px rgba(0,0,0,0.08); }

.card-image-wrap {
  position: relative; overflow: hidden;
  aspect-ratio: 4/3;
}
.food-card.card-tall .card-image-wrap { aspect-ratio: 3/4; }
.card-image-wrap img {
  width: 100%; height: 100%; object-fit: cover;
  transition: transform 0.4s;
}
.food-card:hover .card-image-wrap img { transform: scale(1.05); }

.city-badge {
  position: absolute; top: 10px; left: 10px;
  font-family: var(--font-body); font-size: 11px; font-weight: 600;
  padding: 3px 10px; border-radius: 100px;
  background: rgba(0,0,0,0.5); color: #fff; backdrop-filter: blur(8px);
}

.fav-btn {
  position: absolute; top: 10px; right: 10px;
  width: 36px; height: 36px; border-radius: 50%;
  background: rgba(255,255,255,0.9); border: none; cursor: pointer;
  display: flex; align-items: center; justify-content: center;
  color: #9A9590; transition: all 0.3s; backdrop-filter: blur(8px);
}
.fav-btn:hover, .fav-btn.active { color: #E63946; transform: scale(1.1); }
.fav-btn.active { animation: heartBeat 0.4s; }

@keyframes heartBeat {
  0% { transform: scale(1); }
  25% { transform: scale(1.3); }
  50% { transform: scale(0.95); }
  100% { transform: scale(1); }
}

.card-body { padding: 14px 16px; }
.card-name {
  font-family: var(--font-display); font-size: 16px; font-weight: 500;
  color: #1A1614; margin: 0 0 6px; line-height: 1.3;
}
.card-summary {
  font-family: var(--font-body); font-size: 13px; color: #9A9590;
  line-height: 1.5; margin: 0 0 8px;
}
.card-meta {
  display: flex; align-items: center; gap: 12px;
  font-family: var(--font-body); font-size: 12px; color: #B0A8A0;
}
.meta-city { display: inline-flex; align-items: center; gap: 3px; }
.meta-spots { color: var(--primary); font-weight: 500; }

/* ===== 骨架屏 ===== */
.skeleton { pointer-events: none; }
.sk-img {
  width: 100%; height: 100%;
  background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%);
  background-size: 400px 100%; animation: shimmer 1.5s infinite;
}
.sk-line {
  height: 14px; border-radius: 6px; margin-bottom: 8px;
  background: linear-gradient(90deg, #f0f0f0 25%, #e0e0e0 50%, #f0f0f0 75%);
  background-size: 400px 100%; animation: shimmer 1.5s infinite;
}
.sk-line.w60 { width: 60%; }
.sk-line.w80 { width: 80%; }
.sk-line.w40 { width: 40%; }

/* ===== 加载更多 ===== */
.load-more { text-align: center; padding: 32px 0; }
.loading-spinner { display: flex; align-items: center; justify-content: center; gap: 10px; color: #9A9590; font-family: var(--font-body); font-size: 14px; }
.spinner {
  width: 20px; height: 20px; border: 2px solid rgba(0,0,0,0.1);
  border-top-color: var(--primary); border-radius: 50%;
  animation: spin 0.8s linear infinite;
}
@keyframes spin { to { transform: rotate(360deg); } }

.no-more {
  display: flex; align-items: center; justify-content: center; gap: 12px;
  font-family: var(--font-body); font-size: 13px; color: #B0A8A0;
}
.no-more-line { width: 40px; height: 1px; background: rgba(0,0,0,0.08); }

.load-more-btn {
  font-family: var(--font-body); font-size: 14px; font-weight: 600;
  padding: 10px 32px; border-radius: 100px; border: 1px solid rgba(0,0,0,0.1);
  background: #fff; color: #1A1614; cursor: pointer; transition: all 0.2s;
}
.load-more-btn:hover { border-color: var(--primary); color: var(--primary); }

/* ===== 空状态 ===== */
.empty-state {
  text-align: center; padding: 80px 20px; color: #9A9590;
}
.empty-state svg { opacity: 0.25; margin-bottom: 16px; }
.empty-state h3 { font-family: var(--font-display); font-size: 20px; color: #1A1614; margin: 0 0 8px; }
.empty-state p { font-family: var(--font-body); font-size: 14px; }

/* ===== 响应式 ===== */
@media (max-width: 640px) {
  .food-list-page { padding: 0 16px 60px; }
  .map-layout { grid-template-columns: 1fr; }
  .map-side-list { max-height: 300px; }
  .masonry-container { gap: 12px; }
  .card-body { padding: 10px 12px; }
  .card-name { font-size: 14px; }
  .food-card.card-tall .card-image-wrap { aspect-ratio: 4/3; }
}
</style>
