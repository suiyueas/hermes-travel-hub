<template>
  <div class="spot-explore-page">
    <!-- ===== 页面头部（与文化/美食页统一） ===== -->
    <header class="page-hero">
      <div class="hero-content">
        <button class="back-home-btn" @click="router.push('/')" title="返回首页">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="19" y1="12" x2="5" y2="12"/><polyline points="12 19 5 12 12 5"/></svg>
          返回首页
        </button>
        <div class="hero-label">
          <span class="label-line"></span>
          <span class="label-text">Scenic Exploration</span>
        </div>
        <h1 class="hero-title">{{ t('page.hotSpots') }}</h1>
        <p class="hero-desc">发现山水人文，规划属于你的精彩旅程</p>
      </div>
      <div class="hero-stats" v-if="total > 0">
        <div class="stat-item">
          <span class="stat-num">{{ total }}</span>
          <span class="stat-label">处精选景点</span>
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

    <!-- ===== 筛选栏（单行白底卡片） ===== -->
    <div class="filter-bar">
      <div class="filter-left">
        <select v-model="query.city" class="filter-select" @change="doSearch">
          <option value="">全部城市</option>
          <option v-for="c in hotCities" :key="c" :value="c">{{ c }}</option>
        </select>
        <select v-model="sortBy" class="filter-select" @change="doSearch">
          <option value="default">综合排序</option>
          <option value="rating">评分优先</option>
          <option value="quiet">人少优先</option>
          <option value="newest">最新收录</option>
        </select>
        <label class="crowd-check" title="基于近 30 天点评/游记时间戳与节假日规则估算，非实时人流">
          <input type="checkbox" v-model="avoidCrowd" @change="doSearch" /> 避开人潮
        </label>
      </div>

      <div class="filter-right">
        <div class="view-switch" role="group" aria-label="视图切换">
          <button class="view-btn" :class="{ active: viewMode === 'list' }" @click="viewMode = 'list'" title="列表">
            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="8" y1="6" x2="21" y2="6"/><line x1="8" y1="12" x2="21" y2="12"/><line x1="8" y1="18" x2="21" y2="18"/><line x1="3" y1="6" x2="3.01" y2="6"/><line x1="3" y1="12" x2="3.01" y2="12"/><line x1="3" y1="18" x2="3.01" y2="18"/></svg>
          </button>
          <button class="view-btn" :class="{ active: viewMode === 'map' }" @click="viewMode = 'map'" title="地图">
            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="3 6 9 3 15 6 21 3 21 18 15 21 9 18 3 21 3 6"/><line x1="9" y1="3" x2="9" y2="18"/><line x1="15" y1="6" x2="15" y2="21"/></svg>
          </button>
          <button class="view-btn" :class="{ active: viewMode === 'rank' }" @click="viewMode = 'rank'" title="榜单">🏆</button>
        </div>
        <div class="search-box">
          <svg class="search-icon" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
          <input v-model="query.keyword" class="search-input" placeholder="搜索景点名称、城市..." @keyup.enter="doSearch" />
          <button v-if="query.keyword" class="search-clear" @click="query.keyword = ''; doSearch"><svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg></button>
        </div>
        <button class="search-btn" @click="doSearch">搜索</button>
      </div>
    </div>

    <p v-if="avoidCrowd" class="crowd-notice">拥挤指数为规则估算，不代表实时人流；数据来自近 30 天点评与游记时间戳。</p>

    <!-- ===== 地图视图 ===== -->
    <div v-if="viewMode === 'map'" class="map-view">
      <PoiMap
        :points="mapPoints"
        :active-id="activePoiId"
        height="520px"
        :empty-text="mapLoading ? '正在解析坐标...' : '当前筛选结果暂无坐标数据'"
        @select="p => { activePoiId = p.id }"
      />
    </div>

    <!-- ===== 口碑榜单 ===== -->
    <div v-else-if="viewMode === 'rank'" class="rank-view">
      <LeaderboardPanel type="spot" :city="query.city" :cities="hotCities" :show-type-tabs="false" :limit="12" />
    </div>

    <!-- ===== 三列网格 ===== -->
    <div v-else class="spot-grid">
      <template v-if="loading">
        <div v-for="i in 6" :key="i" class="spot-card skeleton-card">
          <div class="card-img shimmer"></div>
          <div class="card-body"><div class="skeleton-line shimmer"></div></div>
        </div>
      </template>
      <div
        v-for="(item, idx) in spots"
        :key="item.id"
        class="spot-card"
        :style="{ '--ci': idx }"
        @click="router.push(`/spots/${item.id}`)"
      >
        <div class="card-img">
          <img :src="getImage(item)" :alt="item.name" loading="lazy" @error="e => e.target.src = '/images/placeholder.png'" />
          <span class="card-badge spot-badge">{{ item.category || '景点' }}</span>
          <span v-if="item.ticketPrice !== undefined" class="card-price" :class="{ free: item.ticketPrice === 0 }">{{ item.ticketPrice === 0 ? '免费' : '¥' + item.ticketPrice }}</span>
          <button
            class="fav-btn"
            :class="{ active: favSet.has(`spot_${item.id}`) }"
            @click.stop="toggleFav(item)"
            aria-label="收藏"
          >♥</button>
        </div>
        <div class="card-body">
          <h3 class="card-name">{{ item.name }}</h3>
          <p class="card-location">{{ item.city }}</p>
          <div class="card-meta">
            <span v-if="item.rating" class="card-rating">★ {{ item.rating.toFixed(1) }}</span>
            <span class="card-count">{{ item.reviewCount || item.visitCount || 0 }} 评价</span>
            <span v-if="item.crowdIndex !== undefined" class="crowd-chip" :class="crowdClass(item.crowdIndex)">拥挤 {{ item.crowdIndex }}</span>
          </div>
        </div>
      </div>
      <div v-if="!loading && spots.length === 0" class="empty-state">暂无符合条件的景点</div>
    </div>

    <!-- 加载更多 -->
    <div class="load-more" v-if="spots.length > 0 && viewMode === 'list'">
      <div v-if="loading" class="loading-spinner"><div class="spinner"></div><span>加载中...</span></div>
      <div v-else-if="noMore" class="no-more"><span>已经到底了</span></div>
      <button v-else class="load-more-btn" @click="loadMore">加载更多</button>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { searchSpots } from '@tourist/api/spot'
