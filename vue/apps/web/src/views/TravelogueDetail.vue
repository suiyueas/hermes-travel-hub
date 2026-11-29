<template>
  <div class="tlog-detail" v-loading="loading">
    <template v-if="travelogue">
      <!-- ═══ 全宽封面图 ═══ -->
      <div class="cover-section">
        <div class="cover-image" :style="coverStyle">
          <div class="cover-gradient" />
        </div>
        <div class="cover-content">
          <button class="back-btn" @click="router.push('/travelogues')">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <line x1="19" y1="12" x2="5" y2="12"/><polyline points="12 19 5 12 12 5"/>
            </svg>
            返回
          </button>
          <div class="cover-tags">
            <span class="tag-ai" v-if="travelogue.isAiGenerated">AI 生成</span>
            <span class="tag-style" v-if="travelogue.style">{{ travelogue.style }}</span>
            <span class="tag-dest" v-if="travelogue.destination">{{ travelogue.destination }}</span>
          </div>
          <h1 class="cover-title">{{ travelogue.title }}</h1>
        </div>
      </div>

      <!-- 面包屑导航 -->
      <nav class="breadcrumb" aria-label="导航">
        <router-link to="/" class="breadcrumb-link">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><polyline points="9 22 9 12 15 12 15 22"/>
          </svg>
          首页
        </router-link>
        <span class="breadcrumb-sep">›</span>
        <router-link to="/travelogues" class="breadcrumb-link">游记</router-link>
        <span class="breadcrumb-sep">›</span>
        <span class="breadcrumb-current">{{ travelogue.title }}</span>
      </nav>

      <!-- ═══ 作者信息栏 ═══ -->
      <div class="author-bar">
        <div class="author-info" @click="router.push(`/profile/${travelogue.userId}`)">
          <div class="author-avatar">{{ authorInitial }}</div>
          <div class="author-detail">
            <span class="author-name">{{ travelogue.username || '用户 #' + travelogue.userId }}</span>
            <span class="author-meta">{{ formatDate(travelogue.createdAt) }} · 阅读约 {{ estimateRead(travelogue.content) }} 分钟</span>
          </div>
        </div>
        <button
          v-if="userStore.userInfo && userStore.userInfo.id !== travelogue.userId"
          class="follow-btn"
          :class="{ followed: isFollowing }"
          @click="handleFollow"
        >
          {{ isFollowing ? '已关注' : '+ 关注' }}
        </button>
      </div>

      <!-- ═══ 数据统计栏 ═══ -->
      <div class="stats-bar">
        <div class="stat-item">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/>
          </svg>
          <span>{{ travelogue.views || 0 }}</span>
        </div>
        <div class="stat-item" :class="{ active: isLiked }" @click="handleLike">
          <svg width="16" height="16" viewBox="0 0 24 24" :fill="isLiked ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="2">
            <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
          </svg>
          <span>{{ likeCount }}</span>
        </div>
        <div class="stat-item">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
          </svg>
          <span>{{ commentCount }}</span>
        </div>
        <div class="stat-item" @click="shareTravelogue">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/><line x1="8.59" y1="13.51" x2="15.42" y2="17.49"/><line x1="15.41" y1="6.51" x2="8.59" y2="10.49"/>
          </svg>
          <span>分享</span>
        </div>
      </div>

      <!-- ═══ 行程信息卡片 ═══ -->
      <div class="trip-card" v-if="hasTripInfo">
        <div class="trip-item" v-if="travelogue.tripDays">
          <span class="trip-label">行程天数</span>
          <span class="trip-value">{{ travelogue.tripDays }} 天</span>
        </div>
        <div class="trip-item" v-if="travelogue.avgCost">
          <span class="trip-label">人均花费</span>
          <span class="trip-value">¥{{ travelogue.avgCost }}</span>
        </div>
        <div class="trip-item" v-if="travelogue.travelSeason">
          <span class="trip-label">出行季节</span>
          <span class="trip-value">{{ travelogue.travelSeason }}</span>
        </div>
        <div class="trip-item" v-if="travelogue.travelStyle && travelogue.travelStyle.length">
          <span class="trip-label">游玩方式</span>
          <span class="trip-value">{{ travelogue.travelStyle.join(' / ') }}</span>
        </div>
      </div>

      <!-- ═══ 文章内容 ═══ -->
      <article class="article-body">
        <div class="article-content" v-html="safeContent" @click="handleImageClick"></div>
      </article>

      <!-- ═══ 标签列表 ═══ -->
      <div class="tags-section" v-if="travelogue.tags && travelogue.tags.length">
        <span class="tag-item" v-for="tag in travelogue.tags" :key="tag"># {{ tag }}</span>
      </div>

      <!-- ═══ 关联推荐 ═══ -->
      <section class="related-section" v-if="hasRelatedContent">
        <h3 class="related-title">相关推荐</h3>
        <div class="related-scroll">
          <div
            v-for="spot in relatedSpots"
            :key="'spot-' + spot.id"
            class="related-card"
            @click="router.push(`/spots/${spot.id}`)"
          >
            <div class="related-img" :style="{ backgroundImage: `url(${spot.images?.[0]})` }" />
            <div class="related-info">
              <span class="related-type">景点</span>
              <span class="related-name">{{ spot.name }}</span>
            </div>
          </div>
          <div
            v-for="food in relatedFoods"
            :key="'food-' + food.id"
            class="related-card"
            @click="router.push(`/foods/${food.id}`)"
          >
            <div class="related-img" :style="{ backgroundImage: `url(${food.images?.[0]})` }" />
            <div class="related-info">
              <span class="related-type">美食</span>
              <span class="related-name">{{ food.name }}</span>
            </div>
          </div>
        </div>
      </section>

      <!-- ═══ 评论区 ═══ -->
      <CommentSection
        :travelogue-id="route.params.id"
        :initial-comment-count="commentCount"
        @update:comment-count="commentCount = $event"
      />

      <!-- ═══ 作者其他游记 ═══ -->
      <section class="author-travelogues" v-if="authorTravelogues.length">
        <h3 class="section-title">{{ travelogue.username || '作者' }} 的其他游记</h3>
        <div class="author-scroll">
          <div
            v-for="item in authorTravelogues"
            :key="item.id"
            class="author-card"
            @click="router.push(`/travelogues/${item.id}`)"
          >
            <div class="author-card-img" :style="{ backgroundImage: `url(${item.images?.[0]})` }" />
            <span class="author-card-title">{{ item.title }}</span>
          </div>
        </div>
      </section>

      <!-- ═══ 猜你喜欢 ═══ -->
      <section class="guess-section" v-if="guessTravelogues.length">
        <h3 class="section-title">{{ t('page.guessYouLike') }}</h3>
        <div class="guess-grid">
          <div
            v-for="item in guessTravelogues"
            :key="item.id"
            class="guess-card"
            @click="router.push(`/travelogues/${item.id}`)"
          >
            <div class="guess-img" :style="{ backgroundImage: `url(${item.images?.[0]})` }" />
            <div class="guess-info">
              <span class="guess-title">{{ item.title }}</span>
              <span class="guess-meta">{{ item.username || '匿名' }} · {{ item.likesCount || 0 }} 赞</span>
            </div>
          </div>
        </div>
      </section>

      <!-- ═══ 底部操作栏 ═══ -->
      <footer class="bottom-bar">
        <button class="bar-btn" :class="{ active: isLiked }" @click="handleLike">
          <svg width="20" height="20" viewBox="0 0 24 24" :fill="isLiked ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="2">
            <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
          </svg>
          <span>{{ likeCount }}</span>
        </button>
        <button class="bar-btn" @click="scrollToComments">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
          </svg>
          <span>{{ commentCount }}</span>
        </button>
        <button class="bar-btn" @click="shareTravelogue">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/><line x1="8.59" y1="13.51" x2="15.42" y2="17.49"/><line x1="15.41" y1="6.51" x2="8.59" y2="10.49"/>
          </svg>
          <span>分享</span>
        </button>
      </footer>

      <!-- ═══ 图片预览 ═══ -->
      <Teleport to="body">
        <Transition name="fade">
          <div v-if="previewImage" class="image-preview-mask" @click="previewImage = null">
            <img :src="previewImage" class="preview-img" @click.stop />
          </div>
        </Transition>
      </Teleport>

      <!-- ═══ 划词工具栏 ═══ -->
      <Teleport to="body">
        <Transition name="toolbar">
          <div
            v-if="selectionToolbar.visible"
            class="selection-toolbar"
            :style="{ left: selectionToolbar.x + 'px', top: selectionToolbar.y + 'px' }"
          >
            <button class="toolbar-btn" @click="openRewriteDialog">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
              </svg>
              AI 改写
            </button>
          </div>
        </Transition>
      </Teleport>

      <!-- ═══ 改写弹窗 ═══ -->
      <Teleport to="body">
        <Transition name="modal">
          <div class="modal-mask rewrite-modal" v-if="showRewriteDialog" @click.self="closeRewriteDialog">
            <div class="rewrite-dialog">
              <div class="modal-header">
                <h3>AI 改写</h3>
                <button class="modal-close" @click="closeRewriteDialog">✕</button>
              </div>
              <div class="rewrite-body">
                <div class="rewrite-selected">
                  <span class="rewrite-label">选中内容</span>
                  <p class="rewrite-text">"{{ selectedText }}"</p>
                </div>
                <div class="rewrite-instruction">
                  <span class="rewrite-label">修改意图</span>
                  <textarea v-model="rewriteInstruction" rows="2" placeholder="例如：改成更生动的描写 / 简化这段话..." />
                </div>
                <div class="rewrite-result" v-if="rewriteResult || rewriting">
                  <span class="rewrite-label">改写结果</span>
                  <div class="rewrite-output">{{ rewriteResult }}<span v-if="rewriting" class="cursor-blink">|</span></div>
                </div>
              </div>
              <div class="modal-footer">
                <button class="btn-cancel" @click="closeRewriteDialog">取消</button>
                <button v-if="rewriteResult" class="btn-submit" @click="applyRewrite">应用改写</button>
                <button v-else class="btn-submit" :disabled="!rewriteInstruction.trim() || rewriting" @click="startRewrite">
                  {{ rewriting ? '改写中...' : '开始改写' }}
                </button>
              </div>
            </div>
          </div>
        </Transition>
      </Teleport>

      <!-- ═══ 记忆点注入弹窗 ═══ -->
      <Teleport to="body">
        <Transition name="modal">
          <div class="modal-mask memory-modal" v-if="showMemoryDialog" @click.self="closeMemoryDialog">
            <div class="memory-dialog">
              <div class="modal-header">
                <h3>注入记忆点</h3>
                <button class="modal-close" @click="closeMemoryDialog">✕</button>
              </div>
              <div class="memory-body">
                <p class="memory-desc">输入旅途中难忘的瞬间，AI 会自然融入游记中</p>
                <textarea v-model="memoryText" rows="4" placeholder="例如：在西湖边丢了帽子，一个老奶奶帮我捡了回来..." />
              </div>
              <div class="modal-footer">
                <button class="btn-cancel" @click="closeMemoryDialog">取消</button>
                <button class="btn-submit" :disabled="!memoryText.trim() || injectingMemory" @click="startInjectMemory">
                  {{ injectingMemory ? '注入中...' : '注入游记' }}
                </button>
              </div>
            </div>
          </div>
        </Transition>
      </Teleport>
    </template>

    <template v-else-if="!loading">
      <div class="detail-empty">
        <h2>{{ t('page.notFound') }}</h2>
        <p>这条游记可能已经下架，去社区看看吧。</p>
        <button class="empty-back-btn" @click="router.push('/travelogues')">返回游记列表</button>
      </div>
    </template>
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getTravelogueDetail, updateTravelogue, getPublishedTravelogues, injectMemoryUrl, rewriteTextUrl } from '@tourist/api/travelogue'
import { toggleTravelogueLike, getTravelogueLikeStatus, toggleFollow, getFollowStatus } from '@tourist/api/comment'
import { searchSpots } from '@tourist/api/spot'
import { getFoodDetail } from '@tourist/api/food'
import { streamRequest } from '../utils/sse'
import { sanitizeHtml } from '../utils/sanitize'
import CommentSection from '../components/CommentSection.vue'
import { useUserStore } from '../stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
const { t } = useI18n()

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const travelogue = ref(null)
// 兼容历史数据：渲染前再做一次白名单清洗
const safeContent = computed(() => sanitizeHtml(travelogue.value?.content || '', 'rich'))
const loading = ref(false)

