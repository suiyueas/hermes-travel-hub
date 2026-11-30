<template>
  <div class="food-detail" v-loading="loading">
    <!-- 美食不存在 -->
    <div v-if="!loading && !food" class="not-found">
      <svg width="64" height="64" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.2">
        <circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/>
      </svg>
      <h2>{{ t('page.notFound') }}</h2>
      <p>该美食可能已被移除或链接无效</p>
      <button class="btn-back" @click="goBack">返回上一页</button>
    </div>

    <template v-if="food">
      <!-- ===== 顶部沉浸区（借鉴文化体验） ===== -->
      <section class="hero" ref="heroRef">
        <!-- 大图轮播 -->
        <div class="hero-carousel" v-if="parseImages(food.images).length">
          <div
            v-for="(img, idx) in parseImages(food.images)"
            :key="idx"
            class="hero-slide"
            :class="{ active: idx === activeSlide }"
            :style="{ backgroundImage: `url(${img})`, transform: `translateY(${parallaxOffset}px)` }"
          />
          <!-- 切换指示器 -->
          <div class="hero-dots" v-if="parseImages(food.images).length > 1">
            <span
              v-for="(_, idx) in parseImages(food.images)"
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

        <div class="hero-title-block">
          <span class="hero-kicker">{{ food.category || '当地美食' }} · {{ food.city }}</span>
          <h1 class="hero-display">{{ food.name }}</h1>
          <p class="hero-tagline">{{ heroTagline }}</p>
        </div>

        <!-- 左上角返回按钮 -->
        <button class="back-btn" @click="goBack" aria-label="返回">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <line x1="19" y1="12" x2="5" y2="12"/><polyline points="12 19 5 12 12 5"/>
          </svg>
          返回
        </button>

        <!-- 右上角分享按钮 -->
        <button class="share-btn" @click="shareContent" aria-label="分享">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/>
            <line x1="8.59" y1="13.51" x2="15.42" y2="17.49"/><line x1="15.41" y1="6.51" x2="8.59" y2="10.49"/>
          </svg>
          分享
        </button>

        <!-- 右下角浮动按钮 -->
        <div class="hero-floating-btns">
          <button
            class="float-btn favorite-btn"
            :class="{ active: isFavorited }"
            @click="toggleFavorite"
          >
            <svg width="24" height="24" viewBox="0 0 24 24" :fill="isFavorited ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="2">
              <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
            </svg>
            <span>{{ favoritesCount }}</span>
          </button>
          <button class="float-btn want-go-btn" @click="toggleWantGo">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M12 2L2 7l10 5 10-5-10-5z"/>
              <path d="M2 17l10 5 10-5"/>
              <path d="M2 12l10 5 10-5"/>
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
        <router-link to="/foods" class="breadcrumb-link">美食</router-link>
        <span class="breadcrumb-sep">›</span>
        <span class="breadcrumb-current">{{ food.name }}</span>
      </nav>

      <!-- ===== 信息分层区（卡片式分组） ===== -->
      <div class="content-wrapper">
        <ReviewSummaryCard content-type="food" :content-id="foodId" />
        <!-- 1. 名称 & 标签区 -->
        <section class="info-card dossier-card reveal-up">
          <div class="name-section">
            <h1 class="food-name">{{ food.name }}</h1>
            <div class="rating-price">
              <span class="price" v-if="food.price">¥{{ food.price }}/人</span>
              <span class="price" v-else>¥58/人</span>
            </div>
            <div class="tags-row">
              <span class="tag" v-for="tag in foodTags" :key="tag">{{ tag }}</span>
            </div>
          </div>
          <div class="location-info">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/>
            </svg>
            {{ food.city }} · 当地特色美食
          </div>
        </section>

        <!-- 2. 风味故事 -->
        <section class="info-card story-card reveal-up" style="animation-delay: 0.1s">
          <h2 class="card-title">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M12 20h9"/><path d="M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z"/>
            </svg>
            风味故事
          </h2>
          <div class="story-content" :class="{ expanded: isStoryExpanded }">
            <p>{{ food.summary || '暂无详细介绍' }}</p>
          </div>
          <button class="expand-btn" @click="isStoryExpanded = !isStoryExpanded" v-if="food.summary && food.summary.length > 100">
            {{ isStoryExpanded ? '收起' : '展开全部' }}
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" :class="{ rotated: isStoryExpanded }">
              <polyline points="6 9 12 15 18 9"/>
            </svg>
          </button>
        </section>

        <!-- 结构化详细介绍 -->
        <ContentDetailSections :detail="food.detail" />

        <!-- 3. 关联景点 -->
        <section class="info-card reveal-up" style="animation-delay: 0.15s" v-if="relatedSpots.length">
          <h2 class="card-title">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/>
            </svg>
            关联景点
          </h2>
          <div class="spots-list">
            <router-link
              v-for="spot in relatedSpots"
              :key="spot.id"
              :to="`/spots/${spot.id}`"
              class="spot-card"
            >
              <div class="spot-img" :style="{ backgroundImage: spot.images ? `url(${parseImages(spot.images)[0]})` : '' }"></div>
              <div class="spot-info">
                <h4>{{ spot.name }}</h4>
                <p>{{ spot.city }}</p>
              </div>
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <polyline points="9 18 15 12 9 6"/>
              </svg>
            </router-link>
          </div>
        </section>

        <!-- 5. 用户点评 -->
        <section class="info-card reveal-up" style="animation-delay: 0.25s">
          <h2 class="card-title">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
            </svg>
            用户点评
            <span class="review-count">({{ reviews.length }})</span>
            <button class="btn-write-review" @click="showWriteForm = true">写点评</button>
          </h2>
          <div class="review-tabs">
            <button
              v-for="tab in reviewTabs"
              :key="tab.value"
              class="review-tab"
              :class="{ active: activeReviewTab === tab.value }"
              @click="activeReviewTab = tab.value"
            >
              {{ tab.label }}
            </button>
          </div>
          <div class="reviews-list">
            <div v-for="review in filteredReviews" :key="review.id" class="review-item">
              <div class="review-header">
                <div class="review-user">
                  <div class="user-avatar">{{ review.username?.charAt(0) || '?' }}</div>
                  <div class="user-info">
                    <span class="user-name">{{ review.username }}</span>
                    <span class="review-time">{{ formatDate(review.createdAt) }}</span>
                  </div>
                </div>
              </div>
              <p class="review-content">{{ review.content }}</p>
              <div class="review-images" v-if="review.images && parseImages(review.images).length">
                <img
                  v-for="(img, idx) in parseImages(review.images).slice(0, 3)"
                  :key="idx"
                  :src="img"
                  :alt="`评价图片 ${idx + 1}`"
                  loading="lazy"
                  class="review-img previewable"
                  @click="openReviewPreview(img)"
                />
              </div>
              <div class="review-actions">
                <button class="action-btn" :class="{ liked: review.isLikedByMe }" @click="handleReviewLike(review)">
                  <svg width="14" height="14" viewBox="0 0 24 24" :fill="review.isLikedByMe ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="2">
                    <path d="M14 9V5a3 3 0 0 0-3-3l-4 9v11h11.28a2 2 0 0 0 2-1.7l1.38-9a2 2 0 0 0-2-2.3zM7 22H4a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2h3"/>
                  </svg>
                  {{ review.likes || 0 }}
                </button>
                <button class="action-btn">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
                  </svg>
                  回复
                </button>
                <button class="action-btn" @click="handleReport(review)">🚩 举报</button>
              </div>
            </div>
            <div v-if="!filteredReviews.length" class="no-reviews">
              暂无点评，快来分享你的美食体验吧~
            </div>
          </div>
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

    <!-- 写点评弹窗 -->
    <div v-if="showWriteForm" class="modal-mask" @click.self="showWriteForm = false">
      <div class="modal-content">
        <div class="modal-header"><h3>写点评</h3><button class="modal-close" @click="showWriteForm = false">&times;</button></div>
        <div class="modal-body">
          <div class="form-group"><label>点评内容 <span class="required">*</span></label><textarea v-model="reviewForm.content" rows="4" placeholder="分享你的美食体验..." maxlength="500"></textarea><span class="char-count">{{ (reviewForm.content || '').length }}/500</span></div>
          <div class="form-group"><label class="anon-label"><input type="checkbox" v-model="reviewForm.isAnonymous" /> 匿名点评（不展示用户名）</label></div>
          <div class="form-group"><label>上传图片（最多9张）</label><ReviewImageUploader v-model="reviewImages" /></div>
        </div>
        <div class="modal-footer"><button class="btn-cancel" @click="showWriteForm = false">取消</button><button class="btn-submit" @click="submitReview" :disabled="submitting">{{ submitting ? '提交中...' : '提交点评' }}</button></div>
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
import { getFoodDetail } from '@tourist/api/food'
import { getSpotDetail } from '@tourist/api/spot'
import { checkFavoriteItem, addFavoriteItem, removeFavoriteItem } from '@tourist/api/favorite'
import { getContentReviews, addContentReview, reportReview } from '@tourist/api/review'
import { getContentStats } from '@tourist/api/stats'
import ReviewSummaryCard from '../components/ReviewSummaryCard.vue'
import ContentDetailSections from '../components/ContentDetailSections.vue'
import { useUserStore } from '../stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import ReviewImageUploader from '../components/ReviewImageUploader.vue'
const { t } = useI18n()

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const foodId = route.params.id