import { addFavoriteItem, removeFavoriteItem, checkFavoriteItem } from '@tourist/api/favorite'
import { useUserStore } from '../stores/user'
import PoiMap from '../components/PoiMap.vue'
import LeaderboardPanel from '../components/LeaderboardPanel.vue'
import { buildPoiPoints } from '../utils/poi'
import { ElMessage } from 'element-plus'

const { t } = useI18n()
const router = useRouter()
const userStore = useUserStore()

const spots = ref([])
const total = ref(0)
const loading = ref(false)
const noMore = ref(false)
const favSet = ref(new Set())
const viewMode = ref('list')
const activePoiId = ref(null)
const mapPoints = ref([])
const mapLoading = ref(false)
const avoidCrowd = ref(false)
let mapRefreshSeq = 0

const hotCities = ['北京', '上海', '杭州', '成都', '重庆', '西安', '三亚', '丽江', '厦门', '苏州', '广州', '南京']

const categories = [
  { value: '', label: '全部', icon: '🌏' },
  { value: '自然风光', label: '自然风光', icon: '🏔️' },
  { value: '历史古迹', label: '历史古迹', icon: '🏛️' },
  { value: '亲子游', label: '亲子游', icon: '👨‍👩‍👧' },
  { value: '海岛度假', label: '海岛度假', icon: '🏖️' },
  { value: '城市探索', label: '城市探索', icon: '🏙️' },
  { value: '户外冒险', label: '户外冒险', icon: '🥾' },
  { value: '文化体验', label: '文化体验', icon: '🎭' }
]

const query = reactive({ keyword: '', city: '', category: '', sortBy: '', pageNum: 1, pageSize: 12 })
const sortBy = computed({
  get: () => query.sortBy || 'default',
  set: v => { query.sortBy = v === 'default' ? '' : v }
})

