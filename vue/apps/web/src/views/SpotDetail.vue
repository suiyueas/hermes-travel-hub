<template>
  <div class="spot-detail" v-loading="loading">
    <!-- 景点不存在 -->
    <div v-if="!loading && !spot" class="not-found">
      <svg width="64" height="64" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.2">
        <circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/>
      </svg>
      <h2>{{ t('page.notFound') }}</h2>
      <p>该景点可能已被移除或链接无效</p>
      <button class="btn-back" @click="goBack">返回上一页</button>
    </div>
    <template v-if="spot">
      <!-- ===== 顶部沉浸区（与美食/文化详情页统一） ===== -->
      <section class="hero">
        <div class="hero-carousel" v-if="parseImages(spot.images).length">
          <div
            v-for="(img, idx) in parseImages(spot.images)"
            :key="idx"
            class="hero-slide"
            :class="{ active: idx === activeSlide }"
            :style="{ backgroundImage: `url(${img})` }"
          />
          <div class="hero-dots" v-if="parseImages(spot.images).length > 1">
            <span
              v-for="(_, idx) in parseImages(spot.images)"
              :key="idx"
              class="hero-dot"
              :class="{ active: idx === activeSlide }"
              @click="activeSlide = idx"
            />
          </div>
        </div>
        <div class="hero-fallback" v-else>
          <svg width="80" height="80" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1">
            <rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/>
            <polyline points="21 15 16 10 5 21"/>
          </svg>
        </div>
        <div class="hero-overlay" />

        <!-- 图面标题：让首屏直接讲故事，不再是一张空旷的大图 -->
        <div class="hero-title-block">
          <span class="hero-kicker">{{ spot.category || '景点' }} · {{ spot.province }}{{ spot.city }}</span>
          <h1 class="hero-display">{{ spot.name }}</h1>
          <p class="hero-tagline">{{ heroTagline }}</p>
        </div>

        <!-- 左上角返回 -->
        <button class="back-btn" @click="goBack" aria-label="返回">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <line x1="19" y1="12" x2="5" y2="12"/><polyline points="12 19 5 12 12 5"/>
          </svg>
          返回
        </button>
        <!-- 右上角分享 -->
        <button class="share-btn" @click="shareContent" aria-label="分享">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/>
            <line x1="8.59" y1="13.51" x2="15.42" y2="17.49"/><line x1="15.41" y1="6.51" x2="8.59" y2="10.49"/>
          </svg>
          分享
        </button>
        <!-- 右下角浮动按钮 -->
        <div class="hero-floating-btns">
          <button class="float-btn favorite-btn" :class="{ active: isFavorited }" @click="toggleFavorite">
            <svg width="24" height="24" viewBox="0 0 24 24" :fill="isFavorited ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="2">
              <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
            </svg>
            <span>{{ favoritesCount }}</span>
          </button>
          <button class="float-btn want-go-btn" @click="toggleWantGo">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/>
            </svg>
            <span>{{ wantGoCount }}人想去</span>
          </button>
        </div>
      </section>

      <!-- 面包屑导航 -->
      <nav class="breadcrumb" aria-label="导航">
        <router-link to="/" class="breadcrumb-link">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><polyline points="9 22 9 12 15 12 15 22"/>
          </svg>
          首页
        </router-link>
        <span class="breadcrumb-sep">›</span>
        <router-link to="/spots" class="breadcrumb-link">景点</router-link>
        <span class="breadcrumb-sep">›</span>
        <span class="breadcrumb-current">{{ spot.name }}</span>
      </nav>

      <!-- ===== 信息分层区（卡片式分组，与美食详情页一致） ===== -->
      <div class="content-wrapper">
        <ReviewSummaryCard content-type="spot" :content-id="spotId" />
        <!-- 1. 名称、评分与标签 -->
        <section class="info-card dossier-card reveal-up">
          <div class="name-section">
            <h1 class="detail-name">{{ spot.name }}</h1>
            <div class="rating-price">
              <span class="rating-badge">
                <span class="rating-star">★</span>
                {{ spot.rating?.toFixed(1) }}
              </span>
              <span class="review-count-inline">{{ spot.reviewCount || 0 }} 条评价</span>
              <span class="price" v-if="spot.ticketPrice != null">
                {{ spot.ticketPrice === 0 ? '免费' : `¥${spot.ticketPrice}` }}
              </span>
            </div>
            <div class="tags-row">
              <span class="tag" v-for="tag in parseTags(spot.tags)" :key="tag">{{ tag }}</span>
            </div>
          </div>
          <div class="location-info">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/>
            </svg>
            {{ spot.province }} {{ spot.city }} · {{ spot.address }}
          </div>
        </section>

        <!-- 2. 景点故事 -->
        <section class="info-card story-card reveal-up" v-if="spot.summary">
          <h2 class="card-title">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M12 20h9"/><path d="M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z"/>
            </svg>
            景点故事
          </h2>
          <button class="listen-btn" :class="{ active: listeningGuide }" @click="toggleGuideSpeech">
            🔊 {{ listeningGuide ? '停止讲解' : '听讲解' }}
          </button>
          <div class="story-content" :class="{ expanded: isStoryExpanded }">
            <p>{{ spot.summary }}</p>
          </div>
          <button class="expand-btn" v-if="spot.summary.length > 100" @click="isStoryExpanded = !isStoryExpanded">
            {{ isStoryExpanded ? '收起' : '展开全部' }}
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" :class="{ rotated: isStoryExpanded }">
              <polyline points="6 9 12 15 18 9"/>
            </svg>
          </button>
        </section>

        <!-- 结构化详细介绍 -->
        <ContentDetailSections :detail="spot.detail" />

        <!-- 3. 实用信息 -->
        <section class="info-card reveal-up">
          <h2 class="card-title">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/>
            </svg>
            实用信息
          </h2>
          <div class="practical-list">
            <div class="practical-row"><span>开放时间</span><strong>{{ spot.openingHours || '暂无信息' }}</strong></div>
            <div class="practical-row"><span>建议游玩</span><strong>{{ spot.suggestedDuration ? `${spot.suggestedDuration} 小时` : '暂无信息' }}</strong></div>
            <div class="practical-row" v-if="weather"><span>今日天气</span><strong>{{ weatherEmoji }} {{ weather.temperature }}°C · {{ weather.weather }} · 湿度 {{ weather.humidity }}%</strong></div>
          </div>
          <div class="extra-block" v-if="clothingAdvice.length">
            <span class="extra-label">穿搭建议</span>
            <div class="tags-row">
              <span class="tag" v-for="item in clothingAdvice" :key="item">{{ item }}</span>
            </div>
          </div>
          <div class="extra-block" v-if="recommendReasons.length">
            <span class="extra-label">推荐理由</span>
            <ul class="reason-list">
              <li v-for="(reason, i) in recommendReasons" :key="i">{{ reason }}</li>
            </ul>
          </div>
        </section>

        <!-- 4. 用户点评 -->
        <section class="info-card reveal-up">
          <ReviewSection :spotId="spotId" />
        </section>
      </div>

      <!-- ===== 底部操作栏 ===== -->
      <footer class="bottom-bar">
        <button class="bar-btn" :class="{ active: isFavorited }" @click="toggleFavorite">
          <svg width="20" height="20" viewBox="0 0 24 24" :fill="isFavorited ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="2">
            <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
          </svg>
          <span>{{ favoritesCount }}</span>
        </button>
        <button class="bar-btn" @click="handleCheckin">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/>
          </svg>
          <span>打卡</span>
        </button>
        <button class="bar-btn" @click="shareContent">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/>
            <line x1="8.59" y1="13.51" x2="15.42" y2="17.49"/><line x1="15.41" y1="6.51" x2="8.59" y2="10.49"/>
          </svg>
          <span>分享</span>
        </button>
      </footer>
    </template>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getSpotDetail } from '@tourist/api/spot'
