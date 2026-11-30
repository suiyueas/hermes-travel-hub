<template>
  <div class="culture-detail" v-loading="loading">
    <!-- 内容不存在 -->
    <div v-if="!loading && !culture" class="not-found">
      <svg width="64" height="64" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.2">
        <circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/>
      </svg>
      <h2>{{ t('page.notFound') }}</h2>
      <p>该文化内容可能已被移除或链接无效</p>
      <button class="btn-back" @click="goBack">返回上一页</button>
    </div>
    
    <template v-if="culture">
      <!-- ===== 顶部沉浸区（与美食/景点详情页统一） ===== -->
      <section class="hero">
        <div class="hero-carousel" v-if="parseImages(culture.images).length">
          <div
            v-for="(img, idx) in parseImages(culture.images)"
            :key="idx"
            class="hero-slide"
            :class="{ active: idx === activeSlide }"
            :style="{ backgroundImage: `url(${img})` }"
          />
          <div class="hero-dots" v-if="parseImages(culture.images).length > 1">
            <span
              v-for="(_, idx) in parseImages(culture.images)"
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

        <div class="hero-title-block">
          <span class="hero-kicker">{{ culture.category || '文化遗产' }} · {{ culture.region || '在地文化' }}</span>
          <h1 class="hero-display">{{ culture.title }}</h1>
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
        <router-link to="/cultures" class="breadcrumb-link">文化</router-link>
        <span class="breadcrumb-sep">›</span>
        <span class="breadcrumb-current">{{ culture.title }}</span>
      </nav>

      <!-- ===== 信息分层区（卡片式分组，与美食/景点详情页一致） ===== -->
      <div class="content-wrapper">
        <ReviewSummaryCard content-type="culture" :content-id="cultureId" />
        <!-- 1. 名称、标签与统计 -->
        <section class="info-card dossier-card reveal-up">
          <div class="name-section">
            <div class="tags-row">
              <span class="tag">{{ culture.category }}</span>
              <span class="tag" v-if="culture.era">{{ culture.era }}</span>
              <span class="tag" v-if="culture.status">{{ culture.status }}</span>
            </div>
            <h1 class="detail-name">{{ culture.title }}</h1>
            <div class="rating-price">
              <span class="stat-item">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/>
                </svg>
                {{ culture.views || 0 }} 浏览
              </span>
              <span class="stat-item">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
                </svg>
                {{ culture.favoritesCount || 0 }} 收藏
              </span>
              <span class="stat-item">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/>
                </svg>
                {{ culture.experienceCount || 0 }} 体验
              </span>
            </div>
          </div>
          <div class="location-info" v-if="culture.region">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/>
            </svg>
            {{ culture.region }} · 文化类型 {{ culture.category }}
          </div>
        </section>

        <!-- 2. 文化遗产故事 -->
        <section class="info-card story-card reveal-up">
          <h2 class="card-title">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M12 20h9"/><path d="M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z"/>
            </svg>
            文化故事
          </h2>
          <div class="story-content" :class="{ expanded: isStoryExpanded }" v-html="safeContent"></div>
          <button class="expand-btn" v-if="culture.content && culture.content.length > 300" @click="isStoryExpanded = !isStoryExpanded">
            {{ isStoryExpanded ? '收起' : '展开全部' }}
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" :class="{ rotated: isStoryExpanded }">
              <polyline points="6 9 12 15 18 9"/>
            </svg>
          </button>
        </section>

        <!-- 结构化详细介绍 -->
        <ContentDetailSections :detail="culture.detail" />

        <!-- 3. 传承信息 -->
        <section class="info-card reveal-up" v-if="(culture.inheritors && culture.inheritors.length) || relatedSpots.length">
          <h2 class="card-title">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/>
            </svg>
            传承信息
          </h2>
          <div class="extra-block" v-if="culture.inheritors && culture.inheritors.length">
            <span class="extra-label">传承人</span>
            <div class="tags-row">
              <span class="tag" v-for="(name, idx) in culture.inheritors" :key="idx">{{ name }}</span>
            </div>
          </div>
          <div class="extra-block" v-if="relatedSpots.length">
            <span class="extra-label">关联景点</span>
            <div class="tags-row">
              <router-link v-for="spot in relatedSpots" :key="spot.id" :to="`/spots/${spot.id}`" class="tag link-tag">{{ spot.name }}</router-link>
            </div>
          </div>
        </section>

        <!-- 4. 发展历程 -->
        <section class="info-card reveal-up" v-if="culture.timeline && culture.timeline.length">
          <h2 class="card-title">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/>
            </svg>
            发展历程
          </h2>
          <div class="reason-list">
            <div v-for="(item, idx) in culture.timeline" :key="idx" class="reason-item">
              <strong v-if="item.year">{{ item.year }}</strong>
              {{ item.title }}{{ item.description ? ' · ' + item.description : '' }}
            </div>
          </div>
        </section>

        <!-- 5. 用户点评 -->
        <section class="info-card reveal-up">
          <div class="reviews-header">
            <h2 class="card-title">{{ t('page.reviews') }}</h2>
            <button class="btn-write-review" @click="showWriteForm = true">写点评</button>
          </div>
          <div v-if="cultureReviews.length" class="culture-review-list">
            <div v-for="review in cultureReviews" :key="review.id" class="culture-review-item">
              <div class="culture-review-meta">{{ review.isAnonymous ? '匿名游客' : (review.username || '游客') }} · {{ review.rating }} 星</div>
              <p class="culture-review-content">{{ review.content }}</p>
              <div v-if="parseImages(review.images).length" class="culture-review-images">
                <img v-for="(img, idx) in parseImages(review.images)" :key="idx" :src="img"
                     :alt="`评价图片 ${idx + 1}`" loading="lazy" class="culture-review-image"
                     @click="openReviewPreview(img)" />
              </div>
            </div>
          </div>
          <CommentSection :content-type="'culture'" :content-id="cultureId" />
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

    <!-- 写评价弹窗 -->
    <div v-if="showWriteForm" class="modal-mask" @click.self="showWriteForm = false">
      <div class="modal-content">
        <div class="modal-header"><h3>写评价</h3><button class="modal-close" @click="showWriteForm = false">&times;</button></div>
        <div class="modal-body">
          <div class="form-group"><label>评价内容 <span class="required">*</span></label><textarea v-model="reviewForm.content" rows="4" placeholder="分享你的文化体验..." maxlength="500"></textarea><span class="char-count">{{ (reviewForm.content || '').length }}/500</span></div>
          <div class="form-group"><label class="anon-label"><input type="checkbox" v-model="reviewForm.isAnonymous" /> 匿名点评（不展示用户名）</label></div>
          <div class="form-group"><label>上传图片（最多9张）</label><ReviewImageUploader v-model="reviewImages" /></div>
        </div>
        <div class="modal-footer"><button class="btn-cancel" @click="showWriteForm = false">取消</button><button class="btn-submit" @click="submitReview" :disabled="submitting">{{ submitting ? '提交中...' : '提交评价' }}</button></div>
      </div>
    </div>

    <el-dialog v-model="previewVisible" title="查看图片" width="70%" top="6vh">
      <img :src="previewUrl" alt="评价图片预览" class="preview-dialog-img" />
    </el-dialog>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getCultureDetail } from '@tourist/api/culture'