function getImage(item) {
  try {
    const imgs = typeof item.images === 'string' ? JSON.parse(item.images) : item.images
    return Array.isArray(imgs) && imgs[0] ? imgs[0] : '/images/placeholder.png'
  } catch { return '/images/placeholder.png' }
}

function crowdClass(index) {
  return index < 30 ? 'quiet' : index < 60 ? 'moderate' : 'busy'
}

function selectCategory(cat) {
  query.category = query.category === cat ? '' : cat
  doSearch()
}

async function loadData(append = false) {
  loading.value = true
  try {
    const params = {
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      category: query.category,
      city: query.city,
      keyword: query.keyword,
      sortBy: query.sortBy || undefined,
      maxCrowd: avoidCrowd.value ? 40 : undefined
    }
    const res = await searchSpots(params)
    const rows = res.data?.rows || res.data?.records || res.data || []
    spots.value = append ? [...spots.value, ...rows] : rows
    total.value = res.data?.total || 0
    noMore.value = spots.value.length >= total.value
    if (userStore.isLoggedIn) await loadFavStates()
  } catch (e) {
    console.error('Load spots error:', e)
    if (!append) spots.value = []
  } finally {
    loading.value = false
  }
}

function doSearch() {
  query.pageNum = 1
  noMore.value = false
  activePoiId.value = null
  loadData()
}

function loadMore() {
  if (loading.value || noMore.value) return
  query.pageNum++
  loadData(true)
}

async function loadFavStates() {
  const entries = await Promise.all(spots.value.map(async s => {
    try { const r = await checkFavoriteItem('spot', s.id); return [`spot_${s.id}`, r.data === true] } catch { return [`spot_${s.id}`, false] }
  }))
  favSet.value = new Set(entries.filter(e => e[1]).map(e => e[0]))
}

async function toggleFav(item) {
  if (!userStore.isLoggedIn) { ElMessage.info('登录后即可收藏'); return }
  const key = `spot_${item.id}`
  const has = favSet.value.has(key)
  try {
    if (has) { await removeFavoriteItem('spot', item.id); favSet.value.delete(key) }
    else { await addFavoriteItem({ itemType: 'spot', itemId: item.id }); favSet.value.add(key) }
    favSet.value = new Set(favSet.value)
  } catch { ElMessage.error('操作失败') }
}

async function refreshMapPoints() {
  if (viewMode.value !== 'map') return
  const seq = ++mapRefreshSeq
  mapLoading.value = true
  try {
    const points = await buildPoiPoints(spots.value, 'spot')
    if (seq === mapRefreshSeq) mapPoints.value = points
  } catch { if (seq === mapRefreshSeq) mapPoints.value = [] }
  finally { if (seq === mapRefreshSeq) mapLoading.value = false }
}
watch([viewMode, spots], refreshMapPoints)
onMounted(loadData)
</script>

<style scoped>
@keyframes revealUp { from { opacity: 0; transform: translateY(18px); } to { opacity: 1; transform: translateY(0); } }
@keyframes shimmer { 0% { background-position: -200px 0; } 100% { background-position: 200px 0; } }