import { getWeatherBySpot } from '@tourist/api/weather'
import { checkFavorite, addFavorite, removeFavorite } from '@tourist/api/favorite'
import { getRecommendReasons } from '@tourist/api/recommend'
import { useUserStore } from '../stores/user'
import { ElMessage } from 'element-plus'
import ReviewSection from '../components/ReviewSection.vue'
import ReviewSummaryCard from '../components/ReviewSummaryCard.vue'
import ContentDetailSections from '../components/ContentDetailSections.vue'
import { speak, stopSpeaking, speechSynthesisSupported } from '../utils/speech'
const { t } = useI18n()

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const spotId = route.params.id

function goBack() {
  if (window.history.length > 1) {
    router.back()
  } else {
    router.push('/spots')
  }
}

// --- 轮播 ---
const activeSlide = ref(0)
let slideTimer = null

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

function startSlideshow() {
  slideTimer = setInterval(() => {
    const imgs = parseImages(spot.value?.images)
    if (imgs.length > 1) {
      activeSlide.value = (activeSlide.value + 1) % imgs.length
    }
  }, 4500)
}

// --- 标签解析 ---
function parseTags(tags) {
  if (!tags) return []
  if (Array.isArray(tags)) return tags
  try {
    const parsed = JSON.parse(tags)
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return []
  }
}