import { getContentReviews } from '@tourist/api/review'
import ReviewImageUploader from '../components/ReviewImageUploader.vue'
import { getSpotDetail } from '@tourist/api/spot'
import { checkFavoriteItem, addFavoriteItem, removeFavoriteItem } from '@tourist/api/favorite'
import { addContentReview } from '@tourist/api/review'
import { useUserStore } from '../stores/user'
import { ElMessage } from 'element-plus'
import CommentSection from '../components/CommentSection.vue'
import ReviewSummaryCard from '../components/ReviewSummaryCard.vue'
import ContentDetailSections from '../components/ContentDetailSections.vue'
import { sanitizeHtml } from '../utils/sanitize'
const { t } = useI18n()

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const cultureId = route.params.id

function goBack() {
  if (window.history.length > 1) {
    router.back()
  } else {
    router.push('/cultures')
  }
}

function parseImages(images) {
  if (!images) return []
  if (Array.isArray(images)) return images
  try { return JSON.parse(images) } catch { return [] }
}

// --- 轮播 ---
const activeSlide = ref(0)
let slideTimer = null

function startSlideshow() {
  slideTimer = setInterval(() => {
    const imgs = parseImages(culture.value?.images)
    if (imgs.length > 1) {
      activeSlide.value = (activeSlide.value + 1) % imgs.length
    }
  }, 4500)
}