// 封面图样式
const coverStyle = computed(() => {
  const img = travelogue.value?.coverImage || travelogue.value?.images?.[0]
  if (img) {
    return { backgroundImage: `url(${img})` }
  }
  return { background: 'linear-gradient(135deg, #2a1f1a 0%, #4a3528 100%)' }
})

const authorInitial = computed(() => {
  const name = travelogue.value?.username || ''
  return name.charAt(0) || String(travelogue.value?.userId || '?').slice(-1)
})

const hasTripInfo = computed(() => {
  const t = travelogue.value
  return t && (t.tripDays || t.avgCost || t.travelSeason || (t.travelStyle && t.travelStyle.length))
})

// 点赞状态
const isLiked = ref(false)
const likeCount = ref(0)
const commentCount = ref(0)

// 关注状态
const isFollowing = ref(false)

// 关联内容
const relatedSpots = ref([])
const relatedFoods = ref([])
const hasRelatedContent = computed(() => relatedSpots.value.length > 0 || relatedFoods.value.length > 0)

// 作者其他游记
const authorTravelogues = ref([])

// 猜你喜欢
const guessTravelogues = ref([])

// 图片预览
const previewImage = ref(null)

// 划词编辑
const selectionToolbar = ref({ visible: false, x: 0, y: 0 })
const selectedText = ref('')
const showRewriteDialog = ref(false)
const rewriteInstruction = ref('')
const rewriteResult = ref('')
const rewriting = ref(false)
let rewriteCancel = null