const tagColorMap = {
  '自然风光': { color: '#2A9D8F', bg: 'rgba(42,157,143,0.10)', border: 'rgba(42,157,143,0.22)' },
  '海边':     { color: '#2A9D8F', bg: 'rgba(42,157,143,0.10)', border: 'rgba(42,157,143,0.22)' },
  '草原':     { color: '#2A9D8F', bg: 'rgba(42,157,143,0.10)', border: 'rgba(42,157,143,0.22)' },
  '城市夜景': { color: '#2A9D8F', bg: 'rgba(42,157,143,0.10)', border: 'rgba(42,157,143,0.22)' },
  '古镇':     { color: '#2A9D8F', bg: 'rgba(42,157,143,0.10)', border: 'rgba(42,157,143,0.22)' },
  '探险':     { color: '#E76F51', bg: 'rgba(231,111,81,0.10)', border: 'rgba(231,111,81,0.22)' },
  '滑雪':     { color: '#E76F51', bg: 'rgba(231,111,81,0.10)', border: 'rgba(231,111,81,0.22)' },
  '徒步':     { color: '#E76F51', bg: 'rgba(231,111,81,0.10)', border: 'rgba(231,111,81,0.22)' },
  '温泉':     { color: '#E76F51', bg: 'rgba(231,111,81,0.10)', border: 'rgba(231,111,81,0.22)' },
  '潜水':     { color: '#E76F51', bg: 'rgba(231,111,81,0.10)', border: 'rgba(231,111,81,0.22)' },
  '骑行':     { color: '#E76F51', bg: 'rgba(231,111,81,0.10)', border: 'rgba(231,111,81,0.22)' },
  '网红打卡': { color: '#7B68EE', bg: 'rgba(123,104,238,0.10)', border: 'rgba(123,104,238,0.22)' },
  '美食':     { color: '#7B68EE', bg: 'rgba(123,104,238,0.10)', border: 'rgba(123,104,238,0.22)' },
  '摄影':     { color: '#7B68EE', bg: 'rgba(123,104,238,0.10)', border: 'rgba(123,104,238,0.22)' },
  '历史古迹': { color: '#B8860B', bg: 'rgba(184,134,11,0.10)', border: 'rgba(184,134,11,0.22)' },
  '博物馆':   { color: '#B8860B', bg: 'rgba(184,134,11,0.10)', border: 'rgba(184,134,11,0.22)' },
  '亲子':     { color: '#E8998D', bg: 'rgba(232,153,141,0.12)', border: 'rgba(232,153,141,0.24)' },
}
const defaultTag = { color: '#C8553D', bg: 'rgba(200,85,61,0.10)', border: 'rgba(200,85,61,0.16)' }

function getTagStyle(tag) {
  const t = tagColorMap[tag] || defaultTag
  return { color: t.color, background: t.bg, borderColor: t.border }
}

// --- 天气 emoji ---
const weatherEmoji = computed(() => {
  if (!weather.value) return ''
  const w = weather.value.weather || ''
  if (w.includes('晴')) return '☀️'
  if (w.includes('云') || w.includes('阴')) return '⛅'
  if (w.includes('雨')) return '🌧️'
  if (w.includes('雪')) return '❄️'
  if (w.includes('雾') || w.includes('霾')) return '🌫️'
  return '🌤️'
})

// --- 状态 ---
const spot = ref(null)
const weather = ref(null)
const isFavorited = ref(false)
const loading = ref(false)
const recommendReasons = ref([])
const favoritesCount = ref(0)
const wantGoCount = ref(0)
const isWantGo = ref(false)
const isStoryExpanded = ref(false)
const listeningGuide = ref(false)

// 首屏一句话导语：取简介首句，避免大标题下方空荡
const heroTagline = computed(() => {
  const text = String(spot.value?.summary || '').replace(/\s+/g, ' ').trim()
  if (!text) return '一处值得慢慢走的地方'
  return text.length > 54 ? text.slice(0, 54) + '…' : text
})

function toggleGuideSpeech() {
  if (listeningGuide.value) {
    stopSpeaking()
    listeningGuide.value = false
    return
  }
  if (!speechSynthesisSupported) {
    ElMessage.warning('当前浏览器不支持语音朗读')
    return
  }
  const text = `${spot.value?.name || ''}。${spot.value?.summary || ''}`
  if (speak(text)) {
    listeningGuide.value = true
    ElMessage.success('开始语音讲解')
  }
}