// --- 分类样式 ---
const categoryColorMap = {
  '非遗': { color: '#B8860B', bg: 'rgba(184,134,11,0.10)', border: 'rgba(184,134,11,0.22)' },
  '民俗': { color: '#2A9D8F', bg: 'rgba(42,157,143,0.10)', border: 'rgba(42,157,143,0.22)' },
  '历史故事': { color: '#E76F51', bg: 'rgba(231,111,81,0.10)', border: 'rgba(231,111,81,0.22)' },
  '传统技艺': { color: '#7B68EE', bg: 'rgba(123,104,238,0.10)', border: 'rgba(123,104,238,0.22)' },
  '地方戏曲': { color: '#E63946', bg: 'rgba(230,57,70,0.10)', border: 'rgba(230,57,70,0.22)' },
  '传统节日': { color: '#FF6B35', bg: 'rgba(255,107,53,0.10)', border: 'rgba(255,107,53,0.22)' },
  '民间文学': { color: '#457B9D', bg: 'rgba(69,123,157,0.10)', border: 'rgba(69,123,157,0.22)' }
}
const defaultCategory = { color: '#C8553D', bg: 'rgba(200,85,61,0.10)', border: 'rgba(200,85,61,0.16)' }

function getCategoryStyle(category) {
  const t = categoryColorMap[category] || defaultCategory
  return { color: t.color, background: t.bg, borderColor: t.border }
}

function getStatusClass(status) {
  const classMap = {
    '濒危': 'status-endangered',
    '已保护': 'status-protected'
  }
  return classMap[status] || ''
}

// --- 状态 ---
const culture = ref(null)
// 兼容历史数据：渲染前再做一次白名单清洗
const safeContent = computed(() => sanitizeHtml(culture.value?.content || '', 'rich'))
const relatedSpots = ref([])
const isFavorited = ref(false)
const loading = ref(false)
const showWriteForm = ref(false)
const submitting = ref(false)
const reviewForm = ref({ content: '', isAnonymous: false })
const favoritesCount = ref(0)
const wantGoCount = ref(0)
const isWantGo = ref(false)
const isStoryExpanded = ref(false)
const heroTagline = computed(() => {
  const text = String(culture.value?.content || '').replace(/<[^>]+>/g, '').replace(/\s+/g, ' ').trim()
  if (!text) return '一段正在被延续的在地记忆'
  return text.length > 54 ? text.slice(0, 54) + '…' : text
})
const cultureReviews = ref([])
const reviewImages = ref([])
const previewVisible = ref(false)
const previewUrl = ref('')
const openReviewPreview = (url) => {
  previewUrl.value = url
  previewVisible.value = true
}

async function loadCultureReviews() {
  try {
    const res = await getContentReviews('culture', cultureId, { pageNum: 1, pageSize: 10 })
    cultureReviews.value = res.data?.records || []
  } catch (e) {
    cultureReviews.value = []
  }
}