// 记忆点注入
const showMemoryDialog = ref(false)
const memoryText = ref('')
const injectingMemory = ref(false)
let memoryCancel = null

// 辅助函数
function formatDate(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

function estimateRead(content) {
  if (!content) return 1
  const text = content.replace(/<[^>]*>/g, '')
  return Math.max(1, Math.ceil(text.length / 400))
}

// 图片点击预览
function handleImageClick(e) {
  if (e.target.tagName === 'IMG') {
    previewImage.value = e.target.src
  }
}

// 点赞游记
async function handleLike() {
  if (!userStore.token) {
    ElMessage.warning('请先登录')
    return
  }
  try {
    const res = await toggleTravelogueLike(route.params.id)
    isLiked.value = res.data
    likeCount.value += isLiked.value ? 1 : -1
    ElMessage.success(isLiked.value ? '点赞成功' : '已取消点赞')
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

// 关注用户
async function handleFollow() {
  if (!userStore.token) {
    ElMessage.warning('请先登录')
    return
  }
  try {
    const res = await toggleFollow(travelogue.value.userId)
    isFollowing.value = res.data
    ElMessage.success(isFollowing.value ? '关注成功' : '已取消关注')
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

// 分享
function shareTravelogue() {
  const url = window.location.href
  if (navigator.clipboard) {
    navigator.clipboard.writeText(url)
    ElMessage.success('链接已复制到剪贴板')
  }
}

// 滚动到评论区
function scrollToComments() {
  document.querySelector('.comment-section')?.scrollIntoView({ behavior: 'smooth' })
}

// 加载评论
// 加载关联内容
async function loadRelatedContent() {
  const t = travelogue.value
  if (!t) return

  try {
    // 并行加载关联景点和美食
    const promises = []
    
    if (t.relatedSpotIds && t.relatedSpotIds.length) {
      const spotPromises = t.relatedSpotIds.slice(0, 6).map(id => searchSpots({ pageSize: 1 }).catch(() => null))
      promises.push(
        Promise.all(spotPromises).then(results => {
          relatedSpots.value = results.filter(r => r?.data?.records?.length).map(r => r.data.records[0])
        })
      )
    }
    
    if (t.relatedFoodIds && t.relatedFoodIds.length) {
      const foodPromises = t.relatedFoodIds.slice(0, 6).map(id => getFoodDetail(id).catch(() => null))
      promises.push(
        Promise.all(foodPromises).then(results => {
          relatedFoods.value = results.filter(r => r?.data).map(r => r.data)
        })
      )
    }
    
    await Promise.allSettled(promises)
  } catch (e) {
    console.error('加载关联内容失败', e)
  }
}

// 划词编辑功能
function handleTextSelection() {
  const sel = window.getSelection()
  const text = sel?.toString().trim()
  if (!text || text.length < 2) return
  const range = sel.getRangeAt(0)
  const articleEl = document.querySelector('.article-content')
  if (!articleEl || !articleEl.contains(range.commonAncestorContainer)) return
  selectedText.value = text
  const rect = range.getBoundingClientRect()
  selectionToolbar.value = { visible: true, x: rect.left + rect.width / 2, y: rect.top - 10 }
}

function handleMouseDown(e) {
  if (e.target.closest('.selection-toolbar') || e.target.closest('.rewrite-modal') || e.target.closest('.memory-modal')) return
  selectionToolbar.value.visible = false
}

function openRewriteDialog() {
  selectionToolbar.value.visible = false
  rewriteInstruction.value = ''
  rewriteResult.value = ''
  showRewriteDialog.value = true
}

function closeRewriteDialog() {
  showRewriteDialog.value = false
  if (rewriteCancel) { rewriteCancel(); rewriteCancel = null }
  rewriting.value = false
}

function startRewrite() {
  if (!rewriteInstruction.value.trim()) return
  rewriting.value = true
  rewriteResult.value = ''
  rewriteCancel = streamRequest(
    rewriteTextUrl(route.params.id),
    { selectedText: selectedText.value, instruction: rewriteInstruction.value },
    {
      token: userStore.token,
      onChunk: (text) => { rewriteResult.value += text },
      onDone: () => { rewriting.value = false; rewriteCancel = null },
      onError: () => { rewriting.value = false; rewriteCancel = null; ElMessage.error('AI 改写失败') }
    }
  )
}

function applyRewrite() {
  if (!rewriteResult.value) return
  travelogue.value.content = travelogue.value.content.replace(selectedText.value, rewriteResult.value)
  updateTravelogue(route.params.id, { content: travelogue.value.content }).catch(() => {})
  closeRewriteDialog()
  ElMessage.success('已应用改写')
}

function openMemoryDialog() {
  memoryText.value = ''
  showMemoryDialog.value = true
}

function closeMemoryDialog() {
  showMemoryDialog.value = false
  if (memoryCancel) { memoryCancel(); memoryCancel = null }
  injectingMemory.value = false
}

function startInjectMemory() {
  if (!memoryText.value.trim()) return
  injectingMemory.value = true
  let result = ''
  memoryCancel = streamRequest(
    injectMemoryUrl(route.params.id),
    { memory: memoryText.value, content: travelogue.value.content },
    {
      token: userStore.token,
      onChunk: (text) => { result += text },
      onMessage: (data) => {
        try {
          const parsed = JSON.parse(data)
          if (parsed.content) {
            travelogue.value.content = parsed.content
            updateTravelogue(route.params.id, { content: parsed.content }).catch(() => {})
          }
        } catch {}
      },
      onDone: () => {
        injectingMemory.value = false
        memoryCancel = null
        showMemoryDialog.value = false
        if (result) {
          travelogue.value.content = result
          updateTravelogue(route.params.id, { content: result }).catch(() => {})
        }
        ElMessage.success('记忆点已注入')
      },
      onError: () => { injectingMemory.value = false; memoryCancel = null; ElMessage.error('注入失败') }
    }
  )
}

onMounted(async () => {
  loading.value = true
  try {
    const res = await getTravelogueDetail(route.params.id)
    travelogue.value = res.data
    likeCount.value = res.data.likesCount || 0
    commentCount.value = res.data.commentsCount || 0

    // 并行加载点赞状态、关注状态、关联内容、作者其他游记
    const promises = [
      loadRelatedContent()
    ]

    if (userStore.token) {
      promises.push(
        getTravelogueLikeStatus(route.params.id).then(r => { isLiked.value = r.data?.isLiked || false }),
        getFollowStatus(travelogue.value.userId).then(r => { isFollowing.value = r.data || false })
      )
    }

    // 加载作者其他游记
    promises.push(
      getPublishedTravelogues({ pageSize: 6 }).then(r => {
        authorTravelogues.value = (r.data?.rows || []).filter(t => t.id !== parseInt(route.params.id)).slice(0, 6)
        guessTravelogues.value = authorTravelogues.value.slice(0, 6)
      })
    )

    await Promise.allSettled(promises)
  } catch (e) {
    console.error('加载游记失败', e)
  } finally {
    loading.value = false
  }

  document.addEventListener('mouseup', handleTextSelection)
  document.addEventListener('mousedown', handleMouseDown)
})

onUnmounted(() => {
  document.removeEventListener('mouseup', handleTextSelection)
  document.removeEventListener('mousedown', handleMouseDown)
  if (rewriteCancel) rewriteCancel()
  if (memoryCancel) memoryCancel()
})
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Playfair+Display:ital,wght@0,400;0,600;0,700;1,400&family=DM+Sans:wght@300;400;500;600&family=Noto+Serif+SC:wght@400;600;700&display=swap');

/* ===== 面包屑导航 ===== */
.breadcrumb { display: flex; align-items: center; gap: 8px; padding: 12px 24px; margin-bottom: 4px; font-size: 13px; }
.breadcrumb-link { display: inline-flex; align-items: center; gap: 4px; color: #9A9590; text-decoration: none; transition: color 0.2s; }
.breadcrumb-link:hover { color: var(--primary, #C8553D); }
.breadcrumb-sep { color: #D0CBC6; font-size: 14px; }
.breadcrumb-current { color: #1A1614; font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 200px; }

.tlog-detail {
  --c-bg: #F7F5F2;
  --c-surface: #FFFFFF;
  --c-text: #1A1614;
  --c-text2: #5A5550;
  --c-text3: #9A9590;
  --c-accent: #E8A87C;
  --c-accent2: #D4856A;
  --c-green: #5A8F6A;
  --c-border: rgba(13, 11, 9, 0.08);
  --font-display: 'Playfair Display', 'Noto Serif SC', Georgia, serif;
  --font-body: 'DM Sans', 'Noto Serif SC', -apple-system, sans-serif;
  max-width: 800px;
  margin: 0 auto;
  padding-bottom: 80px;
}

/* ═══ 封面图 ═══ */
.cover-section {
  position: relative;
  width: 100%;
  height: 500px;
  margin-bottom: 0;
}

.cover-image {
  position: absolute;
  inset: 0;
  background-size: cover;
  background-position: center;
}

.cover-gradient {
  position: absolute;
  inset: 0;
  background: linear-gradient(to bottom, rgba(0,0,0,0.2) 0%, rgba(0,0,0,0.05) 40%, rgba(0,0,0,0.7) 100%);
}

.cover-content {
  position: relative;
  z-index: 1;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  padding: 32px 32px 40px;
}

.back-btn {
  position: absolute;
  top: 24px;
  left: 24px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 500;
  color: rgba(255,255,255,0.8);
  background: rgba(0,0,0,0.2);
  backdrop-filter: blur(10px);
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

.cover-tags {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}

.tag-ai, .tag-style, .tag-dest {
  display: inline-block;
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  padding: 4px 12px;
  border-radius: 100px;
}

.tag-ai { background: rgba(90,143,106,0.9); color: #fff; }
.tag-style { background: rgba(232,168,124,0.9); color: #fff; }
.tag-dest { background: rgba(255,255,255,0.2); color: #fff; backdrop-filter: blur(10px); }

.cover-title {
  font-family: var(--font-display);
  font-size: clamp(28px, 5vw, 42px);
  font-weight: 600;
  color: #fff;
  line-height: 1.3;
  text-shadow: 0 2px 12px rgba(0,0,0,0.3);
}

/* ═══ 作者信息栏 ═══ */
.author-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px 32px;
  border-bottom: 1px solid var(--c-border);
}

.author-info {
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
}

.author-avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--c-accent), var(--c-accent2));
  color: #fff;
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
}

.author-detail {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.author-name {
  font-family: var(--font-body);
  font-size: 16px;
  font-weight: 600;
  color: var(--c-text);
}

.author-meta {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text3);
}

.follow-btn {
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  padding: 8px 24px;
  border-radius: 100px;
  border: 1.5px solid var(--c-accent);
  background: var(--c-accent);
  color: #fff;
  cursor: pointer;
  transition: all 0.2s;
}

.follow-btn.followed {
  background: transparent;
  color: var(--c-text3);
  border-color: var(--c-border);
}

.follow-btn:hover {
  transform: translateY(-1px);
}

/* ═══ 数据统计栏 ═══ */
.stats-bar {
  display: flex;
  justify-content: center;
  gap: 32px;
  padding: 16px 32px;
  border-bottom: 1px solid var(--c-border);
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text3);
  cursor: pointer;
  transition: color 0.2s;
}

.stat-item:hover, .stat-item.active {
  color: var(--c-accent2);
}

/* ═══ 行程信息卡片 ═══ */
.trip-card {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
  gap: 16px;
  margin: 24px 32px;
  padding: 20px;
  background: rgba(232,168,124,0.06);
  border-radius: 16px;
  border: 1px solid rgba(232,168,124,0.15);
}

.trip-item {
  text-align: center;
}

.trip-label {
  display: block;
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
  margin-bottom: 4px;
}

.trip-value {
  font-family: var(--font-body);
  font-size: 16px;
  font-weight: 600;
  color: var(--c-text);
}

/* ═══ 文章内容 ═══ */
.article-body {
  padding: 32px;
  animation: fadeIn 0.8s ease both;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(16px); }
  to { opacity: 1; transform: translateY(0); }
}

.article-content {
  font-family: 'Noto Serif SC', Georgia, serif;
  font-size: 16.5px;
  line-height: 2;
  color: var(--c-text2);
}

.article-content :deep(h2) {
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 600;
  color: var(--c-text);
  margin: 40px 0 16px;
}

.article-content :deep(h3) {
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 600;
  color: var(--c-text);
  margin: 32px 0 12px;
}

.article-content :deep(p) { margin-bottom: 20px; }
.article-content :deep(strong) { font-weight: 600; color: var(--c-text); }
.article-content :deep(em) { font-style: italic; color: var(--c-accent2); }

.article-content :deep(blockquote) {
  border-left: 3px solid var(--c-accent);
  padding: 12px 20px;
  margin: 24px 0;
  background: rgba(232,168,124,0.04);
  border-radius: 0 8px 8px 0;
  font-style: italic;
  color: var(--c-text2);
}

.article-content :deep(img) {
  max-width: 100%;
  max-width: 800px;
  display: block;
  margin: 24px auto;
  border-radius: 12px;
  cursor: pointer;
  transition: transform 0.3s;
}

.article-content :deep(img:hover) {
  transform: scale(1.02);
}

.article-content :deep(ul), .article-content :deep(ol) { padding-left: 24px; margin-bottom: 20px; }
.article-content :deep(li) { margin-bottom: 8px; }

/* ═══ 标签 ═══ */
.tags-section {
  padding: 0 32px 24px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tag-item {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-accent2);
  background: rgba(232,168,124,0.1);
  padding: 4px 14px;
  border-radius: 100px;
}

/* ═══ 关联推荐 ═══ */
.related-section {
  padding: 0 32px 32px;
}

.related-title, .comment-title, .section-title {
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 600;
  color: var(--c-text);
  margin-bottom: 16px;
}

.related-scroll {
  display: flex;
  gap: 16px;
  overflow-x: auto;
  padding-bottom: 8px;
  scrollbar-width: none;
}

.related-scroll::-webkit-scrollbar { display: none; }

.related-card {
  flex: 0 0 160px;
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  transition: transform 0.3s;
}

.related-card:hover { transform: translateY(-4px); }

.related-img {
  height: 100px;
  background-size: cover;
  background-position: center;
  background-color: #e0d8d0;
}

.related-info {
  padding: 10px 12px;
  background: var(--c-surface);
}

.related-type {
  font-family: var(--font-body);
  font-size: 11px;
  color: var(--c-accent2);
  background: rgba(232,168,124,0.1);
  padding: 2px 8px;
  border-radius: 4px;
  margin-bottom: 4px;
  display: inline-block;
}

.related-name {
  display: block;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: var(--c-text);
  margin-top: 4px;
}

/* ═══ 评论区 ═══ */
.comment-section {
  padding: 32px;
  border-top: 8px solid var(--c-bg);
}

.comment-count {
  font-size: 16px;
  color: var(--c-text3);
  font-weight: 400;
}

.comment-input-wrap {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
}

.comment-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--c-accent), var(--c-accent2));
  color: #fff;
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.comment-input-box {
  flex: 1;
}

.comment-textarea, .reply-textarea {
  width: 100%;
  border: 1.5px solid var(--c-border);
  border-radius: 12px;
  padding: 12px 14px;
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text);
  background: #fff;
  resize: none;
  transition: border-color 0.2s;
  box-sizing: border-box;
}

.comment-textarea:focus, .reply-textarea:focus {
  outline: none;
  border-color: var(--c-accent);
}

.comment-actions, .reply-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 10px;
}

.comment-cancel {
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 500;
  padding: 6px 16px;
  border-radius: 8px;
  border: none;
  background: none;
  color: var(--c-text3);
  cursor: pointer;
}

.comment-submit {
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 600;
  padding: 6px 20px;
  border-radius: 8px;
  border: none;
  background: var(--c-accent);
  color: #fff;
  cursor: pointer;
  transition: background 0.2s;
}

.comment-submit:hover { background: var(--c-accent2); }
.comment-submit:disabled { opacity: 0.5; cursor: not-allowed; }

.comment-sort {
  display: flex;
  gap: 8px;
  margin-bottom: 20px;
}

.sort-btn {
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 500;
  padding: 6px 16px;
  border-radius: 8px;
  border: 1px solid var(--c-border);
  background: none;
  color: var(--c-text3);
  cursor: pointer;
  transition: all 0.2s;
}

.sort-btn.active {
  background: var(--c-text);
  color: #fff;
  border-color: var(--c-text);
}

.comment-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.comment-item {
  border-bottom: 1px solid var(--c-border);
  padding-bottom: 20px;
}

.comment-main {
  display: flex;
  gap: 12px;
}

.comment-body {
  flex: 1;
}

.comment-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 6px;
}

.comment-user {
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: var(--c-text);
}

.comment-time {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
}

.comment-text {
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text2);
  line-height: 1.7;
  margin-bottom: 8px;
}

.comment-footer {
  display: flex;
  align-items: center;
  gap: 16px;
}

.comment-like {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
  background: none;
  border: none;
  cursor: pointer;
  padding: 2px 4px;
  transition: color 0.2s;
}

.comment-like.liked { color: #E87461; }

.comment-reply-btn, .comment-delete-btn {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
  background: none;
  border: none;
  cursor: pointer;
  padding: 2px 4px;
}

.comment-reply-btn:hover { color: var(--c-accent2); }
.comment-delete-btn:hover { color: #E87461; }

/* 子评论 */
.child-comments {
  margin-top: 12px;
  padding: 12px;
  background: rgba(13,11,9,0.02);
  border-radius: 12px;
}

.child-comment {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
}

.child-comment:last-child { margin-bottom: 0; }

.child-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: linear-gradient(135deg, #e0d8d0, #c8bfb5);
  color: var(--c-text);
  font-family: var(--font-display);
  font-size: 12px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.child-body { flex: 1; }

.child-header {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 4px;
  flex-wrap: wrap;
}

.child-user {
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 600;
  color: var(--c-text);
}

.child-reply-to {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
}

.child-time {
  font-family: var(--font-body);
  font-size: 11px;
  color: var(--c-text3);
}

.child-text {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text2);
  line-height: 1.6;
  margin-bottom: 4px;
}

.child-footer {
  display: flex;
  align-items: center;
  gap: 12px;
}

.load-more-children {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-accent2);
  background: none;
  border: none;
  cursor: pointer;
  padding: 8px 0;
}

.reply-input-wrap {
  margin-top: 12px;
  padding: 12px;
  background: rgba(13,11,9,0.02);
  border-radius: 12px;
}

.load-more-btn {
  display: block;
  width: 100%;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 500;
  color: var(--c-accent2);
  background: none;
  border: 1px solid var(--c-border);
  padding: 12px;
  border-radius: 12px;
  cursor: pointer;
  margin-top: 20px;
  transition: all 0.2s;
}

.load-more-btn:hover {
  background: rgba(232,168,124,0.06);
  border-color: var(--c-accent);
}

/* ═══ 作者其他游记 ═══ */
.author-travelogues {
  padding: 32px;
  border-top: 8px solid var(--c-bg);
}

.author-scroll {
  display: flex;
  gap: 16px;
  overflow-x: auto;
  padding-bottom: 8px;
  scrollbar-width: none;
}

.author-scroll::-webkit-scrollbar { display: none; }

.author-card {
  flex: 0 0 140px;
  cursor: pointer;
  transition: transform 0.3s;
}

.author-card:hover { transform: translateY(-4px); }

.author-card-img {
  width: 140px;
  height: 100px;
  border-radius: 12px;
  background-size: cover;
  background-position: center;
  background-color: #e0d8d0;
  margin-bottom: 8px;
}

.author-card-title {
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 600;
  color: var(--c-text);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* ═══ 猜你喜欢 ═══ */
.guess-section {
  padding: 32px;
  border-top: 8px solid var(--c-bg);
}

.guess-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.guess-card {
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  transition: transform 0.3s;
  background: var(--c-surface);
}

.guess-card:hover { transform: translateY(-4px); }

.guess-img {
  height: 100px;
  background-size: cover;
  background-position: center;
  background-color: #e0d8d0;
}

.guess-info {
  padding: 10px 12px;
}

.guess-title {
  display: block;
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 600;
  color: var(--c-text);
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.guess-meta {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
}

/* ═══ 底部操作栏 ═══ */
.bottom-bar {
  position: fixed;
  bottom: 0;
  left: 50%;
  transform: translateX(-50%);
  width: 100%;
  max-width: 800px;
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

.bar-btn:hover, .bar-btn.active { color: var(--c-accent2); }

/* ═══ 图片预览 ═══ */
.image-preview-mask {
  position: fixed;
  inset: 0;
  background: rgba(0,0,0,0.9);
  z-index: 9999;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.preview-img {
  max-width: 90vw;
  max-height: 90vh;
  object-fit: contain;
  border-radius: 8px;
}

.fade-enter-active, .fade-leave-active { transition: opacity 0.3s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }

/* ═══ 划词工具栏 ═══ */
.selection-toolbar {
  position: fixed;
  transform: translate(-50%, -100%);
  z-index: 3000;
  background: var(--c-text);
  border-radius: 10px;
  padding: 6px;
  box-shadow: 0 4px 20px rgba(13,11,9,0.25);
}

.toolbar-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 14px;
  border: none;
  border-radius: 8px;
  background: none;
  color: #fff;
  font-family: var(--font-body);
  font-size: 13px;
  cursor: pointer;
}

.toolbar-btn:hover { background: rgba(255,255,255,0.15); }

.toolbar-enter-active { transition: opacity 0.2s, transform 0.2s; }
.toolbar-leave-active { transition: opacity 0.15s; }
.toolbar-enter-from, .toolbar-leave-to { opacity: 0; transform: translate(-50%, -100%) scale(0.9); }

/* ═══ 弹窗 ═══ */
.modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(0,0,0,0.5);
  z-index: 5000;
  display: flex;
  align-items: center;
  justify-content: center;
}

.rewrite-dialog, .memory-dialog {
  background: #fff;
  border-radius: 18px;
  width: 500px;
  max-width: 92vw;
  box-shadow: 0 24px 80px rgba(13,11,9,0.2);
  overflow: hidden;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 24px;
  border-bottom: 1px solid var(--c-border);
}

.modal-header h3 {
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 600;
  color: var(--c-text);
}

.modal-close {
  background: none;
  border: none;
  font-size: 18px;
  color: var(--c-text3);
  cursor: pointer;
}

.rewrite-body, .memory-body { padding: 20px 24px; }

.rewrite-label {
  display: block;
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  color: var(--c-text3);
  text-transform: uppercase;
  letter-spacing: 0.08em;
  margin-bottom: 8px;
}

.rewrite-text {
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text2);
  line-height: 1.6;
  padding: 12px;
  background: rgba(13,11,9,0.03);
  border-radius: 10px;
  border-left: 3px solid var(--c-accent);
  margin-bottom: 16px;
}

.rewrite-instruction textarea, .memory-body textarea {
  width: 100%;
  border: 1.5px solid var(--c-border);
  border-radius: 12px;
  padding: 12px;
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text);
  resize: vertical;
  box-sizing: border-box;
}

.rewrite-instruction textarea:focus, .memory-body textarea:focus {
  outline: none;
  border-color: var(--c-accent);
}

.rewrite-output {
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text);
  line-height: 1.7;
  padding: 12px;
  background: rgba(90,143,106,0.06);
  border-radius: 10px;
  border: 1px solid rgba(90,143,106,0.15);
  white-space: pre-wrap;
}

.cursor-blink {
  font-weight: 700;
  color: var(--c-accent);
  animation: blink 0.8s step-end infinite;
}

@keyframes blink { 0%,100% { opacity: 1; } 50% { opacity: 0; } }

.memory-desc {
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text3);
  margin-bottom: 16px;
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 0 24px 20px;
}

.btn-cancel {
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 500;
  padding: 10px 22px;
  border-radius: 100px;
  border: 1.5px solid var(--c-border);
  background: #fff;
  color: var(--c-text2);
  cursor: pointer;
}

.btn-submit {
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  padding: 10px 22px;
  border-radius: 100px;
  border: none;
  background: var(--c-text);
  color: #fff;
  cursor: pointer;
}

.btn-submit:hover { background: #2a2520; }
.btn-submit:disabled { opacity: 0.5; cursor: not-allowed; }

.modal-enter-active { transition: opacity 0.3s; }
.modal-enter-active .rewrite-dialog, .modal-enter-active .memory-dialog { transition: transform 0.35s cubic-bezier(0.16,1,0.3,1), opacity 0.3s; }
.modal-leave-active { transition: opacity 0.2s; }
.modal-enter-from { opacity: 0; }
.modal-enter-from .rewrite-dialog, .modal-enter-from .memory-dialog { transform: translateY(24px) scale(0.96); opacity: 0; }
.modal-leave-to { opacity: 0; }
.modal-leave-to .rewrite-dialog, .modal-leave-to .memory-dialog { transform: translateY(12px) scale(0.98); opacity: 0; }

/* ═══ 响应式 ═══ */
@media (max-width: 768px) {
  .tlog-detail { padding-bottom: 100px; }

  .cover-section { height: 400px; }

  .cover-content { padding: 20px 20px 32px; }

  .back-btn { top: 16px; left: 16px; padding: 6px 12px; font-size: 13px; }

  .author-bar { padding: 16px 20px; }

  .stats-bar { gap: 20px; padding: 12px 20px; }

  .trip-card { margin: 16px 20px; grid-template-columns: repeat(2, 1fr); }

  .article-body { padding: 24px 20px; }

  .tags-section, .related-section, .comment-section,
  .author-travelogues, .guess-section { padding: 24px 20px; }

  .guess-grid { grid-template-columns: repeat(2, 1fr); }

  .bottom-bar { gap: 32px; padding: 10px 20px; }
}

@media (max-width: 480px) {
  .cover-section { height: 320px; }

  .cover-title { font-size: 24px; }

  .author-avatar { width: 40px; height: 40px; font-size: 16px; }

  .follow-btn { font-size: 13px; padding: 6px 18px; }

  .guess-grid { grid-template-columns: 1fr 1fr; }
}

.detail-empty {
  min-height: 50vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  text-align: center;
  color: var(--c-text, #0D0B09);
}
.detail-empty h2 { margin: 0; font-size: 22px; }
.detail-empty p { margin: 0; color: var(--c-text-sub, #8A817B); font-size: 14px; }
.empty-back-btn {
  margin-top: 10px; padding: 10px 22px; border-radius: 100px; border: 1px solid var(--c-accent, #C8553D);
  background: transparent; color: var(--c-accent, #C8553D); cursor: pointer; font-size: 14px;
}
.empty-back-btn:hover { background: var(--c-accent, #C8553D); color: #fff; }
</style>