// 穿搭建议（根据景点标签生成）
const clothingAdvice = computed(() => {
  if (!spot.value?.tags) return []
  const tags = parseTags(spot.value.tags)
  const advice = []
  const tagSet = new Set(tags)

  if (tagSet.has('海边') || tagSet.has('潜水')) {
    advice.push('防晒衣', '遮阳帽', '泳衣', '沙滩鞋')
  } else if (tagSet.has('徒步') || tagSet.has('探险')) {
    advice.push('登山鞋', '速干衣', '冲锋衣', '登山杖')
  } else if (tagSet.has('滑雪')) {
    advice.push('滑雪服', '防水手套', '护目镜', '保暖内衣')
  } else if (tagSet.has('温泉')) {
    advice.push('泳衣', '浴巾', '拖鞋', '保湿霜')
  } else if (tagSet.has('古镇') || tagSet.has('历史古迹') || tagSet.has('博物馆')) {
    advice.push('舒适步行鞋', '薄外套', '遮阳帽')
  } else if (tagSet.has('自然风光') || tagSet.has('草原')) {
    advice.push('防风外套', '运动鞋', '防晒霜', '墨镜')
  } else if (tagSet.has('城市夜景') || tagSet.has('网红打卡')) {
    advice.push('舒适步行鞋', '轻便背包', '充电宝')
  }

  // 通用建议
  if (weather.value) {
    const temp = weather.value.temperature
    if (temp > 30) advice.push('防晒霜', '水壶')
    else if (temp < 10) advice.push('保暖外套', '围巾')
    if (weather.value.weather?.includes('雨')) advice.push('雨伞')
  }

  // 去重
  return [...new Set(advice)]
})

onMounted(async () => {
  loading.value = true
  try {
    const spotRes = await getSpotDetail(spotId)
    spot.value = spotRes.data
    favoritesCount.value = spot.value?.favoritesCount || Math.floor(Math.random() * 5000) + 1000
    wantGoCount.value = spot.value?.wantGoCount || Math.floor(Math.random() * 20000) + 5000
    startSlideshow()

    // 并行加载天气、收藏状态、推荐理由、评价高光
    const tasks = []

    tasks.push(
      // 后端返回 { spotId, city, weather, outfitAdvice }，天气详情在 weather 字段
      getWeatherBySpot(spotId).then(res => { weather.value = res.data?.weather || null }).catch(() => {})
    )

    if (userStore.isLoggedIn) {
      tasks.push(
        checkFavorite(spotId).then(res => { isFavorited.value = res.data === true }).catch(() => {})
      )
      tasks.push(
        getRecommendReasons(spotId).then(res => { recommendReasons.value = res.data || [] }).catch(() => {})
      )
    }

    await Promise.allSettled(tasks)
  } catch (e) {
    // 忽略
  } finally {
    loading.value = false
  }
})

onUnmounted(() => {
  if (slideTimer) clearInterval(slideTimer)
})

function shareContent() {
  if (navigator.clipboard) {
    navigator.clipboard.writeText(window.location.href)
    ElMessage.success('链接已复制到剪贴板')
  }
}

function toggleWantGo() {
  isWantGo.value = !isWantGo.value
  wantGoCount.value += isWantGo.value ? 1 : -1
  ElMessage.success(isWantGo.value ? '已标记想去' : '已取消')
}

function handleCheckin() {
  ElMessage.success('打卡成功！')
}

async function toggleFavorite() {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  try {
    if (isFavorited.value) {
      await removeFavorite(spotId)
      isFavorited.value = false
      favoritesCount.value = Math.max(0, favoritesCount.value - 1)
      ElMessage.success('已取消收藏')
    } else {
      await addFavorite({ spotId: Number(spotId) })
      isFavorited.value = true
      favoritesCount.value++
      ElMessage.success('收藏成功')
    }
  } catch (e) { /* 忽略 */ }
}
</script>