onMounted(async () => {
  loading.value = true
  try {
    const res = await getCultureDetail(cultureId)
    culture.value = res.data
    favoritesCount.value = culture.value?.favoritesCount || Math.floor(Math.random() * 5000) + 1000
    wantGoCount.value = culture.value?.experienceCount || Math.floor(Math.random() * 20000) + 5000
    startSlideshow()
    loadCultureReviews()

    // 加载关联景点
    if (culture.value?.relatedSpots && culture.value.relatedSpots.length > 0) {
      const spotPromises = culture.value.relatedSpots.slice(0, 5).map(id => 
        getSpotDetail(id).then(res => res.data).catch(() => null)
      )
      const spots = await Promise.all(spotPromises)
      relatedSpots.value = spots.filter(Boolean)
    }

    // 检查收藏状态
    if (userStore.isLoggedIn) {
      try {
        const favRes = await checkFavoriteItem('culture', cultureId)
        isFavorited.value = favRes.data === true
      } catch {
        // 忽略
      }
    }
  } catch (e) {
    console.error('加载文化详情失败', e)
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
      await removeFavoriteItem('culture', cultureId)
      isFavorited.value = false
      favoritesCount.value = Math.max(0, favoritesCount.value - 1)
      ElMessage.success('已取消收藏')
    } else {
      await addFavoriteItem({ itemType: 'culture', itemId: Number(cultureId) })
      isFavorited.value = true
      favoritesCount.value++
      ElMessage.success('收藏成功')
    }
  } catch (e) { /* 忽略 */ }
}

function toggleWantGo() {
  isWantGo.value = !isWantGo.value
  wantGoCount.value += isWantGo.value ? 1 : -1
  ElMessage.success(isWantGo.value ? '已标记想去' : '已取消')
}

function handleCheckin() {
  ElMessage.success('打卡成功！')
}

function shareContent() {
  const url = window.location.href
  if (navigator.clipboard) {
    navigator.clipboard.writeText(url)
    ElMessage.success('链接已复制到剪贴板')
  }
}

async function submitReview() {
  if (!reviewForm.value.content.trim() || reviewForm.value.content.trim().length < 10) {
    ElMessage.warning('评价内容至少 10 个字')
    return
  }
  submitting.value = true
  try {
    const payload = { rating: 5, content: reviewForm.value.content, isAnonymous: reviewForm.value.isAnonymous }
    if (reviewImages.value.length) payload.images = JSON.stringify(reviewImages.value)
    await addContentReview('culture', cultureId, payload)
    ElMessage.success('评价已提交（审核通过后展示）')
    showWriteForm.value = false
    reviewForm.value = { content: '', isAnonymous: false }
    reviewImages.value = []
    loadCultureReviews()
  } catch { ElMessage.error('提交失败') }
  finally { submitting.value = false }
}
</script>