.spot-explore-page {
  --primary: #C8553D;
  --font-display: 'DM Serif Display', 'Noto Serif SC', Georgia, serif;
  --font-body: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  max-width: 1280px; margin: 0 auto; padding: 0 40px 80px;
}
.page-hero { display: flex; justify-content: space-between; align-items: flex-end; padding: 40px 0 28px; border-bottom: 1px solid rgba(0,0,0,.07); margin-bottom: 24px; animation: revealUp .5s both; }
.hero-content { flex: 1; }
.back-home-btn {
  display: inline-flex; align-items: center; gap: 6px; padding: 6px 14px;
  border: 1px solid rgba(0,0,0,.1); border-radius: 100px; background: #fff;
  font-family: var(--font-body); font-size: 13px; color: #5A5550;
  cursor: pointer; margin-bottom: 14px; transition: all .2s;
}
.back-home-btn:hover { border-color: var(--primary); color: var(--primary); }
.hero-label { display: flex; align-items: center; gap: 10px; margin-bottom: 10px; }
.label-line { width: 32px; height: 2px; background: var(--primary); }
.label-text { font-family: var(--font-body); font-size: 12px; letter-spacing: .15em; text-transform: uppercase; color: var(--primary); }
.hero-title { font-family: var(--font-display); font-size: 36px; font-weight: 600; color: #1A1614; margin: 0 0 8px; }
.hero-desc { font-family: var(--font-body); font-size: 15px; color: #8A8580; margin: 0; }
.hero-stats { display: flex; gap: 24px; }
.stat-item { text-align: center; }
.stat-num { display: block; font-family: var(--font-display); font-size: 28px; font-weight: 600; color: var(--primary); }
.stat-label { font-family: var(--font-body); font-size: 12px; color: #8A8580; }

.category-nav { margin-bottom: 24px; overflow-x: auto; animation: revealUp .5s .05s both; }
.nav-scroll { display: flex; gap: 10px; padding-bottom: 4px; }
.nav-item { display: flex; align-items: center; gap: 6px; padding: 10px 20px; border: 1px solid rgba(0,0,0,.08); border-radius: 100px; background: #fff; font-family: var(--font-body); font-size: 14px; color: #4A4540; cursor: pointer; transition: all .25s; white-space: nowrap; }
.nav-item:hover { border-color: var(--primary); color: var(--primary); }
.nav-item.active { background: var(--primary); border-color: var(--primary); color: #fff; }
.nav-icon { font-size: 16px; }

.filter-bar { display: flex; justify-content: space-between; align-items: center; gap: 16px; margin-bottom: 24px; padding: 16px 20px; background: #fff; border-radius: 14px; box-shadow: 0 2px 12px rgba(0,0,0,.04); animation: revealUp .5s .1s both; flex-wrap: wrap; }
.filter-left { display: flex; gap: 12px; align-items: center; flex-wrap: wrap; }
.filter-select { padding: 8px 32px 8px 14px; border: 1px solid rgba(0,0,0,.1); border-radius: 8px; font-family: var(--font-body); font-size: 13px; color: #4A4540; background: #fff; cursor: pointer; appearance: none; background-image: url("data:image/svg+xml,%3Csvg width='10' height='6' viewBox='0 0 10 6' fill='none' xmlns='http://www.w3.org/2000/svg'%3E%3Cpath d='M1 1L5 5L9 1' stroke='%238A8580' stroke-width='1.5' stroke-linecap='round'/%3E%3C/svg%3E"); background-repeat: no-repeat; background-position: right 12px center; }
.crowd-check { display: inline-flex; align-items: center; gap: 6px; font-family: var(--font-body); font-size: 13px; color: #5A5550; cursor: pointer; }
.crowd-check input { accent-color: var(--primary); }
.filter-right { display: flex; align-items: center; gap: 10px; flex: 1; justify-content: flex-end; }
.view-switch { display: inline-flex; gap: 2px; background: #FAF9F7; border-radius: 100px; padding: 4px; border: 1px solid rgba(0,0,0,.07); }
.view-btn { padding: 6px 12px; border: none; background: none; border-radius: 100px; font-family: var(--font-body); font-size: 13px; color: #9A9590; cursor: pointer; }
.view-btn:hover { color: #1A1614; }
.view-btn.active { background: var(--primary); color: #fff; }
.search-box { display: flex; align-items: center; gap: 8px; flex: 1; max-width: 320px; background: #FAF9F7; border: 1px solid rgba(0,0,0,.08); border-radius: 8px; padding: 8px 12px; }
.search-box:focus-within { border-color: var(--primary); box-shadow: 0 0 0 3px rgba(200,85,61,.08); }
.search-icon { color: #9A9590; flex-shrink: 0; }
.search-input { flex: 1; min-width: 0; border: none; outline: none; background: transparent; font-family: var(--font-body); font-size: 13px; color: #1A1614; }
.search-input::placeholder { color: #B0A8A0; }
.search-clear { background: none; border: none; cursor: pointer; color: #9A9590; padding: 0; display: flex; }
.search-btn { padding: 8px 20px; border: none; border-radius: 8px; background: var(--primary); color: #fff; font-family: var(--font-body); font-size: 13px; cursor: pointer; white-space: nowrap; }
.search-btn:hover { background: #B9472F; }
.crowd-notice { font-family: var(--font-body); font-size: 12px; color: #2A9D8F; margin: -12px 0 16px; }

.spot-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 20px; animation: revealUp .5s .15s both; }
.spot-card { background: #fff; border: 1px solid rgba(0,0,0,.05); border-radius: 14px; overflow: hidden; cursor: pointer; transition: transform .2s, box-shadow .2s; animation: revealUp .4s both; animation-delay: calc(var(--ci) * 0.04s); }
.spot-card:hover { transform: translateY(-4px); box-shadow: 0 12px 32px rgba(0,0,0,.08); }
.card-img { position: relative; aspect-ratio: 4/3; overflow: hidden; background: #eee; }
.card-img img { width: 100%; height: 100%; object-fit: cover; transition: transform .3s; }
.spot-card:hover .card-img img { transform: scale(1.05); }
.card-badge { position: absolute; top: 10px; left: 10px; padding: 4px 10px; border-radius: 100px; font-size: 11px; color: #fff; background: rgba(42,157,143,.9); }
.card-price { position: absolute; top: 10px; right: 10px; padding: 4px 10px; border-radius: 100px; font-size: 12px; font-weight: 700; color: #fff; background: rgba(200,85,61,.9); }
.card-price.free { background: rgba(42,157,143,.9); }
.fav-btn { position: absolute; bottom: 10px; right: 10px; width: 32px; height: 32px; border: none; border-radius: 50%; background: rgba(255,255,255,.92); color: #D8D2CB; font-size: 16px; cursor: pointer; display: flex; align-items: center; justify-content: center; }
.fav-btn:hover, .fav-btn.active { color: #E63946; }
.card-body { padding: 14px 16px; }
.card-name { font-family: var(--font-display); font-size: 17px; font-weight: 600; color: #1A1614; margin: 0 0 4px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.card-location { font-family: var(--font-body); font-size: 12px; color: #9A9590; margin: 0 0 10px; }
.card-meta { display: flex; gap: 10px; flex-wrap: wrap; align-items: center; font-family: var(--font-body); font-size: 12px; color: #9A9590; }
.card-rating { color: #F28F3B; font-weight: 600; }
.crowd-chip.quiet { color: #2A9D8F; }
.crowd-chip.moderate { color: #C97B27; }
.crowd-chip.busy { color: #C8553D; }
.skeleton-card { pointer-events: none; }
.shimmer { background: linear-gradient(90deg, #f0f0f0 25%, #e4e4e4 50%, #f0f0f0 75%); background-size: 200px 100%; animation: shimmer 1.4s infinite; }
.skeleton-line { height: 14px; border-radius: 6px; margin-bottom: 8px; }
.empty-state { grid-column: 1 / -1; text-align: center; padding: 60px 0; color: #9A9590; font-family: var(--font-body); font-size: 14px; }
.load-more { text-align: center; padding: 32px 0; }
.loading-spinner { display: flex; align-items: center; justify-content: center; gap: 10px; color: #9A9590; font-family: var(--font-body); font-size: 14px; }
.spinner { width: 20px; height: 20px; border: 2px solid rgba(200,85,61,.2); border-top-color: var(--primary); border-radius: 50%; animation: spin .8s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }
.no-more { font-family: var(--font-body); font-size: 13px; color: #B0A8A0; }
.load-more-btn { padding: 10px 28px; border-radius: 100px; border: 1px solid rgba(0,0,0,.12); background: #fff; font-family: var(--font-body); font-size: 14px; color: #1A1614; cursor: pointer; }
.load-more-btn:hover { border-color: var(--primary); color: var(--primary); }
.map-view { animation: revealUp .4s both; }
.rank-view { animation: revealUp .4s both; }

@media (max-width: 1024px) { .spot-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
@media (max-width: 640px) {
  .spot-explore-page { padding: 0 16px 60px; }
  .page-hero { flex-direction: column; align-items: flex-start; padding-top: 28px; }
  .hero-title { font-size: 26px; }
  .filter-bar { padding: 12px; }
  .filter-right { justify-content: flex-start; }
  .search-box { max-width: none; }
  .spot-grid { grid-template-columns: 1fr; gap: 12px; }
}
</style>