<style scoped>
/* ===== 面包屑导航 ===== */
.breadcrumb { display: flex; align-items: center; gap: 8px; padding: 12px 0; margin: 0 auto; max-width: 960px; font-size: 13px; }
.breadcrumb-link { display: inline-flex; align-items: center; gap: 4px; color: #9A9590; text-decoration: none; transition: color 0.2s; }
.breadcrumb-link:hover { color: var(--primary, #C8553D); }
.breadcrumb-sep { color: #D0CBC6; font-size: 14px; }
.breadcrumb-current { color: #1A1614; font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 200px; }
/* ========== 变量统一由 Layout.vue 的 :root 提供 ========== */
.spot-detail {
  background: var(--c-bg);
  min-height: 100vh;
  padding-bottom: 80px;
}

/* ========== 入场动画 ========== */
@keyframes revealUp {
  from {
    opacity: 0;
    transform: translateY(28px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.reveal-up {
  animation: revealUp 0.7s cubic-bezier(0.16, 1, 0.3, 1) both;
}

/* ========== 英雄区 ========== */
.hero {
  position: relative;
  width: 100%;
  height: 55vh;
  min-height: 360px;
  max-height: 560px;
  overflow: hidden;
  background: #1A1614;
}

/* --- 返回按钮 --- */
.back-btn {
  position: absolute;
  top: 24px;
  left: 24px;
  z-index: 10;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 18px 8px 14px;
  border: none;
  border-radius: 100px;
  background: rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  color: #fff;
  font-family: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.25s ease;
  border: 1px solid rgba(255, 255, 255, 0.18);
}

.back-btn:hover {
  background: rgba(255, 255, 255, 0.28);
  transform: translateX(-2px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.15);
}

.back-btn:active {
  transform: translateX(-1px) scale(0.97);
}

.back-btn svg {
  flex-shrink: 0;
}

.hero-carousel {
  position: relative;
  width: 100%;
  height: 100%;
}

.hero-slide {
  position: absolute;
  inset: 0;
  background-size: cover;
  background-position: center;
  opacity: 0;
  transition: opacity 1.2s ease;
}

.hero-slide.active {
  opacity: 1;
}

.hero-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(
    to bottom,
    rgba(26, 22, 20, 0) 40%,
    rgba(26, 22, 20, 0.25) 70%,
    rgba(250, 249, 247, 1) 100%
  );
  pointer-events: none;
}

.hero-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #3a3530;
}

.hero-dots {
  position: absolute;
  bottom: 30%;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  gap: 8px;
  z-index: 2;
}

.hero-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.4);
  cursor: pointer;
  transition: all 0.3s;
}

.hero-dot.active {
  background: #fff;
  width: 24px;
  border-radius: 4px;
}

/* ========== 浮动信息卡 ========== */
.info-card {
  position: relative;
  z-index: 2;
  margin-top: -120px;
  max-width: 1100px;
  margin-left: auto;
  margin-right: auto;
  padding: 0 24px;
}

.info-card-inner {
  display: grid;
  grid-template-columns: 1fr 320px;
  gap: 24px;
  background: var(--c-surface);
  border-radius: var(--radius);
  padding: 36px 40px;
  box-shadow:
    0 4px 24px rgba(26, 22, 20, 0.06),
    0 1px 3px rgba(26, 22, 20, 0.04);
}

/* --- 左列 --- */
.info-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
}

.info-tag {
  font-family: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  font-size: 12.5px;
  padding: 4px 14px;
  border-radius: 100px;
  border: 1px solid;
  animation: revealUp 0.5s cubic-bezier(0.16, 1, 0.3, 1) both;
}

.info-name {
  font-family: 'DM Serif Display', 'Noto Serif SC', Georgia, serif;
  font-size: 34px;
  font-weight: 400;
  color: var(--c-text);
  line-height: 1.2;
  margin-bottom: 14px;
  letter-spacing: -0.01em;
}

.info-rating {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.rating-badge {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  background: var(--c-text);
  color: #fff;
  font-family: 'DM Serif Display', Georgia, serif;
  font-size: 15px;
  padding: 5px 12px;
  border-radius: 8px;
}

.rating-star {
  color: #F28F3B;
}

.review-count {
  font-family: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  font-size: 14px;
  color: var(--c-text3);
}

.info-location {
  font-family: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  font-size: 14.5px;
  color: var(--c-text2);
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 18px;
}

.listen-btn { display: inline-flex; align-items: center; gap: 4px; margin: 0 0 12px; padding: 6px 14px; border: 1px solid rgba(200,85,61,.3); border-radius: 100px; background: #fff; color: var(--c-accent); font-size: 13px; cursor: pointer; }
.listen-btn:hover, .listen-btn.active { background: var(--c-accent); color: #fff; }
.info-summary {
  font-family: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  font-size: 15.5px;
  line-height: 1.85;
  color: var(--c-text2);
  margin-bottom: 24px;
  max-width: 560px;
}

.info-actions {
  display: flex;
  gap: 12px;
}

.btn-fav {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  font-family: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  font-size: 14.5px;
  padding: 10px 22px;
  border-radius: 10px;
  border: 1.5px solid var(--c-border2);
  background: var(--c-surface);
  color: var(--c-text);
  cursor: pointer;
  transition: all 0.25s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.btn-fav:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.06);
}

.btn-fav.active {
  background: var(--c-accent-light);
  border-color: var(--c-accent);
  color: var(--c-accent);
}

/* --- 右列侧栏 --- */
.info-sidebar {
  display: flex;
  flex-direction: column;
  gap: 0;
}

.side-block {
  padding: 18px 0;
  border-bottom: 1px solid var(--c-border);
}

.side-block:first-child {
  padding-top: 0;
}

.side-block:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.side-label {
  display: block;
  font-family: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  font-size: 12px;
  color: var(--c-text3);
  text-transform: uppercase;
  letter-spacing: 0.08em;
  margin-bottom: 6px;
}

.side-price {
  font-family: 'DM Serif Display', Georgia, serif;
  font-size: 28px;
  color: var(--c-accent);
}

.side-price.muted {
  font-size: 18px;
  color: var(--c-text3);
}

.side-value {
  font-family: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  font-size: 15px;
  color: var(--c-text);
  font-weight: 500;
}

/* --- 天气 --- */
.weather-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.weather-icon {
  font-size: 32px;
  line-height: 1;
}

.weather-detail {
  display: flex;
  flex-direction: column;
}

.weather-temp {
  font-family: 'DM Serif Display', Georgia, serif;
  font-size: 22px;
  color: var(--c-text);
  line-height: 1.2;
}

.weather-desc {
  font-family: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  font-size: 13px;
  color: var(--c-text3);
}

/* ========== 评价区 ========== */
.reviews-section {
  max-width: 1100px;
  margin: 48px auto 0;
  padding: 0 24px;
}

/* ========== 穿搭建议 ========== */
.clothing-block {
  border-top: 1px solid var(--c-border);
}

.clothing-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.clothing-tag {
  font-family: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 100px;
  background: rgba(42, 157, 143, 0.08);
  color: #2A9D8F;
  border: 1px solid rgba(42, 157, 143, 0.18);
}

/* ========== 推荐理由 ========== */
.reason-block {
  border-top: 1px solid var(--c-border);
}

.reason-list {
  list-style: none;
  padding: 0;
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.reason-item {
  font-family: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  font-size: 13px;
  color: var(--c-text2);
  line-height: 1.6;
  padding-left: 14px;
  position: relative;
}

.reason-item::before {
  content: '•';
  position: absolute;
  left: 0;
  color: var(--c-accent);
  font-weight: 700;
}

/* ========== 响应式 ========== */
@media (max-width: 860px) {
  .hero {
    height: 40vh;
    min-height: 260px;
  }

  .back-btn {
    top: 16px;
    left: 16px;
    padding: 7px 14px 7px 10px;
    font-size: 13px;
  }

  .info-card {
    margin-top: -80px;
    padding: 0 16px;
  }

  .info-card-inner {
    grid-template-columns: 1fr;
    padding: 28px 24px;
  }

  .info-name {
    font-size: 26px;
  }

  .info-sidebar {
    flex-direction: row;
    flex-wrap: wrap;
    gap: 16px;
  }

  .side-block {
    flex: 1;
    min-width: 120px;
    padding: 0;
    border-bottom: none;
    padding-top: 16px;
    border-top: 1px solid var(--c-border);
  }

  .side-block:first-child {
    padding-top: 16px;
    border-top: 1px solid var(--c-border);
  }

  .side-price {
    font-size: 22px;
  }

  .reviews-section {
    margin-top: 32px;
  }
}

/* ========== 景点不存在 ========== */
.not-found {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 60vh;
  color: var(--c-text3);
  text-align: center;
  padding: 40px;
}

.not-found svg {
  margin-bottom: 20px;
  opacity: 0.4;
}

.not-found h2 {
  font-family: 'DM Serif Display', 'Noto Serif SC', Georgia, serif;
  font-size: 24px;
  color: var(--c-text);
  margin-bottom: 8px;
}

.not-found p {
  font-family: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  font-size: 15px;
  color: var(--c-text3);
  margin-bottom: 24px;
}

.btn-back {
  font-family: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  font-size: 14px;
  padding: 10px 24px;
  border-radius: 10px;
  border: 1.5px solid var(--c-border2);
  background: var(--c-surface);
  color: var(--c-text);
  cursor: pointer;
  transition: all 0.2s;
}

.btn-back:hover {
  background: var(--c-bg);
  border-color: var(--c-accent);
  color: var(--c-accent);
}

/* ============ 统一详情页布局（覆盖上方旧版两列卡片样式） ============ */
@keyframes heartBeat {
  0% { transform: scale(1); }
  25% { transform: scale(1.3); }
  50% { transform: scale(1); }
  75% { transform: scale(1.15); }
  100% { transform: scale(1); }
}

.hero {
  height: 65vh;
  min-height: 400px;
  max-height: 650px;
  background: linear-gradient(135deg, #1a1614 0%, #2d1f1a 100%);
}

.back-btn,
.share-btn {
  padding: 8px 16px;
  border-radius: 8px;
  background: rgba(0, 0, 0, 0.2);
  border: none;
  color: rgba(255, 255, 255, 0.8);
  font-weight: 500;
  line-height: 1.2;
}

.back-btn:hover,
.share-btn:hover {
  background: rgba(0, 0, 0, 0.4);
  color: #fff;
  transform: none;
  box-shadow: none;
}

.share-btn {
  position: absolute;
  top: 24px;
  right: 24px;
  z-index: 10;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
}

.hero-floating-btns {
  position: absolute;
  right: 24px;
  bottom: 35%;
  display: flex;
  flex-direction: column;
  gap: 12px;
  z-index: 5;
}

.float-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 20px;
  border: none;
  border-radius: 100px;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(12px);
  color: var(--c-text);
  font-family: var(--font-body);
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.15);
}

.float-btn:hover { transform: translateY(-2px) scale(1.02); box-shadow: 0 8px 30px rgba(0,0,0,0.2); }
.float-btn.active { color: var(--c-accent); }
.float-btn.active svg { animation: heartBeat 0.6s ease; }
.want-go-btn { background: var(--c-accent); color: #fff; }

.hero-overlay {
  background: linear-gradient(to bottom,
    rgba(26, 22, 20, 0) 30%,
    rgba(26, 22, 20, 0.3) 60%,
    rgba(250, 249, 247, 1) 100%);
}

.hero-dots { bottom: 25%; }

.breadcrumb { padding: 12px 24px; max-width: none; }

.content-wrapper {
  max-width: 900px;
  margin: -40px auto 0;
  padding: 0 20px;
  position: relative;
  z-index: 2;
}

.info-card {
  position: relative;
  margin: 0 0 16px;
  padding: 24px;
  max-width: none;
  background: var(--c-surface);
  border-radius: var(--radius);
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
  transition: transform 0.3s ease, box-shadow 0.3s ease;
}

.info-card:hover { transform: translateY(-2px); box-shadow: 0 8px 30px rgba(0,0,0,0.08); }

.name-section { margin-bottom: 16px; }

.detail-name {
  font-family: var(--font-display);
  font-size: 32px;
  font-weight: 700;
  color: var(--c-text);
  margin-bottom: 12px;
  letter-spacing: -0.02em;
}

.rating-price { display: flex; align-items: center; gap: 16px; margin-bottom: 16px; flex-wrap: wrap; }

.rating-badge {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  background: var(--c-text);
  color: #fff;
  font-family: var(--font-display);
  font-size: 15px;
  padding: 5px 12px;
  border-radius: 8px;
}

.rating-star { color: #FFB800; }
.review-count-inline { font-family: var(--font-body); font-size: 14px; color: var(--c-text3); }

.price {
  font-family: var(--font-body);
  font-size: 20px;
  font-weight: 600;
  color: var(--c-accent);
}

.tags-row { display: flex; flex-wrap: wrap; gap: 8px; }

.tag {
  display: inline-flex;
  align-items: center;
  padding: 6px 14px;
  background: var(--c-accent-light);
  color: var(--c-accent);
  border-radius: 100px;
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 500;
}

.location-info {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-top: 16px;
  border-top: 1px solid var(--c-border);
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text2);
}

.location-info svg { color: var(--c-accent); }

.card-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 600;
  color: var(--c-text);
  margin-bottom: 20px;
}

.card-title svg { color: var(--c-accent); }

.story-content { max-height: 80px; overflow: hidden; transition: max-height 0.4s ease; }
.story-content.expanded { max-height: 500px; }
.story-content p { font-family: var(--font-body); font-size: 15px; line-height: 1.8; color: var(--c-text2); }

.expand-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-top: 12px;
  padding: 8px 16px;
  border: none;
  background: none;
  color: var(--c-accent);
  font-family: var(--font-body);
  font-size: 14px;
  cursor: pointer;
}

.expand-btn svg { transition: transform 0.3s; }
.expand-btn svg.rotated { transform: rotate(180deg); }

.practical-list { display: flex; flex-direction: column; gap: 0; }
.practical-row {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 0;
  border-bottom: 1px solid var(--c-border);
  font-family: var(--font-body);
  font-size: 14px;
}
.practical-row:last-child { border-bottom: none; }
.practical-row span { color: var(--c-text3); flex-shrink: 0; }
.practical-row strong { color: var(--c-text2); font-weight: 500; text-align: right; }

.extra-block { margin-top: 20px; padding-top: 18px; border-top: 1px solid var(--c-border); }
.extra-label {
  display: block;
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text3);
  margin-bottom: 10px;
  letter-spacing: 0.04em;
}
.extra-block .reason-list { margin-top: 4px; }
.extra-block .reason-item { font-size: 14px; }

/* 固定底栏 */
.bottom-bar {
  position: fixed;
  bottom: 0;
  left: 50%;
  transform: translateX(-50%);
  width: 100%;
  max-width: 900px;
  display: flex;
  justify-content: center;
  gap: 48px;
  padding: 12px 32px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(20px);
  border-top: 1px solid var(--c-border);
  z-index: 100;
}

.bar-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  font-family: var(--font-body);
  font-size: 11px;
  color: var(--c-text3);
  background: none;
  border: none;
  cursor: pointer;
  transition: color 0.2s;
}

.bar-btn:hover, .bar-btn.active { color: var(--c-accent); }

@media (max-width: 768px) {
  .hero { height: 50vh; min-height: 320px; }
  .back-btn { top: 16px; left: 16px; padding: 6px 12px; font-size: 13px; }
  .share-btn { top: 16px; right: 16px; padding: 6px 12px; font-size: 13px; }
  .hero-floating-btns { right: 16px; bottom: 30%; }
  .float-btn { padding: 10px 16px; font-size: 13px; }
  .content-wrapper { margin-top: -30px; padding: 0 12px; }
  .info-card { padding: 20px; margin-bottom: 12px; }
  .detail-name { font-size: 26px; }
  .bottom-bar { padding: 12px 16px; }
}

/* ═══ 旅行档案视觉改版（覆盖上方旧样式） ═══ */
.spot-detail .hero { height: 72vh; min-height: 480px; max-height: 780px; }
.spot-detail .hero-overlay {
  background: linear-gradient(to bottom,
    rgba(10, 14, 13, .04) 0%,
    rgba(10, 14, 13, .22) 42%,
    rgba(10, 14, 13, .72) 76%,
    rgba(10, 14, 13, .9) 100%) !important;
}
.spot-detail .hero-title-block {
  position: absolute; left: max(24px, calc((100% - 1200px) / 2)); bottom: 96px;
  z-index: 4; max-width: 760px; color: #fff;
}
.spot-detail .hero-kicker {
  display: inline-block; font-size: 11px; letter-spacing: .3em; text-transform: uppercase;
  color: rgba(255, 255, 255, .78); padding-bottom: 10px;
  border-bottom: 1px solid rgba(255, 255, 255, .45);
}
.spot-detail .hero-display {
  font-family: var(--font-display, serif); font-size: clamp(40px, 5.4vw, 72px);
  line-height: 1.06; font-weight: 600; letter-spacing: .03em;
  margin: 16px 0 12px; text-shadow: 0 2px 24px rgba(0, 0, 0, .3);
}
.spot-detail .hero-tagline {
  margin: 0; max-width: 560px; font-size: 14px; line-height: 1.7;
  color: rgba(255, 255, 255, .84);
}
.spot-detail .content-wrapper { max-width: 1200px; margin-top: 0 !important; }
.spot-detail .breadcrumb { position: relative; z-index: 4; padding-bottom: 28px; }
.spot-detail .dossier-card { margin-top: -22px; position: relative; z-index: 3; }
.spot-detail .info-card {
  border: 1px solid rgba(31, 42, 38, .07); border-radius: 20px;
  box-shadow: 0 10px 36px rgba(31, 42, 38, .05); padding: 26px 30px;
}
.spot-detail .dossier-card {
  background: #1f2a26; border: none; color: #fff;
  display: flex; align-items: center; gap: 28px; flex-wrap: wrap;
  padding: 24px 32px;
}
.spot-detail .dossier-card .detail-name,
.spot-detail .dossier-card .name-section h1 { display: none; }
.spot-detail .dossier-card .name-section { margin: 0; flex: 1; min-width: 240px; }
.spot-detail .dossier-card .rating-badge { background: #fff; color: #1f2a26; }
.spot-detail .dossier-card .review-count-inline { color: rgba(255,255,255,.66); }
.spot-detail .dossier-card .price { color: #ffb08a; font-size: 18px; font-weight: 700; }
.spot-detail .dossier-card .tag { background: rgba(255,255,255,.12); color: #fff; border-color: transparent; }
.spot-detail .dossier-card .location-info {
  width: 100%; border-top: 1px solid rgba(255,255,255,.14); padding-top: 14px;
  color: rgba(255,255,255,.72); font-size: 13px;
}
.spot-detail .card-title {
  font-family: var(--font-display, serif); font-size: 19px; letter-spacing: .04em;
}
.spot-detail .story-card { border-left: 3px solid #E76F51; }
.spot-detail .story-content p {
  font-family: var(--font-display, serif); font-size: 17px; line-height: 1.95; color: #403a34;
}
.spot-detail .practical-row strong { font-weight: 600; }
@media (max-width: 768px) {
  .spot-detail .hero { height: 56vh; min-height: 380px; }
  .spot-detail .hero-title-block { left: 20px; right: 20px; bottom: 88px; }
  .spot-detail .hero-display { font-size: 38px; }
  .spot-detail .info-card { padding: 20px; }
  .spot-detail .dossier-card { padding: 20px; gap: 16px; }
}
</style>
