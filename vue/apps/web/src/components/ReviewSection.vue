<template>
  <div class="review-section">
    <!-- 统一标题栏（与美食/文化详情页一致） -->
    <div class="reviews-header">
      <h3>用户点评</h3>
      <span class="review-count">({{ stats?.totalCount || reviews.length || 0 }})</span>
      <button class="btn-write-review" @click="showWriteForm = true">写点评</button>
    </div>

    <!-- 评分统计 -->
    <div class="review-stats" v-if="stats">
      <div class="stats-overview">
        <div class="avg-rating">
          <span class="rating-number">{{ stats.avgRating?.toFixed(1) || '0.0' }}</span>
          <div class="rating-stars">
            <span v-for="i in 5" :key="i" class="star" :class="{ filled: i <= Math.round(stats.avgRating || 0) }">★</span>
          </div>
          <span class="review-count">{{ stats.totalCount || 0 }} 条评价</span>
        </div>
        <div class="rating-distribution">
          <div v-for="i in 5" :key="i" class="distribution-item">
            <span class="label">{{ 6 - i }}星</span>
            <div class="bar">
              <div class="bar-fill" :style="{ width: getPercent(6 - i) + '%' }"></div>
            </div>
            <span class="count">{{ getCount(6 - i) }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 筛选条件 -->
    <div class="review-filters">
      <button v-for="filter in filters" :key="filter.value" class="filter-btn"
        :class="{ active: activeFilter === filter.value }"
        @click="activeFilter = filter.value; loadReviews()">
        {{ filter.label }}
      </button>
    </div>

    <!-- 评价列表 -->
    <div class="review-list">
      <div v-for="review in reviews" :key="review.id" class="review-item">
        <div class="review-header">
          <div class="user-info">
            <div class="avatar">{{ review.username?.charAt(0) || '用' }}</div>
            <div class="user-detail">
              <span class="username">{{ review.username || '匿名用户' }}</span>
              <span class="time">{{ formatTime(review.createdAt) }}</span>
            </div>
          </div>
          <div class="rating-stars small">
            <span v-for="i in 5" :key="i" class="star" :class="{ filled: i <= review.rating }">★</span>
          </div>
        </div>
        <div v-if="review.title" class="review-title">{{ review.title }}</div>
        <div class="review-content">{{ review.content }}</div>
        <div v-if="review.images" class="review-images">
          <img v-for="(img, index) in parseImages(review.images)" :key="index" :src="img" class="review-image" />
        </div>
        <div class="review-actions">
          <button class="action-btn" :class="{ liked: review.isLiked }" @click="handleLike(review)">
            <span>👍</span> {{ review.likes || 0 }}
          </button>
          <button class="action-btn" @click="toggleReplyForm(review.id)">
            <span>💬</span> {{ review.replyCount || 0 }}
          </button>
          <button class="action-btn report-btn" @click="handleReport(review)">
            <span>🚩</span> 举报
          </button>
        </div>
        <div v-if="replyFormVisible === review.id" class="reply-form">
          <input v-model="replyContent" placeholder="写回复..." class="reply-input" @keyup.enter="submitReply(review.id)" />
          <button class="submit-btn" @click="submitReply(review.id)">发送</button>
        </div>
      </div>
      <div v-if="hasMore" class="load-more">
        <button @click="loadMore" class="load-more-btn">加载更多</button>
      </div>
      <div v-if="!loading && reviews.length === 0" class="empty-state">
        <p>暂无评价</p>
      </div>
    </div>

    <!-- 写评价弹窗 -->
    <div v-if="showWriteForm" class="modal-overlay" @click.self="showWriteForm = false">
      <div class="modal-content">
        <div class="modal-header">
          <h3>写评价</h3>
          <button class="close-btn" @click="showWriteForm = false">×</button>
        </div>
        <div class="modal-body">
          <div class="form-group">
            <label>评分</label>
            <div class="rating-select">
              <span v-for="i in 5" :key="i" class="star" :class="{ filled: i <= form.rating }" @click="form.rating = i">★</span>
            </div>
          </div>
          <div class="form-group">
            <label>标题（可选）</label>
            <input v-model="form.title" placeholder="一句话概括你的体验" maxlength="50" />
          </div>
          <div class="form-group">
            <label>评价内容 <span class="required">*</span></label>
            <textarea v-model="form.content" placeholder="分享你的体验，至少10个字..." rows="4" maxlength="500"></textarea>
            <span class="char-count">{{ form.content?.length || 0 }}/500</span>
          </div>
          <div class="form-group">
            <label class="anon-label">
              <input type="checkbox" v-model="form.isAnonymous" />
              匿名点评（不展示用户名）
            </label>
          </div>
          <div class="form-group">
            <label>上传图片（最多9张）</label>
            <div class="image-upload-area">
              <div v-for="(img, idx) in uploadedImages" :key="idx" class="image-preview">
                <img :src="img" />
                <button class="remove-img-btn" @click="removeImage(idx)">×</button>
              </div>
              <label v-if="uploadedImages.length < 9" class="upload-btn">
                <input type="file" accept="image/*" multiple hidden @change="handleImageUpload" />
                <span>+</span>
              </label>
            </div>
            <span v-if="uploading" class="upload-hint">上传中...</span>
          </div>
        </div>
        <div class="modal-footer">
          <button class="cancel-btn" @click="showWriteForm = false">取消</button>
          <button class="submit-btn" @click="submitReview" :disabled="submitting">
            {{ submitting ? '提交中...' : '提交评价' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getReviews, addReview, toggleLike, addReply, getReplies, getReviewStats, reportReview } from '@tourist/api/review'
import request from '@tourist/api/request'
import { ElMessage, ElMessageBox } from 'element-plus'

const props = defineProps({
  spotId: { type: [Number, String], required: true }
})

const reviews = ref([])
const stats = ref(null)
const loading = ref(false)
const hasMore = ref(true)
const pageNum = ref(1)
const pageSize = 10

const activeFilter = ref('all')
const filters = [
  { label: '全部', value: 'all' },
  { label: '有图', value: 'image' },
  { label: '最新', value: 'newest' },
  { label: '最高分', value: 'highest' }
]

const showWriteForm = ref(false)
const submitting = ref(false)
const form = ref({ rating: 5, title: '', content: '', isAnonymous: false })
const replyFormVisible = ref(null)
const replyContent = ref('')
const uploadedImages = ref([])
const uploading = ref(false)

const getPercent = (rating) => {
  if (!stats.value || !stats.value.totalCount) return 0
  return Math.round((getCount(rating) / stats.value.totalCount) * 100)
}

const getCount = (rating) => {
  if (!stats.value) return 0
  return stats.value[`rating${rating}Count`] || 0
}

const loadReviews = async (reset = true) => {
  if (reset) { pageNum.value = 1; reviews.value = [] }
  loading.value = true
  try {
    const params = { pageNum: pageNum.value, pageSize }
    if (activeFilter.value === 'image') params.hasImage = true
    else if (activeFilter.value === 'highest') { params.rating = 5; params.sort = 'highest' }
    else if (activeFilter.value === 'newest') params.sort = 'newest'

    const res = await getReviews(props.spotId, params)
    if (res.code === 200) {
      const newReviews = res.data?.rows || []
      if (reset) reviews.value = newReviews
      else reviews.value.push(...newReviews)
      hasMore.value = newReviews.length >= pageSize
    }
    // 首次加载时请求服务端统计
    if (reset && !stats.value) {
      loadStats()
    }
  } catch (error) { console.error('加载评价失败:', error) }
  finally { loading.value = false }
}

const loadStats = async () => {
  try {
    const res = await getReviewStats(props.spotId)
    if (res.code === 200 && res.data) {
      stats.value = res.data
    }
  } catch { /* 使用客户端 fallback */ }
}

const loadMore = () => { pageNum.value++; loadReviews(false) }

const handleImageUpload = async (e) => {
  const files = e.target.files
  if (!files || !files.length) return
  const remaining = 9 - uploadedImages.value.length
  if (remaining <= 0) { alert('最多上传9张图片'); return }
  const toUpload = Math.min(files.length, remaining)
  uploading.value = true
  for (let i = 0; i < toUpload; i++) {
    const formData = new FormData()
    formData.append('file', files[i])
    try {
      const res = await request.post('/upload/image', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
      })
      if (res.code === 200) {
        uploadedImages.value.push(res.data.url)
      }
    } catch (err) { console.error('图片上传失败:', err) }
  }
  uploading.value = false
  e.target.value = ''
}

const removeImage = (index) => {
  uploadedImages.value.splice(index, 1)
}

const handleLike = async (review) => {
  try {
    await toggleLike(props.spotId, review.id)
    review.isLiked = !review.isLiked
    review.likes = (review.likes || 0) + (review.isLiked ? 1 : -1)
  } catch (error) { console.error('点赞失败:', error) }
}

const toggleReplyForm = (reviewId) => {
  replyFormVisible.value = replyFormVisible.value === reviewId ? null : reviewId
  replyContent.value = ''
}

const submitReply = async (reviewId) => {
  if (!replyContent.value.trim()) return
  try {
    await addReply(props.spotId, reviewId, { content: replyContent.value })
    replyContent.value = ''
    loadReviews()
  } catch (error) { console.error('回复失败:', error) }
}

const handleReport = async (review) => {
  try {
    const { value } = await ElMessageBox.prompt('请说明举报理由（至少5个字）', '举报评价', {
      confirmButtonText: '提交举报', cancelButtonText: '取消', inputPlaceholder: '例如：包含广告或人身攻击'
    })
    if (!value || value.trim().length < 5) {
      ElMessage.warning('举报理由至少 5 个字')
      return
    }
    await reportReview(review.id, value.trim())
    ElMessage.success('举报已提交，管理员会尽快处理')
  } catch (e) {
    // 用户取消或提交失败
  }
}

const submitReview = async () => {
  if (!form.value.rating) { alert('请选择评分'); return }
  if (form.value.content.length < 10) { alert('评价内容至少10个字'); return }
  submitting.value = true
  try {
    const data = { rating: form.value.rating, title: form.value.title, content: form.value.content, isAnonymous: form.value.isAnonymous }
    if (uploadedImages.value.length > 0) {
      data.images = JSON.stringify(uploadedImages.value)
    }
    await addReview(props.spotId, data)
    showWriteForm.value = false
    form.value = { rating: 5, title: '', content: '', isAnonymous: false }
    uploadedImages.value = []
    stats.value = null
    loadReviews()
  } catch (error) { alert('提交失败，请重试') }
  finally { submitting.value = false }
}

const parseImages = (images) => {
  if (!images) return []
  try { return JSON.parse(images) } catch { return images.split(',').filter(Boolean) }
}

const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = now - date
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  if (diff < 2592000000) return Math.floor(diff / 86400000) + '天前'
  return date.toLocaleDateString()
}