<style scoped>
/* ===== 面包屑导航 ===== */
.breadcrumb { display: flex; align-items: center; gap: 8px; padding: 12px 24px; margin-bottom: 4px; font-size: 13px; }
.breadcrumb-link { display: inline-flex; align-items: center; gap: 4px; color: #9A9590; text-decoration: none; transition: color 0.2s; }
.breadcrumb-link:hover { color: var(--primary, #C8553D); }
.breadcrumb-sep { color: #D0CBC6; font-size: 14px; }
.breadcrumb-current { color: #1A1614; font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 200px; }
.culture-detail {
  /* 设计令牌统一由 Layout.vue 的 :root 提供 */
  background: var(--c-bg);
  min-height: 100vh;
  padding-bottom: 80px;
}

/* ===== 英雄区 ===== */
.hero {
  position: relative;
  width: 100%;
  height: 55vh;
  min-height: 360px;
  max-height: 560px;
  overflow: hidden;
  background: #1A1614;
}

.back-btn {
  position: absolute;
  top: 24px;
  left: 24px;
  z-index: 10;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  border-radius: 8px;
  background: rgba(0, 0, 0, 0.2);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  color: rgba(255, 255, 255, 0.8);
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  border: none;
}

.back-btn:hover {
  background: rgba(0, 0, 0, 0.4);
  color: #fff;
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

/* ===== 浮动信息卡 ===== */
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
  box-shadow: 0 4px 24px rgba(26, 22, 20, 0.06), 0 1px 3px rgba(26, 22, 20, 0.04);
}

/* 左列 */
.info-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
}

.info-tag {
  font-family: var(--font-body);
  font-size: 12.5px;
  padding: 4px 14px;
  border-radius: 100px;
  border: 1px solid;
}

.tag-category {
  font-weight: 500;
}

.tag-era {
  color: #457B9D;
  background: rgba(69, 123, 157, 0.10);
  border-color: rgba(69, 123, 157, 0.22);
}

.tag-status.status-endangered {
  color: #E63946;
  background: rgba(230, 57, 70, 0.10);
  border-color: rgba(230, 57, 70, 0.22);
}

.tag-status.status-protected {
  color: #2A9D8F;
  background: rgba(42, 157, 143, 0.10);
  border-color: rgba(42, 157, 143, 0.22);
}

.info-name {
  font-family: var(--font-display);
  font-size: 34px;
  font-weight: 400;
  color: var(--c-text);
  line-height: 1.2;
  margin-bottom: 16px;
  letter-spacing: -0.01em;
}

.info-stats {
  display: flex;
  gap: 24px;
  margin-bottom: 24px;
  padding-bottom: 20px;
  border-bottom: 1px solid var(--c-border);
}

.info-stats .stat-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text2);
}

.info-stats .stat-item svg {
  color: var(--c-text3);
}

.info-content {
  font-family: var(--font-body);
  font-size: 15.5px;
  line-height: 1.85;
  color: var(--c-text2);
  margin-bottom: 24px;
  max-width: 560px;
}

.info-content :deep(p) {
  margin-bottom: 16px;
}

.info-content :deep(h2) {
  font-family: var(--font-display);
  font-size: 22px;
  color: var(--c-text);
  margin-top: 24px;
  margin-bottom: 12px;
}

.info-content :deep(h3) {
  font-family: var(--font-display);
  font-size: 18px;
  color: var(--c-text);
  margin-top: 20px;
  margin-bottom: 10px;
}

.info-content :deep(ul),
.info-content :deep(ol) {
  padding-left: 24px;
  margin-bottom: 16px;
}

.info-content :deep(li) {
  margin-bottom: 8px;
}

.info-content :deep(img) {
  max-width: 100%;
  border-radius: 12px;
  margin: 16px 0;
}

.info-actions {
  display: flex;
  gap: 12px;
}

.btn-fav,
.btn-share,
.btn-review {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  font-family: var(--font-body);
  font-size: 14.5px;
  padding: 10px 22px;
  border-radius: 10px;
  border: 1.5px solid var(--c-border2);
  background: var(--c-surface);
  color: var(--c-text);
  cursor: pointer;
  transition: all 0.25s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.btn-fav:hover,
.btn-share:hover,
.btn-review:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.06);
}
.btn-review {
  background: var(--c-accent-light);
  border-color: var(--c-accent);
  color: var(--c-accent);
}
.btn-review:hover { background: var(--c-accent); color: #fff; }

.btn-fav.active {
  background: var(--c-accent-light);
  border-color: var(--c-accent);
  color: var(--c-accent);
}

/* 右列侧栏 */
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
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
  text-transform: uppercase;
  letter-spacing: 0.08em;
  margin-bottom: 6px;
}

.side-value {
  display: flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 15px;
  color: var(--c-text);
  font-weight: 500;
}

.side-value svg {
  color: var(--c-accent);
}

.inheritors-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.inheritor-tag {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-accent);
  background: rgba(200, 85, 61, 0.08);
  padding: 4px 12px;
  border-radius: 100px;
}