function goBack() {
  if (window.history.length > 1) {
    router.back()
  } else {
    router.push('/foods')
  }
}

// --- 滚动视差 ---
const heroRef = ref(null)
const isScrolled = ref(false)
const parallaxOffset = ref(0)

function handleScroll() {
  const scrollY = window.scrollY
  isScrolled.value = scrollY > 50
  parallaxOffset.value = scrollY * 0.3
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
    const imgs = parseImages(food.value?.images)
    if (imgs.length > 1) {
      activeSlide.value = (activeSlide.value + 1) % imgs.length
    }
  }, 4500)
}

// --- 状态 ---
const food = ref(null)
const relatedSpots = ref([])
const isFavorited = ref(false)
const loading = ref(false)
const isStoryExpanded = ref(false)
const heroTagline = computed(() => {
  const text = String(food.value?.summary || '').replace(/\s+/g, ' ').trim()
  if (!text) return '一口尝到当地人的生活'
  return text.length > 54 ? text.slice(0, 54) + '…' : text
})
const activeReviewTab = ref('hot')
const reviews = ref([])
const reviewImages = ref([])
const previewVisible = ref(false)
const previewUrl = ref('')
const openReviewPreview = (url) => {
  previewUrl.value = url
  previewVisible.value = true
}
const favoritesCount = ref(0)
const wantGoCount = ref(0)
const isWantGo = ref(false)
const showWriteForm = ref(false)
const submitting = ref(false)
const reviewForm = ref({ content: '', isAnonymous: false })