onMounted(() => { loadReviews() })
</script>

<style scoped>
/* 统一使用全局详情页设计令牌（--c-*），与美食/文化详情页保持一致 */
.review-section { padding: 0; }
.reviews-header { display: flex; align-items: center; gap: 10px; margin-bottom: 20px; }
.reviews-header h3 { display: flex; align-items: center; gap: 10px; font-family: var(--font-display); font-size: 20px; font-weight: 600; color: var(--c-text); margin: 0; }
.review-count { font-size: 16px; color: var(--c-text3); font-weight: 400; }
.btn-write-review { margin-left: auto; padding: 6px 16px; border-radius: 8px; border: 1px solid var(--c-accent); background: var(--c-accent-light); color: var(--c-accent); font-family: var(--font-body); font-size: 13px; cursor: pointer; transition: all 0.2s; }
.btn-write-review:hover { background: var(--c-accent); color: #fff; }
.review-stats { background: var(--c-bg); border-radius: var(--detail-radius-sm, 10px); padding: 20px; margin-bottom: 20px; }
.stats-overview { display: flex; gap: 30px; }
.avg-rating { text-align: center; min-width: 120px; }
.rating-number { font-size: 44px; font-weight: 700; font-family: var(--font-display); color: var(--c-accent); }
.rating-stars { display: flex; justify-content: center; gap: 4px; margin: 8px 0; }
.star { color: var(--c-border2); font-size: 20px; cursor: pointer; }
.star.filled { color: #FFB800; }
.rating-stars.small .star { font-size: 14px; }
.review-count { color: var(--c-text3); font-size: 14px; }
.rating-distribution { flex: 1; }
.distribution-item { display: flex; align-items: center; gap: 8px; margin: 6px 0; }
.distribution-item .label { width: 30px; text-align: right; color: var(--c-text2); font-size: 13px; }
.distribution-item .bar { flex: 1; height: 8px; background: var(--c-border); border-radius: 4px; overflow: hidden; }
.distribution-item .bar-fill { height: 100%; background: #FFB800; border-radius: 4px; }
.distribution-item .count { width: 30px; color: var(--c-text2); font-size: 13px; }
.review-filters { display: flex; gap: 8px; margin-bottom: 20px; flex-wrap: wrap; }
.filter-btn { padding: 8px 20px; border: 1px solid var(--c-border); border-radius: 100px; background: none; color: var(--c-text2); cursor: pointer; font-family: var(--font-body); font-size: 14px; transition: all 0.2s; }
.filter-btn:hover { border-color: var(--c-accent); color: var(--c-accent); }
.filter-btn.active { background: var(--c-accent); border-color: var(--c-accent); color: #fff; }
.review-list { margin-bottom: 8px; }
.review-item { background: var(--c-surface); border-radius: var(--detail-radius-sm, 10px); padding: 16px; margin-bottom: 16px; border-bottom: 1px solid var(--c-border); }
.review-item:last-child { border-bottom: none; margin-bottom: 0; }
.review-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.user-info { display: flex; align-items: center; gap: 12px; }
.avatar { width: 40px; height: 40px; border-radius: 50%; background: linear-gradient(135deg, var(--c-accent), var(--c-accent2)); color: #fff; display: flex; align-items: center; justify-content: center; font-family: var(--font-display); font-size: 16px; font-weight: 600; }
.user-detail { display: flex; flex-direction: column; }
.username { font-weight: 600; color: var(--c-text); font-family: var(--font-body); font-size: 15px; }
.time { font-size: 12px; color: var(--c-text3); font-family: var(--font-body); }
.review-title { font-weight: 500; color: var(--c-text); margin-bottom: 8px; }
.review-content { color: var(--c-text2); line-height: 1.7; margin-bottom: 12px; font-family: var(--font-body); font-size: 15px; }
.review-images { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 12px; }
.review-image { width: 80px; height: 80px; object-fit: cover; border-radius: 8px; }
.review-actions { display: flex; gap: 20px; padding-top: 12px; border-top: 1px solid var(--c-border); }
.action-btn { display: flex; align-items: center; gap: 6px; padding: 6px 12px; border: none; background: none; color: var(--c-text3); cursor: pointer; border-radius: 16px; font-family: var(--font-body); font-size: 13px; transition: color 0.2s; }
.action-btn:hover, .action-btn.liked { color: var(--c-accent); }
.action-btn.report-btn:hover { color: #E63946; }
.anon-label { display: flex !important; align-items: center; gap: 8px; cursor: pointer; }
.anon-label input { width: auto !important; cursor: pointer; }
.reply-form { display: flex; gap: 8px; margin-top: 12px; }
.reply-input { flex: 1; padding: 8px 12px; border: 1px solid var(--c-border); border-radius: 8px; outline: none; font-family: var(--font-body); font-size: 13px; }
.reply-input:focus { border-color: var(--c-accent); }
.submit-btn { padding: 8px 16px; background: var(--c-accent); color: #fff; border: none; border-radius: 8px; cursor: pointer; font-family: var(--font-body); font-size: 13px; }
.submit-btn:hover { background: var(--c-accent2); }
.load-more { text-align: center; padding: 20px; }
.load-more-btn { padding: 10px 24px; border: 1px solid var(--c-border2); border-radius: 8px; background: var(--c-surface); color: var(--c-text2); cursor: pointer; font-family: var(--font-body); }
.load-more-btn:hover { border-color: var(--c-accent); color: var(--c-accent); }
.empty-state { text-align: center; padding: 40px; color: var(--c-text3); font-family: var(--font-body); }
.modal-overlay { position: fixed; inset: 0; background: rgba(26,22,20,0.45); backdrop-filter: blur(6px); display: flex; align-items: center; justify-content: center; z-index: 2000; }
.modal-content { background: var(--c-surface); border-radius: var(--radius); width: 90%; max-width: 500px; box-shadow: 0 24px 80px rgba(26,22,20,0.18); }
.modal-header { display: flex; justify-content: space-between; align-items: center; padding: 20px; border-bottom: 1px solid var(--c-border); }
.modal-header h3 { margin: 0; font-family: var(--font-display); color: var(--c-text); }
.close-btn { width: 32px; height: 32px; border: none; background: none; font-size: 24px; cursor: pointer; color: var(--c-text3); }
.modal-body { padding: 20px; }
.form-group { margin-bottom: 20px; }
.form-group label { display: block; margin-bottom: 8px; font-weight: 500; font-family: var(--font-body); color: var(--c-text2); font-size: 13px; }
.required { color: #ff6b6b; }
.form-group input, .form-group textarea { width: 100%; padding: 10px 12px; border: 1px solid var(--c-border2); border-radius: 8px; outline: none; box-sizing: border-box; font-family: var(--font-body); font-size: 14px; color: var(--c-text); }
.form-group input:focus, .form-group textarea:focus { border-color: var(--c-accent); }
.char-count { display: block; text-align: right; font-size: 12px; color: var(--c-text3); margin-top: 4px; }
.rating-select { display: flex; gap: 8px; }
.rating-select .star { font-size: 32px; }
.modal-footer { display: flex; justify-content: flex-end; gap: 12px; padding: 20px; border-top: 1px solid var(--c-border); }
.cancel-btn { padding: 10px 24px; border: 1px solid var(--c-border2); border-radius: 8px; background: var(--c-surface); cursor: pointer; font-family: var(--font-body); }
.modal-footer .submit-btn { padding: 10px 24px; background: var(--c-accent); color: #fff; border: none; border-radius: 8px; cursor: pointer; }
.modal-footer .submit-btn:disabled { opacity: 0.5; cursor: not-allowed; }
.image-upload-area { display: flex; flex-wrap: wrap; gap: 8px; }
.image-preview { position: relative; width: 72px; height: 72px; border-radius: 8px; overflow: hidden; }
.image-preview img { width: 100%; height: 100%; object-fit: cover; }
.remove-img-btn { position: absolute; top: 2px; right: 2px; width: 20px; height: 20px; border: none; background: rgba(0,0,0,0.6); color: white; border-radius: 50%; font-size: 14px; line-height: 18px; cursor: pointer; display: flex; align-items: center; justify-content: center; }
.upload-btn { width: 72px; height: 72px; border: 2px dashed var(--c-border2); border-radius: 8px; display: flex; align-items: center; justify-content: center; cursor: pointer; transition: border-color 0.2s; }
.upload-btn:hover { border-color: var(--c-accent); }
.upload-btn span { font-size: 28px; color: var(--c-text3); }
.upload-hint { display: block; margin-top: 8px; font-size: 12px; color: var(--c-text3); }
</style>