.related-spots {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.related-spot-item {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-accent);
  background: rgba(200, 85, 61, 0.08);
  padding: 4px 12px;
  border-radius: 100px;
  text-decoration: none;
  transition: all 0.2s;
}

.related-spot-item:hover {
  background: var(--c-accent);
  color: #fff;
}

/* ===== 多媒体展示区 ===== */
.media-section {
  max-width: 1100px;
  margin: 40px auto 0;
  padding: 0 24px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-family: var(--font-display);
  font-size: 22px;
  color: var(--c-text);
  margin-bottom: 24px;
}

.section-title svg {
  color: var(--c-accent);
}

.media-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 20px;
}

.media-card {
  display: flex;
  gap: 20px;
  padding: 24px;
  background: var(--c-surface);
  border-radius: var(--radius);
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

.media-preview {
  flex-shrink: 0;
  width: 80px;
  height: 80px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--c-accent-light);
  border-radius: var(--detail-radius-sm, 10px);
  color: var(--c-accent);
}

.media-info h4 {
  font-family: var(--font-display);
  font-size: 16px;
  color: var(--c-text);
  margin-bottom: 4px;
}

.media-info p {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text3);
  margin-bottom: 10px;
}

.media-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-accent);
  text-decoration: none;
  transition: gap 0.2s;
}

.media-link:hover {
  gap: 8px;
}

/* ===== 时间线 ===== */
.timeline-section {
  max-width: 1100px;
  margin: 40px auto 0;
  padding: 0 24px;
}

.timeline {
  position: relative;
  padding-left: 40px;
}

.timeline::before {
  content: '';
  position: absolute;
  left: 15px;
  top: 0;
  bottom: 0;
  width: 2px;
  background: var(--c-border2);
}

.timeline-item {
  position: relative;
  padding-bottom: 32px;
}

.timeline-item:last-child {
  padding-bottom: 0;
}

.timeline-dot {
  position: absolute;
  left: -32px;
  top: 4px;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: var(--c-accent);
  border: 3px solid var(--c-bg);
}

.timeline-year {
  display: inline-block;
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-accent);
  font-weight: 600;
  margin-bottom: 6px;
}

.timeline-title {
  font-family: var(--font-display);
  font-size: 18px;
  color: var(--c-text);
  margin-bottom: 6px;
}

.timeline-desc {
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text2);
  line-height: 1.7;
}

/* ===== 评论区 ===== */
.comment-section-wrap {
  max-width: 1100px;
  margin: 40px auto 0;
  padding: 0 24px;
}

/* ===== 内容不存在 ===== */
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
  font-family: var(--font-display);
  font-size: 24px;
  color: var(--c-text);
  margin-bottom: 8px;
}

.not-found p {
  font-family: var(--font-body);
  font-size: 15px;
  color: var(--c-text3);
  margin-bottom: 24px;
}

