<template>
  <div class="spot-detail" v-loading="loading">
    <!-- 景点不存在 -->
    <div v-if="!loading && !spot" class="not-found">
      <svg width="64" height="64" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.2">
        <circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/>
      </svg>
      <h2>景点不存在</h2>
      <p>该景点可能已被移除或链接无效</p>
      <button class="btn-back" @click="goBack">返回上一页</button>
    </div>
    <template v-if="spot">
      <!-- ===== 全宽英雄区 ===== -->
      <section class="hero">
        <!-- 返回按钮 -->
        <button class="back-btn reveal-up" @click="goBack" aria-label="返回上一页">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <polyline points="15 18 9 12 15 6"/>
          </svg>
          <span>返回</span>
        </button>

        <div class="hero-carousel" v-if="parseImages(spot.images).length">
          <div
            v-for="(img, idx) in parseImages(spot.images)"
            :key="idx"
            class="hero-slide"
            :class="{ active: idx === activeSlide }"
            :style="{ backgroundImage: `url(${img})` }"
          />
          <!-- 切换指示器 -->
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
        <!-- 渐变遮罩 -->
        <div class="hero-overlay" />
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

      <!-- ===== 浮动信息卡 ===== -->
      <section class="info-card reveal-up" style="animation-delay: 0.1s">
        <div class="info-card-inner">
          <!-- 左列：主信息 -->
          <div class="info-main">
            <div class="info-tags" v-if="parseTags(spot.tags).length">
              <span
                v-for="(tag, idx) in parseTags(spot.tags)"
                :key="tag"
                class="info-tag"
                :style="{ ...getTagStyle(tag), animationDelay: `${0.3 + idx * 0.06}s` }"
              >
                {{ tag }}
              </span>
            </div>

            <h1 class="info-name reveal-up" style="animation-delay: 0.15s">{{ spot.name }}</h1>

            <div class="info-rating reveal-up" style="animation-delay: 0.2s">
              <span class="rating-badge">
                <span class="rating-star">★</span>
                {{ spot.rating?.toFixed(1) }}
              </span>
              <span class="review-count">{{ spot.reviewCount || 0 }} 条评价</span>
            </div>

            <p class="info-location reveal-up" style="animation-delay: 0.25s">
              <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/>
              </svg>
              {{ spot.province }} {{ spot.city }} · {{ spot.address }}
            </p>

            <p class="info-summary reveal-up" style="animation-delay: 0.3s" v-if="spot.summary">
              {{ spot.summary }}
            </p>

            <div class="info-actions reveal-up" style="animation-delay: 0.35s">
              <button
                class="btn-fav"
                :class="{ active: isFavorited }"
                @click="toggleFavorite"
              >
                <svg width="18" height="18" viewBox="0 0 24 24" :fill="isFavorited ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="2">
                  <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
                </svg>
                {{ isFavorited ? '已收藏' : '收藏' }}
              </button>
            </div>
          </div>

          <!-- 右列：实用信息侧栏 -->
          <div class="info-sidebar">
            <!-- 价格卡 -->
            <div class="side-block price-block reveal-up" style="animation-delay: 0.2s">
              <span class="side-label">门票价格</span>
              <span class="side-price" v-if="spot.ticketPrice != null">
                {{ spot.ticketPrice === 0 ? '免费' : `¥${spot.ticketPrice}` }}
              </span>
              <span class="side-price muted" v-else>暂无信息</span>
            </div>

            <!-- 开放时间 -->
            <div class="side-block reveal-up" style="animation-delay: 0.25s">
              <span class="side-label">开放时间</span>
              <span class="side-value">{{ spot.openingHours || '暂无信息' }}</span>
            </div>

            <!-- 建议游玩 -->
            <div class="side-block reveal-up" style="animation-delay: 0.3s">
              <span class="side-label">建议游玩</span>
              <span class="side-value">{{ spot.suggestedDuration ? `${spot.suggestedDuration} 小时` : '暂无信息' }}</span>
            </div>

            <!-- 天气 -->
            <div class="side-block weather-block reveal-up" style="animation-delay: 0.35s" v-if="weather">
              <span class="side-label">今日天气</span>
              <div class="weather-info">
                <span class="weather-icon">{{ weatherEmoji }}</span>
                <div class="weather-detail">
                  <span class="weather-temp">{{ weather.temperature }}°C</span>
                  <span class="weather-desc">{{ weather.weather }} · 湿度 {{ weather.humidity }}%</span>
                </div>
              </div>
            </div>

            <!-- 穿搭建议 -->
            <div class="side-block clothing-block reveal-up" style="animation-delay: 0.4s" v-if="clothingAdvice.length">
              <span class="side-label">穿搭建议</span>
              <div class="clothing-list">
                <span v-for="item in clothingAdvice" :key="item" class="clothing-tag">{{ item }}</span>
              </div>
            </div>

            <!-- AI 推荐理由 -->
            <div class="side-block reason-block reveal-up" style="animation-delay: 0.45s" v-if="recommendReasons.length">
              <span class="side-label">🧠 推荐理由</span>
              <ul class="reason-list">
                <li v-for="(reason, i) in recommendReasons" :key="i" class="reason-item">{{ reason }}</li>
              </ul>
            </div>
          </div>
        </div>
      </section>

      <!-- ===== 评价区 ===== -->
      <section class="reviews-section">
        <ReviewSection :spotId="spotId" />
      </section>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getSpotDetail } from '@tourist/api/spot'
import { getWeatherBySpot } from '@tourist/api/weather'
import { checkFavorite, addFavorite, removeFavorite } from '@tourist/api/favorite'
import { getRecommendReasons } from '@tourist/api/recommend'
import { useUserStore } from '../stores/user'
import { ElMessage } from 'element-plus'
import ReviewSection from '../components/ReviewSection.vue'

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
    startSlideshow()

    // 并行加载天气、收藏状态、推荐理由、评价高光
    const tasks = []

    tasks.push(
      getWeatherBySpot(spotId).then(res => { weather.value = res.data }).catch(() => {})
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

async function toggleFavorite() {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  try {
    if (isFavorited.value) {
      await removeFavorite(spotId)
      isFavorited.value = false
      ElMessage.success('已取消收藏')
    } else {
      await addFavorite({ spotId: Number(spotId) })
      isFavorited.value = true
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
/* ========== 变量 ========== */
.spot-detail {
  --c-bg: #FAF9F7;
  --c-surface: #FFFFFF;
  --c-text: #1A1614;
  --c-text2: #6B6560;
  --c-text3: #A8A29E;
  --c-accent: #C8553D;
  --c-accent-light: rgba(200, 85, 61, 0.08);
  --c-border: rgba(26, 22, 20, 0.06);
  --c-border2: rgba(26, 22, 20, 0.12);
  --radius: 16px;
  --radius-sm: 10px;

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
</style>