// 美食标签
const foodTags = computed(() => {
  if (food.value?.tags) {
    try {
      return JSON.parse(food.value.tags)
    } catch {}
  }
  return ['本地人推荐', '非遗美食', '百年老店']
})

// 点评标签
const reviewTabs = [
  { label: '最热', value: 'hot' },
  { label: '最新', value: 'new' },
  { label: '有图', value: 'image' }
]

// 过滤后的点评
const filteredReviews = computed(() => {
  let result = [...reviews.value]
  if (activeReviewTab.value === 'new') {
    result.sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt))
  } else if (activeReviewTab.value === 'image') {
    result = result.filter(r => r.images && parseImages(r.images).length > 0)
  }
  return result
})

// 格式化日期
function formatDate(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

// 获取星级显示
function getStars(rating) {
  const r = Math.round(rating || 5)
  return '★'.repeat(r) + '☆'.repeat(5 - r)
}

async function handleReport(review) {
  try {
    const { value } = await ElMessageBox.prompt('请说明举报理由（至少5个字）', '举报评价', {
      confirmButtonText: '提交举报', cancelButtonText: '取消', inputPlaceholder: '例如：包含广告或人身攻击'
    })
    if (!value || value.trim().length < 5) { ElMessage.warning('举报理由至少 5 个字'); return }
    await reportReview(review.id, value.trim())
    ElMessage.success('举报已提交，管理员会尽快处理')
  } catch (e) { /* 取消或失败 */ }
}

async function submitReview() {
  if (!reviewForm.value.content.trim() || reviewForm.value.content.trim().length < 10) {
    ElMessage.warning('点评内容至少 10 个字')
    return
  }
  submitting.value = true
  try {
    const payload = { rating: 5, content: reviewForm.value.content, isAnonymous: reviewForm.value.isAnonymous }
    if (reviewImages.value.length) payload.images = JSON.stringify(reviewImages.value)
    await addContentReview('food', foodId, payload)
    ElMessage.success('点评已提交（审核通过后展示）')
    showWriteForm.value = false
    reviewForm.value = { content: '', isAnonymous: false }
    reviewImages.value = []
    const reviewRes = await getContentReviews('food', foodId, { pageNum: 1, pageSize: 20 })
    reviews.value = reviewRes.data?.rows || []
  } catch { ElMessage.error('提交失败') }
  finally { submitting.value = false }
}

onMounted(async () => {
  loading.value = true
  window.addEventListener('scroll', handleScroll)
  try {
    const res = await getFoodDetail(foodId)
    food.value = res.data
    startSlideshow()

    // 收藏/想去计数来自后端真实统计（无数据时为 0，不再用随机数伪造）
    try {
      const statsRes = await getContentStats('food', foodId)
      favoritesCount.value = statsRes.data?.favoriteCount || 0
      wantGoCount.value = statsRes.data?.wantGoCount || 0
    } catch {
      favoritesCount.value = 0
      wantGoCount.value = 0
    }

    // 加载关联景点
    if (food.value?.relatedSpots) {
      let spotIds = []
      try {
        spotIds = JSON.parse(food.value.relatedSpots)
      } catch {
        spotIds = []
      }
      if (Array.isArray(spotIds) && spotIds.length > 0) {
        const spotPromises = spotIds.slice(0, 5).map(id => 
          getSpotDetail(id).then(res => res.data).catch(() => null)
        )
        const spots = await Promise.all(spotPromises)
        relatedSpots.value = spots.filter(Boolean)
      }
    }

    // 加载点评
    try {
      const reviewRes = await getContentReviews('food', foodId, { pageNum: 1, pageSize: 20, sort: 'hot' })
      reviews.value = reviewRes.data?.rows || []
    } catch {
      // 忽略
    }

    // 检查收藏状态
    if (userStore.isLoggedIn) {
      try {
        const favRes = await checkFavoriteItem('food', foodId)
        isFavorited.value = favRes.data === true
      } catch {
        // 忽略
      }
    }
  } catch (e) {
    // 忽略
  } finally {
    loading.value = false
  }
})

onUnmounted(() => {
  if (slideTimer) clearInterval(slideTimer)
  window.removeEventListener('scroll', handleScroll)
})

async function toggleFavorite() {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  try {
    if (isFavorited.value) {
      await removeFavoriteItem('food', foodId)
      isFavorited.value = false
      favoritesCount.value = Math.max(0, favoritesCount.value - 1)
      ElMessage.success('已取消收藏')
    } else {
      await addFavoriteItem({ itemType: 'food', itemId: Number(foodId) })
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

function shareContent() {
  const url = window.location.href
  if (navigator.clipboard) {
    navigator.clipboard.writeText(url)
    ElMessage.success('链接已复制到剪贴板')
  }
}

function handleCheckin() {
  // 打卡功能
  ElMessage.success('打卡成功！')
}

async function handleReviewLike(review) {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  review.isLikedByMe = !review.isLikedByMe
  review.likes = (review.likes || 0) + (review.isLikedByMe ? 1 : -1)
}
</script>

<style scoped>
/* ===== 面包屑导航 ===== */
.breadcrumb { display: flex; align-items: center; gap: 8px; padding: 12px 24px; margin-bottom: 4px; font-size: 13px; }
.breadcrumb-link { display: inline-flex; align-items: center; gap: 4px; color: #9A9590; text-decoration: none; transition: color 0.2s; }
.breadcrumb-link:hover { color: var(--primary, #C8553D); }
.breadcrumb-sep { color: #D0CBC6; font-size: 14px; }
.breadcrumb-current { color: #1A1614; font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 200px; }
/* ========== 变量（地域色调） ========== */
.food-detail {
  /* 设计令牌统一由 Layout.vue 的 :root 提供 */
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

@keyframes heartBeat {
  0% { transform: scale(1); }
  25% { transform: scale(1.3); }
  50% { transform: scale(1); }
  75% { transform: scale(1.15); }
  100% { transform: scale(1); }
}

.reveal-up {
  animation: revealUp 0.7s cubic-bezier(0.16, 1, 0.3, 1) both;
}

/* ========== 沉浸式英雄区 ========== */
.hero {
  position: relative;
  width: 100%;
  height: 65vh;
  min-height: 400px;
  max-height: 650px;
  overflow: hidden;
  background: linear-gradient(135deg, #1a1614 0%, #2d1f1a 100%);
}

/* --- 返回按钮和分享按钮 --- */
.back-btn {
  position: absolute;
  top: 24px;
  left: 24px;
  z-index: 10;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 500;
  color: rgba(255,255,255,0.8);
  background: rgba(0,0,0,0.2);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  border: none;
  cursor: pointer;
  padding: 8px 16px;
  border-radius: 8px;
  width: fit-content;
  transition: all 0.2s;
}

.back-btn:hover {
  background: rgba(0,0,0,0.4);
  color: #fff;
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
  font-weight: 500;
  color: rgba(255,255,255,0.8);
  background: rgba(0,0,0,0.2);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  border: none;
  cursor: pointer;
  padding: 8px 16px;
  border-radius: 8px;
  width: fit-content;
  transition: all 0.2s;
}

.share-btn:hover {
  background: rgba(0,0,0,0.4);
  color: #fff;
}

/* --- 大图轮播 --- */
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
  transition: opacity 1.2s ease, transform 0.1s linear;
  will-change: transform;
}

.hero-slide.active {
  opacity: 1;
}

.hero-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(
    to bottom,
    rgba(26, 22, 20, 0) 30%,
    rgba(26, 22, 20, 0.3) 60%,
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
  bottom: 25%;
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

/* --- 右下角浮动按钮 --- */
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

.float-btn:hover {
  transform: translateY(-2px) scale(1.02);
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.2);
}

.float-btn.active {
  color: var(--c-accent);
}

.float-btn.active svg {
  animation: heartBeat 0.6s ease;
}

.want-go-btn {
  background: var(--c-accent);
  color: #fff;
}

/* ========== 内容包装器 ========== */
.content-wrapper {
  max-width: 900px;
  margin: 0 auto;
  padding: 0 20px;
  margin-top: -40px;
  position: relative;
  z-index: 2;
}

/* ========== 信息卡片 ========== */
.info-card {
  background: var(--c-surface);
  border-radius: var(--radius);
  padding: 24px;
  margin-bottom: 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
  transition: transform 0.3s ease, box-shadow 0.3s ease;
}

.info-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.08);
}

/* --- 名称标签区 --- */
.name-section {
  margin-bottom: 16px;
}

.food-name {
  font-family: var(--font-display);
  font-size: 32px;
  font-weight: 700;
  color: var(--c-text);
  margin-bottom: 12px;
  letter-spacing: -0.02em;
}

.rating-price {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 16px;
}

.rating {
  display: flex;
  align-items: center;
  gap: 8px;
}

.stars {
  color: #FFB800;
  font-size: 18px;
  letter-spacing: 2px;
}

.rating-num {
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 700;
  color: var(--c-text);
}

.price {
  font-family: var(--font-body);
  font-size: 20px;
  font-weight: 600;
  color: var(--c-accent);
}

.tags-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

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

.location-info svg {
  color: var(--c-accent);
}

/* --- 风味故事 --- */
.story-card .card-title {
  margin-bottom: 16px;
}

.story-content {
  max-height: 80px;
  overflow: hidden;
  transition: max-height 0.4s ease;
}

.story-content.expanded {
  max-height: 500px;
}

.story-content p {
  font-family: var(--font-body);
  font-size: 15px;
  line-height: 1.8;
  color: var(--c-text2);
}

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
  transition: gap 0.2s;
}

.expand-btn:hover {
  gap: 10px;
}

.expand-btn svg {
  transition: transform 0.3s;
}

.expand-btn svg.rotated {
  transform: rotate(180deg);
}

/* --- 卡片标题 --- */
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

.card-title svg {
  color: var(--c-accent);
}
.btn-write-review {
  margin-left: auto; padding: 6px 16px; border-radius: 8px; border: 1px solid var(--c-accent); background: var(--c-accent-light); color: var(--c-accent); font-family: var(--font-body); font-size: 13px; cursor: pointer; transition: all 0.2s;
}
.btn-write-review:hover { background: var(--c-accent); color: #fff; }

.review-count {
  font-size: 16px;
  color: var(--c-text3);
  font-weight: 400;
}

/* --- 关联景点 --- */
.spots-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.spot-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 12px;
  background: var(--c-bg);
  border-radius: var(--detail-radius-sm, 10px);
  text-decoration: none;
  transition: all 0.2s;
}

.spot-card:hover {
  background: var(--c-accent-light);
  transform: translateX(4px);
}

.spot-img {
  width: 60px;
  height: 60px;
  border-radius: 12px;
  background: linear-gradient(135deg, #e6e1dc, #d5cec6);
  background-size: cover;
  background-position: center;
  flex-shrink: 0;
}

.spot-info {
  flex: 1;
}

.spot-info h4 {
  font-family: var(--font-body);
  font-size: 15px;
  font-weight: 600;
  color: var(--c-text);
  margin-bottom: 4px;
}

.spot-info p {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text3);
}

.spot-card svg {
  color: var(--c-text3);
  flex-shrink: 0;
}

/* --- 用户点评 --- */
.review-tabs {
  display: flex;
  gap: 8px;
  margin-bottom: 20px;
}

.review-tab {
  padding: 8px 20px;
  border: 1px solid var(--c-border);
  border-radius: 100px;
  background: none;
  color: var(--c-text2);
  font-family: var(--font-body);
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
}

.review-tab:hover {
  border-color: var(--c-accent);
  color: var(--c-accent);
}

.review-tab.active {
  background: var(--c-accent);
  border-color: var(--c-accent);
  color: #fff;
}

.reviews-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.review-item {
  padding-bottom: 20px;
  border-bottom: 1px solid var(--c-border);
}

.review-item:last-child {
  border-bottom: none;
}

.review-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.review-user {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--c-accent), var(--c-accent2));
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 600;
}

.user-info {
  display: flex;
  flex-direction: column;
}

.user-name {
  font-family: var(--font-body);
  font-size: 15px;
  font-weight: 600;
  color: var(--c-text);
}

.review-time {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
}

.review-rating .stars {
  font-size: 14px;
}

.review-content {
  font-family: var(--font-body);
  font-size: 15px;
  line-height: 1.7;
  color: var(--c-text2);
  margin-bottom: 12px;
}

.review-images {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}

.review-img {
  width: 80px;
  height: 80px;
  border-radius: 8px;
  object-fit: cover;
  background: var(--c-bg);
}
.review-img.previewable { cursor: zoom-in; }
.preview-dialog-img { width: 100%; max-height: 75vh; object-fit: contain; display: block; }

.review-actions {
  display: flex;
  gap: 20px;
}

.action-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border: none;
  background: none;
  color: var(--c-text3);
  font-family: var(--font-body);
  font-size: 13px;
  cursor: pointer;
  transition: color 0.2s;
}

.action-btn:hover {
  color: var(--c-accent);
}

.action-btn.liked {
  color: var(--c-accent);
}

.no-reviews {
  text-align: center;
  padding: 40px 20px;
  font-family: var(--font-body);
  font-size: 15px;
  color: var(--c-text3);
}

/* ========== 底部操作栏 ========== */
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
  background: rgba(255,255,255,0.95);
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

.bar-btn:hover, .bar-btn.active {
  color: var(--c-accent2);
}

/* 写点评弹窗 */
.modal-mask { position: fixed; inset: 0; background: rgba(26,22,20,0.45); backdrop-filter: blur(6px); display: flex; align-items: center; justify-content: center; z-index: 2000; }
.modal-content { background: #fff; border-radius: 16px; width: 480px; max-width: 95vw; box-shadow: 0 24px 80px rgba(26,22,20,0.18); overflow: hidden; }
.modal-header { display: flex; justify-content: space-between; align-items: center; padding: 22px 24px 0; }
.modal-header h3 { font-family: 'DM Serif Display','Noto Serif SC',Georgia,serif; font-size: 20px; color: #1A1614; margin: 0; }
.modal-close { width: 32px; height: 32px; border: none; background: none; font-size: 22px; color: #8A8580; cursor: pointer; }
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
.btn-cancel { padding: 10px 22px; border-radius: 10px; border: 1px solid rgba(0,0,0,0.12); background: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; }
.btn-submit { padding: 10px 22px; border-radius: 10px; border: none; background: var(--c-accent); color: #fff; font-family: var(--font-body); font-size: 14px; cursor: pointer; }
.btn-submit:hover { background: var(--c-accent2); }
.btn-submit:disabled { opacity: 0.5; cursor: not-allowed; }

/* ========== 响应式 ========== */
@media (max-width: 768px) {
  .hero {
    height: 50vh;
    min-height: 320px;
  }

  .back-btn {
    top: 16px;
    left: 16px;
    padding: 6px 12px;
    font-size: 13px;
  }

  .share-btn {
    top: 16px;
    right: 16px;
    padding: 6px 12px;
    font-size: 13px;
  }

  .hero-floating-btns {
    right: 16px;
    bottom: 30%;
  }

  .float-btn {
    padding: 10px 16px;
    font-size: 13px;
  }

  .content-wrapper {
    margin-top: -30px;
    padding: 0 12px;
  }

  .info-card {
    padding: 20px;
    margin-bottom: 12px;
  }

  .food-name {
    font-size: 26px;
  }

  .rating-num {
    font-size: 20px;
  }

  .price {
    font-size: 18px;
  }

  .recommend-card {
    flex: 0 0 160px;
  }

  .recommend-img {
    height: 100px;
  }

  .bottom-bar {
    padding: 12px 16px;
  }

  .main-action-btn {
    padding: 12px 24px;
    font-size: 15px;
  }
}

/* ========== 美食不存在 ========== */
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

/* ═══ 旅行档案视觉改版 ═══ */
.food-detail .hero { height: 68vh; min-height: 440px; max-height: 720px; }
.food-detail .hero-overlay {
  background: linear-gradient(to bottom,
    rgba(10, 12, 10, .04) 0%, rgba(10, 12, 10, .22) 42%,
    rgba(10, 12, 10, .7) 76%, rgba(10, 12, 10, .9) 100%) !important;
}
.food-detail .hero-title-block {
  position: absolute; left: max(24px, calc((100% - 1200px) / 2)); bottom: 94px;
  z-index: 4; max-width: 760px; color: #fff;
}
.food-detail .hero-kicker {
  display: inline-block; font-size: 11px; letter-spacing: .3em; text-transform: uppercase;
  color: rgba(255,255,255,.78); padding-bottom: 10px; border-bottom: 1px solid rgba(255,255,255,.45);
}
.food-detail .hero-display {
  font-family: var(--font-display, serif); font-size: clamp(40px, 5.4vw, 72px);
  line-height: 1.06; font-weight: 600; letter-spacing: .03em; margin: 16px 0 12px;
  text-shadow: 0 2px 24px rgba(0,0,0,.3);
}
.food-detail .hero-tagline { margin: 0; max-width: 560px; font-size: 14px; line-height: 1.7; color: rgba(255,255,255,.84); }
.food-detail .content-wrapper { max-width: 1200px; margin-top: 0 !important; }
.food-detail .breadcrumb { position: relative; z-index: 4; padding-bottom: 28px; }
.food-detail .dossier-card { margin-top: -22px; position: relative; z-index: 3; }
.food-detail .info-card {
  border: 1px solid rgba(31,42,38,.07); border-radius: 20px;
  box-shadow: 0 10px 36px rgba(31,42,38,.05); padding: 26px 30px;
}
.food-detail .dossier-card {
  background: #1f2a26; border: none; color: #fff;
  display: flex; align-items: center; gap: 28px; flex-wrap: wrap; padding: 24px 32px;
}
.food-detail .dossier-card .food-name, .food-detail .dossier-card h1 { display: none; }
.food-detail .dossier-card .name-section { margin: 0; flex: 1; min-width: 220px; }
.food-detail .dossier-card .price { color: #ffb08a; font-size: 20px; font-weight: 700; }
.food-detail .dossier-card .tag { background: rgba(255,255,255,.12); color: #fff; border-color: transparent; }
.food-detail .dossier-card .location-info {
  width: 100%; border-top: 1px solid rgba(255,255,255,.14); padding-top: 14px;
  color: rgba(255,255,255,.72); font-size: 13px;
}
.food-detail .story-card { border-left: 3px solid #E76F51; }
.food-detail .story-content p { font-family: var(--font-display, serif); font-size: 17px; line-height: 1.95; color: #403a34; }
@media (max-width: 768px) {
  .food-detail .hero { height: 54vh; min-height: 360px; }
  .food-detail .hero-title-block { left: 20px; right: 20px; bottom: 86px; }
  .food-detail .hero-display { font-size: 38px; }
  .food-detail .info-card { padding: 20px; }
  .food-detail .dossier-card { padding: 20px; gap: 16px; }
}
</style>