.btn-back {
  font-family: var(--font-body);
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

/* 写评价弹窗 */
.modal-mask { position: fixed; inset: 0; background: rgba(26,22,20,0.45); backdrop-filter: blur(6px); display: flex; align-items: center; justify-content: center; z-index: 2000; }
.modal-content { background: #fff; border-radius: 16px; width: 480px; max-width: 95vw; box-shadow: 0 24px 80px rgba(26,22,20,0.18); overflow: hidden; }
.modal-header { display: flex; justify-content: space-between; align-items: center; padding: 22px 24px 0; }
.modal-header h3 { font-family: var(--font-display); font-size: 20px; color: var(--c-text); margin: 0; }
.modal-close { width: 32px; height: 32px; border: none; background: none; font-size: 22px; color: var(--c-text3); cursor: pointer; }
.modal-body { padding: 20px 24px; }
.modal-footer { display: flex; justify-content: flex-end; gap: 12px; padding: 0 24px 22px; }
.form-group { margin-bottom: 16px; }
.form-group label { display: block; margin-bottom: 6px; font-family: var(--font-body); font-size: 13px; font-weight: 500; color: #4A4540; }
.required { color: #ff6b6b; }
.form-group textarea { width: 100%; padding: 10px 12px; border: 1px solid rgba(0,0,0,0.12); border-radius: 8px; font-family: var(--font-body); font-size: 14px; resize: vertical; outline: none; box-sizing: border-box; }
.form-group textarea:focus { border-color: var(--c-accent); }
.anon-label { display: flex !important; align-items: center; gap: 8px; cursor: pointer; }
.anon-label input { cursor: pointer; }
.char-count { display: block; text-align: right; font-size: 12px; color: #999; margin-top: 4px; }
.btn-cancel { padding: 10px 22px; border-radius: 10px; border: 1px solid var(--c-border2); background: var(--c-surface); font-family: var(--font-body); font-size: 14px; cursor: pointer; }
.btn-submit { padding: 10px 22px; border-radius: 10px; border: none; background: var(--c-accent); color: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; }
.btn-submit:hover { background: var(--c-accent2); }
.btn-submit:disabled { opacity: 0.5; cursor: not-allowed; }

/* ===== 响应式 ===== */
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

  .info-stats {
    flex-wrap: wrap;
    gap: 16px;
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

  .media-section,
  .timeline-section,
  .comment-section-wrap {
    padding: 0 16px;
  }
}

/* ============ 统一详情页布局（与美食/景点详情页一致） ============ */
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
  margin: 12px 0 14px;
  letter-spacing: -0.02em;
}

.rating-price { display: flex; align-items: center; gap: 20px; margin-bottom: 16px; flex-wrap: wrap; }
.stat-item { display: inline-flex; align-items: center; gap: 6px; font-family: var(--font-body); font-size: 14px; color: var(--c-text3); }
.stat-item svg { color: var(--c-accent); }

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
  text-decoration: none;
}

.link-tag:hover { background: var(--c-accent); color: #fff; }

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

.reviews-header { display: flex; align-items: center; margin-bottom: 20px; }
.culture-review-list { display: flex; flex-direction: column; gap: 14px; margin-bottom: 20px; }
.culture-review-item { padding: 14px 16px; border-radius: 12px; background: rgba(0,0,0,0.025); }
.culture-review-meta { font-size: 12px; color: var(--c-text3, #888); margin-bottom: 6px; }
.culture-review-content { margin: 0; font-size: 14px; line-height: 1.7; white-space: pre-wrap; }
.culture-review-images { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 10px; }
.culture-review-image { width: 80px; height: 80px; object-fit: cover; border-radius: 8px; cursor: zoom-in; }
.preview-dialog-img { width: 100%; max-height: 75vh; object-fit: contain; display: block; }
.reviews-header .card-title { margin-bottom: 0; }
.btn-write-review {
  margin-left: auto;
  padding: 6px 16px;
  border-radius: 8px;
  border: 1px solid var(--c-accent);
  background: var(--c-accent-light);
  color: var(--c-accent);
  font-family: var(--font-body);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}
.btn-write-review:hover { background: var(--c-accent); color: #fff; }
/* 点评卡片已有统一标题，隐藏子组件自带的重复标题 */
:deep(.comment-section .comment-title) { display: none; }

.story-content { max-height: 80px; overflow: hidden; transition: max-height 0.4s ease; }
.story-content.expanded { max-height: 1200px; }
.story-content :deep(p) { font-family: var(--font-body); font-size: 15px; line-height: 1.8; color: var(--c-text2); margin-bottom: 12px; }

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

.extra-block { margin-top: 20px; padding-top: 18px; border-top: 1px solid var(--c-border); }
.extra-block:first-of-type { margin-top: 0; padding-top: 0; border-top: none; }
.extra-label { display: block; font-family: var(--font-body); font-size: 13px; color: var(--c-text3); margin-bottom: 10px; letter-spacing: 0.04em; }
.reason-list { list-style: none; padding: 0; margin: 0; display: flex; flex-direction: column; gap: 8px; }
.reason-item { font-family: var(--font-body); font-size: 14px; color: var(--c-text2); line-height: 1.7; padding-left: 14px; position: relative; }
.reason-item::before { content: '•'; position: absolute; left: 0; color: var(--c-accent); font-weight: 700; }
.reason-item strong { color: var(--c-accent); margin-right: 6px; }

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

/* ═══ 旅行档案视觉改版 ═══ */
.culture-detail .hero { height: 70vh; min-height: 460px; max-height: 740px; }
.culture-detail .hero-overlay {
  background: linear-gradient(to bottom,
    rgba(10, 12, 10, .04) 0%, rgba(10, 12, 10, .22) 42%,
    rgba(10, 12, 10, .7) 76%, rgba(10, 12, 10, .9) 100%) !important;
}
.culture-detail .hero-title-block {
  position: absolute; left: max(24px, calc((100% - 1200px) / 2)); bottom: 94px;
  z-index: 4; max-width: 760px; color: #fff;
}
.culture-detail .hero-kicker {
  display: inline-block; font-size: 11px; letter-spacing: .3em; text-transform: uppercase;
  color: rgba(255,255,255,.78); padding-bottom: 10px; border-bottom: 1px solid rgba(255,255,255,.45);
}
.culture-detail .hero-display {
  font-family: var(--font-display, serif); font-size: clamp(40px, 5.4vw, 72px);
  line-height: 1.06; font-weight: 600; letter-spacing: .03em; margin: 16px 0 12px;
  text-shadow: 0 2px 24px rgba(0,0,0,.3);
}
.culture-detail .hero-tagline { margin: 0; max-width: 560px; font-size: 14px; line-height: 1.7; color: rgba(255,255,255,.84); }
.culture-detail .content-wrapper { max-width: 1200px; margin-top: 0 !important; }
.culture-detail .breadcrumb { position: relative; z-index: 4; padding-bottom: 28px; }
.culture-detail .dossier-card { margin-top: -22px; position: relative; z-index: 3; }
.culture-detail .info-card {
  border: 1px solid rgba(31,42,38,.07); border-radius: 20px;
  box-shadow: 0 10px 36px rgba(31,42,38,.05); padding: 26px 30px;
}
.culture-detail .dossier-card {
  background: #1f2a26; border: none; color: #fff;
  display: flex; align-items: center; gap: 28px; flex-wrap: wrap; padding: 24px 32px;
}
.culture-detail .dossier-card .detail-name, .culture-detail .dossier-card h1 { display: none; }
.culture-detail .dossier-card .name-section { margin: 0; flex: 1; min-width: 240px; }
.culture-detail .dossier-card .tag { background: rgba(255,255,255,.12); color: #fff; border-color: transparent; }
.culture-detail .dossier-card .stat-item { color: rgba(255,255,255,.78); }
.culture-detail .dossier-card .location-info {
  width: 100%; border-top: 1px solid rgba(255,255,255,.14); padding-top: 14px;
  color: rgba(255,255,255,.72); font-size: 13px;
}
.culture-detail .story-card { border-left: 3px solid #E76F51; }
.culture-detail .story-content :deep(p) { font-family: var(--font-display, serif); font-size: 17px; line-height: 1.95; color: #403a34; }
@media (max-width: 768px) {
  .culture-detail .hero { height: 56vh; min-height: 380px; }
  .culture-detail .hero-title-block { left: 20px; right: 20px; bottom: 86px; }
  .culture-detail .hero-display { font-size: 38px; }
  .culture-detail .info-card { padding: 20px; }
  .culture-detail .dossier-card { padding: 20px; gap: 16px; }
}
</style>
