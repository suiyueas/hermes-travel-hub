<template>
  <div class="home">
    <!-- ====== AI Banner ====== -->
    <section class="ai-banner">
      <div class="ai-banner-inner">
        <div class="ai-banner-left">
          <div class="ai-badge">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <rect x="3" y="11" width="18" height="10" rx="2"/><circle cx="12" cy="5" r="2"/><path d="M12 7v4"/>
            </svg>
            <span>AI Travel Assistant</span>
          </div>
          <h2 class="ai-title">{{ t('home.aiTitle') }}</h2>
          <p class="ai-desc">告诉我你的旅行想法，AI 智能体为你量身定制完美旅行方案</p>
          <div class="ai-tags">
            <button
              v-for="tag in aiTags"
              :key="tag"
              class="ai-tag"
              @click="openAiChat(tag)"
            >
              <span class="ai-tag-icon">💡</span>
              {{ tag }}
            </button>
          </div>
          <button class="ai-cta" @click="showAiOverlay = true">
            <span>{{ t('home.startChat') }}</span>
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round">
              <line x1="5" y1="12" x2="19" y2="12"/><polyline points="12 5 19 12 12 19"/>
            </svg>
          </button>
        </div>
        <div class="ai-banner-right">
          <div class="ai-illustration">
            <div class="ai-globe">🌏</div>
            <div class="ai-float ai-float-1">✈️</div>
            <div class="ai-float ai-float-2">🏖️</div>
            <div class="ai-float ai-float-3">📸</div>
          </div>
        </div>
      </div>
    </section>

    <!-- AI Overlay -->
    <transition name="overlay-fade">
      <div v-if="showAiOverlay" class="ai-overlay" @click.self="showAiOverlay = false">
        <div class="ai-chat-float">
          <div class="ai-chat-header">
            <h3>小理旅行助手</h3>
            <button class="ai-close-btn" @click="showAiOverlay = false">
              <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
              </svg>
            </button>
          </div>
          <div class="ai-chat-body">
            <div class="ai-chat-welcome">
              <div class="ai-chat-avatar">🤖</div>
              <p>你好！我是小理，告诉我你想去哪，我来帮你规划行程吧！</p>
            </div>
            <div class="ai-quick-questions">
              <button v-for="q in aiQuickQuestions" :key="q" class="ai-quick-btn" @click="openAiChat(q)">{{ q }}</button>
            </div>
          </div>
          <div class="ai-chat-input-area">
            <input
              v-model="aiInput"
              type="text"
              placeholder="输入你的旅行想法..."
              @keydown.enter="openAiChat(aiInput)"
            />
            <button class="ai-send-btn" @click="openAiChat(aiInput)">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <line x1="22" y1="2" x2="11" y2="13"/><polygon points="22 2 15 22 11 13 2 9 22 2"/>
              </svg>
            </button>
          </div>
        </div>
      </div>
    </transition>

    <!-- ====== 模块入口 ====== -->
    <section class="section-categories">
      <div class="categories-grid">
        <div
          v-for="(cat, idx) in categories"
          :key="cat.name"
          class="category-card"
          :style="{ '--ci': idx }"
          @click="router.push(cat.route)"
        >
          <div class="cat-icon-wrap" :style="{ background: cat.bg }">
            <span class="cat-icon">{{ cat.icon }}</span>
          </div>
          <span class="cat-name">{{ cat.name }}</span>
        </div>
      </div>
    </section>

    <!-- ====== 避开人潮入口 ====== -->
    <div class="quick-entries">
     <div class="quick-entries-inner">
      <button class="quick-entry" @click="router.push('/avoid-crowd')">
        <span class="quick-entry-icon">🌿</span>
        <span class="quick-entry-text">
          <strong>{{ t('home.avoidCrowd') }}</strong>
          <small>按预测拥挤指数筛选清净景点 · 估算值，非实时人流</small>
        </span>
        <span class="quick-entry-arrow">→</span>
      </button>
      <button class="quick-entry" @click="router.push('/nearby')">
        <span class="quick-entry-icon">📍</span>
        <span class="quick-entry-text">
          <strong>{{ t('home.nearby') }}</strong>
          <small>授权后查看 3km 内的景点 · 位置仅用于本次筛选</small>
        </span>
        <span class="quick-entry-arrow">→</span>
      </button>
      <button class="quick-entry knowledge-entry" @click="router.push('/knowledge')">
        <span class="quick-entry-icon">📚</span>
        <span class="quick-entry-text">
          <strong>{{ t('home.knowledge') }}</strong>
          <small>检索本地景点/游记知识片段并查看相关度分数</small>
        </span>
        <span class="quick-entry-arrow">→</span>
      </button>
     </div>
    </div>

    <!-- ====== 热门景点推荐 ====== -->
    <section class="module-section module-spot">
      <div class="section-header">
        <div class="section-header-left">
          <h2 class="section-title"><span class="module-icon">🏔️</span> {{ t('page.hotSpots') }}</h2>
          <p class="section-subtitle">发现国内最美风景，高评分必去目的地</p>
        </div>
        <button class="section-more-btn" @click="router.push('/spots')">
          {{ t('home.viewAll') }}
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><line x1="5" y1="12" x2="19" y2="12"/><polyline points="12 5 19 12 12 19"/></svg>
        </button>
      </div>
      <div class="card-scroll-wrapper">
        <button class="scroll-arrow scroll-arrow-left" @click="scrollCards('spots', -1)" aria-label="向左滚动">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><polyline points="15 18 9 12 15 6"/></svg>
        </button>
        <div v-if="loadingSpots" class="card-scroll" ref="spotsScroll"><div v-for="i in 5" :key="i" class="m-card skeleton-card"><div class="skeleton-img shimmer"></div><div class="skeleton-body"><div class="skeleton-line skeleton-line-lg shimmer"></div><div class="skeleton-line skeleton-line-sm shimmer"></div></div></div></div>
        <div v-else class="card-scroll" ref="spotsScroll">
          <div v-for="(item, idx) in spotItems" :key="item.id" class="m-card m-card-spot" :style="{'--ci': idx}" @click="router.push(`/spots/${item.id}`)">
            <div class="m-card-img">
              <img :src="getImg(item)" :alt="item.name" loading="lazy" />
              <span class="m-card-badge">{{ getSpotBadge(item) }}</span>
              <button class="m-card-fav" :class="{'is-fav': isFav('spot',item.id)}" @click.stop="toggleFav('spot',item.id)" aria-label="收藏">
                <svg width="16" height="16" viewBox="0 0 24 24" :fill="isFav('spot',item.id)?'currentColor':'none'" stroke="currentColor" stroke-width="2"><path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/></svg>
              </button>
            </div>
            <div class="m-card-body">
              <h3 class="m-card-name">{{ item.name }}</h3>
              <p class="m-card-loc">📍 {{ item.province || '' }} {{ item.city }}</p>
              <div class="m-card-meta">
                <span class="m-card-rating" v-if="item.rating">★ {{ item.rating?.toFixed?.(1) }}</span>
                <span class="m-card-count">{{ item.visitCount || 0 }} 人去过</span>
              </div>
            </div>
          </div>
        </div>
        <button class="scroll-arrow scroll-arrow-right" @click="scrollCards('spots', 1)" aria-label="向右滚动">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><polyline points="9 18 15 12 9 6"/></svg>
        </button>
      </div>
    </section>

    <!-- ====== 口碑榜单 ====== -->
    <section class="module-section module-leaderboard">
      <div class="section-header">
        <div class="section-header-left">
          <h2 class="section-title"><span class="module-icon">🏆</span> {{ t('home.leaderboard') }}</h2>
          <p class="section-subtitle">基于评分、审核评价与收藏数，按可解释规则排名</p>
        </div>
      </div>
      <div class="leaderboard-wrap">
        <div class="leaderboard-inner">
          <LeaderboardPanel :limit="8" />
        </div>
      </div>
    </section>

    <!-- ====== 必吃美食推荐 ====== -->
    <section class="module-section module-food">
      <div class="section-header">
        <div class="section-header-left">
          <h2 class="section-title"><span class="module-icon">🍜</span> {{ t('page.hotFoods') }}</h2>
          <p class="section-subtitle">各地地道风味，开启味蕾之旅</p>
        </div>
        <button class="section-more-btn" @click="router.push('/foods')">
          {{ t('home.viewAll') }}
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><line x1="5" y1="12" x2="19" y2="12"/><polyline points="12 5 19 12 12 19"/></svg>
        </button>
      </div>
      <div class="card-scroll-wrapper">
        <button class="scroll-arrow scroll-arrow-left" @click="scrollCards('foods', -1)" aria-label="向左滚动">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><polyline points="15 18 9 12 15 6"/></svg>
        </button>
        <div v-if="loadingFoods" class="card-scroll" ref="foodsScroll"><div v-for="i in 5" :key="i" class="m-card skeleton-card"><div class="skeleton-img shimmer"></div><div class="skeleton-body"><div class="skeleton-line skeleton-line-lg shimmer"></div><div class="skeleton-line skeleton-line-sm shimmer"></div></div></div></div>
        <div v-else class="card-scroll" ref="foodsScroll">
          <div v-for="(item, idx) in foodItems" :key="item.id" class="m-card m-card-food" :style="{'--ci': idx}" @click="router.push(`/foods/${item.id}`)">
            <div class="m-card-img">
              <img :src="getImg(item)" :alt="item.name" loading="lazy" />
              <span class="m-card-badge">{{ item.city || '特色' }}</span>
              <button class="m-card-fav" :class="{'is-fav': isFav('food',item.id)}" @click.stop="toggleFav('food',item.id)" aria-label="收藏">
                <svg width="16" height="16" viewBox="0 0 24 24" :fill="isFav('food',item.id)?'currentColor':'none'" stroke="currentColor" stroke-width="2"><path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/></svg>
              </button>
            </div>
            <div class="m-card-body">
              <h3 class="m-card-name">{{ item.name }}</h3>
              <p class="m-card-loc">🍽️ {{ item.city }} · {{ item.flavor || '地方特色' }}</p>
              <div class="m-card-meta">
                <span class="m-card-rating" v-if="item.rating">★ {{ item.rating?.toFixed?.(1) }}</span>
                <span class="m-card-count">{{ item.eatCount || 0 }} 人吃过</span>
              </div>
            </div>
          </div>
        </div>
        <button class="scroll-arrow scroll-arrow-right" @click="scrollCards('foods', 1)" aria-label="向右滚动">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><polyline points="9 18 15 12 9 6"/></svg>
        </button>
      </div>
    </section>

    <!-- ====== 文化体验推荐 ====== -->
    <section class="module-section module-culture">
      <div class="section-header">
        <div class="section-header-left">
          <h2 class="section-title"><span class="module-icon">🎭</span> {{ t('page.hotCultures') }}</h2>
          <p class="section-subtitle">探索非遗民俗，感受千年文化传承</p>
        </div>
        <button class="section-more-btn" @click="router.push('/cultures')">
          {{ t('home.viewAll') }}
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><line x1="5" y1="12" x2="19" y2="12"/><polyline points="12 5 19 12 12 19"/></svg>
        </button>
      </div>
      <div class="card-scroll-wrapper">
        <button class="scroll-arrow scroll-arrow-left" @click="scrollCards('cultures', -1)" aria-label="向左滚动">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><polyline points="15 18 9 12 15 6"/></svg>
        </button>
        <div v-if="loadingCultures" class="card-scroll" ref="culturesScroll"><div v-for="i in 5" :key="i" class="m-card skeleton-card"><div class="skeleton-img shimmer"></div><div class="skeleton-body"><div class="skeleton-line skeleton-line-lg shimmer"></div><div class="skeleton-line skeleton-line-sm shimmer"></div></div></div></div>
        <div v-else class="card-scroll" ref="culturesScroll">
          <div v-for="(item, idx) in cultureItems" :key="item.id" class="m-card m-card-culture" :style="{'--ci': idx}" @click="router.push(`/cultures/${item.id}`)">
            <div class="m-card-img">
              <img :src="getImg(item)" :alt="item.title" loading="lazy" />
              <span class="m-card-badge">{{ item.category || '非遗' }}</span>
              <button class="m-card-fav" :class="{'is-fav': isFav('culture',item.id)}" @click.stop="toggleFav('culture',item.id)" aria-label="收藏">
                <svg width="16" height="16" viewBox="0 0 24 24" :fill="isFav('culture',item.id)?'currentColor':'none'" stroke="currentColor" stroke-width="2"><path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/></svg>
              </button>
            </div>
            <div class="m-card-body">
              <h3 class="m-card-name">{{ item.title }}</h3>
              <p class="m-card-loc">🏺 {{ item.category }} · {{ item.region || '中国' }}</p>
              <div class="m-card-meta">
                <span class="m-card-count">{{ item.views || 0 }} 人体验</span>
              </div>
            </div>
          </div>
        </div>
        <button class="scroll-arrow scroll-arrow-right" @click="scrollCards('cultures', 1)" aria-label="向右滚动">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><polyline points="9 18 15 12 9 6"/></svg>
        </button>
      </div>
    </section>

    <!-- ====== 精彩游记分享 ====== -->
    <section class="module-section module-travelogue">
      <div class="section-header">
        <div class="section-header-left">
          <h2 class="section-title"><span class="module-icon">📝</span> {{ t('page.travelogueShare') }}</h2>
          <p class="section-subtitle">真实旅行故事，获取一手攻略</p>
        </div>
        <button class="section-more-btn" @click="router.push('/travelogues')">
          {{ t('home.viewAll') }}
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><line x1="5" y1="12" x2="19" y2="12"/><polyline points="12 5 19 12 12 19"/></svg>
        </button>
      </div>
      <div class="card-scroll-wrapper">
        <button class="scroll-arrow scroll-arrow-left" @click="scrollCards('travelogues', -1)" aria-label="向左滚动">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><polyline points="15 18 9 12 15 6"/></svg>
        </button>
        <div v-if="loadingTravelogues" class="card-scroll" ref="traveloguesScroll"><div v-for="i in 5" :key="i" class="m-card skeleton-card"><div class="skeleton-img shimmer"></div><div class="skeleton-body"><div class="skeleton-line skeleton-line-lg shimmer"></div><div class="skeleton-line skeleton-line-sm shimmer"></div></div></div></div>
        <div v-else class="card-scroll" ref="traveloguesScroll">
          <div v-for="(item, idx) in travelogueItems" :key="item.id" class="m-card m-card-travelogue" :style="{'--ci': idx}" @click="router.push(`/travelogues/${item.id}`)">
            <div class="m-card-img">
              <img :src="getImg(item)" :alt="item.title" loading="lazy" />
              <span class="m-card-badge">{{ item.isAiGenerated ? 'AI 创作' : '精华' }}</span>
              <button class="m-card-fav" :class="{'is-fav': isFav('travelogue',item.id)}" @click.stop="toggleFav('travelogue',item.id)" aria-label="收藏">
                <svg width="16" height="16" viewBox="0 0 24 24" :fill="isFav('travelogue',item.id)?'currentColor':'none'" stroke="currentColor" stroke-width="2"><path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/></svg>
              </button>
            </div>
            <div class="m-card-body">
              <h3 class="m-card-name">{{ item.title }}</h3>
              <p class="m-card-loc">✍️ {{ item.username || '匿名用户' }} · {{ item.destination || '' }}</p>
              <div class="m-card-meta">
                <span class="m-card-count">{{ item.views || 0 }} 人阅读</span>
              </div>
            </div>
          </div>
        </div>
        <button class="scroll-arrow scroll-arrow-right" @click="scrollCards('travelogues', 1)" aria-label="向右滚动">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><polyline points="9 18 15 12 9 6"/></svg>
        </button>
      </div>
    </section>

    <!-- ====== 猜你喜欢（个性化推荐） ====== -->
    <section class="module-section module-recommend" v-if="recommendItems.length">
      <div class="section-header">
        <div class="section-header-left">
          <h2 class="section-title"><span class="module-icon">💡</span> {{ t('page.guessYouLike') }}</h2>
          <p class="section-subtitle">基于你的偏好，为你精心挑选</p>
        </div>
      </div>
      <div class="recommend-grid">
        <div
          v-for="(item, idx) in recommendItems"
          :key="item.id"
          class="recommend-card"
          :style="{ '--ri': idx }"
        >
          <div class="recommend-img" @click="router.push(`/spots/${item.id}`)">
            <img :src="getImg(item)" :alt="item.name" loading="lazy" />
            <span class="recommend-badge">为你推荐</span>
          </div>
          <div class="recommend-body">
            <h3 class="recommend-name" @click="router.push(`/spots/${item.id}`)">{{ item.name }}</h3>
            <p class="recommend-loc">📍 {{ item.province || '' }} {{ item.city }}</p>
            <div class="recommend-reason" v-if="item._reason">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/>
              </svg>
              <span>{{ item._reason }}</span>
            </div>
            <div class="recommend-meta">
              <span class="recommend-rating" v-if="item.rating">★ {{ item.rating?.toFixed?.(1) }}</span>
              <span class="recommend-count">{{ item.visitCount || 0 }} 人去过</span>
            </div>
            <button class="recommend-feedback" @click.stop="showFeedback(item, idx)" title="不感兴趣">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
              </svg>
              不感兴趣
            </button>
          </div>
        </div>
      </div>
    </section>

    <!-- ====== Highlights ====== -->
    <section class="section-highlights">
      <div class="highlights-inner">
        <span class="highlight-item">
          <span class="highlight-icon">✨</span>
          已收录 <strong>{{ cityCount }}</strong> 城市
        </span>
        <span class="highlight-dot">·</span>
        <span class="highlight-item">
          <strong>{{ spotCount }}</strong> 精选景点
        </span>
        <span class="highlight-dot">·</span>
        <span class="highlight-item">
          <strong>{{ shareCount }}</strong> 用户分享
        </span>
      </div>
    </section>

    <!-- ====== 反馈弹窗 ====== -->
    <Teleport to="body">
      <Transition name="modal">
        <div class="feedback-overlay" v-if="feedbackTarget" @click.self="feedbackTarget = null">
          <div class="feedback-modal">
            <div class="feedback-header">
              <h3>告诉我们原因</h3>
              <button class="feedback-close" @click="feedbackTarget = null">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                  <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
                </svg>
              </button>
            </div>
            <div class="feedback-body">
              <p class="feedback-desc">选择原因后，我们会为你优化推荐</p>
              <div class="feedback-options">
                <button
                  v-for="reason in feedbackReasons"
                  :key="reason"
                  class="feedback-option"
                  @click="submitFeedback(reason)"
                >
                  {{ reason }}
                </button>
              </div>
            </div>
          </div>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'

import { useRouter } from 'vue-router'
import { getHotSpots } from '@tourist/api/spot'
import { getFoodsByCity } from '@tourist/api/food'
import { getCulturesByCategory } from '@tourist/api/culture'
import { getPublishedTravelogues } from '@tourist/api/travelogue'
import { getProfileRecommendation, getRecommendReasons, submitRecommendFeedback } from '@tourist/api/recommend'
import { getPublicStats } from '@tourist/api/stats'
import LeaderboardPanel from '../components/LeaderboardPanel.vue'
import { useUserStore } from '../stores/user'
import { ElMessage } from 'element-plus'
const { t } = useI18n()

const router = useRouter()
const userStore = useUserStore()

const showAiOverlay = ref(false)
const aiInput = ref('')

// 猜你喜欢 - 个性化推荐
const recommendItems = ref([])
const loadingRecommend = ref(false)

// 反馈相关
const feedbackTarget = ref(null)
const feedbackTargetIdx = ref(-1)
const feedbackReasons = [
  '太商业化了',
  '不是我喜欢的类型',
  '距离太远',
  '门票太贵',
  '已经去过了',
  '其他原因'
]
const aiTags = ['带孩子去三亚玩三天', '预算3000周末游', '云南五日游攻略', '第一次去北京怎么安排']
const aiQuickQuestions = [
  '江浙沪周边有哪些适合周末去的景点？',
  '暑假带孩子去哪里玩比较好？',
  '有哪些小众但很美的旅行地推荐？',
  '预算5000元能去哪玩五天？'
]

function openAiChat(query) {
  showAiOverlay.value = false
  aiInput.value = ''
  router.push({ path: '/ai-chat', query: query ? { q: query } : {} })
}

const categories = [
  { name: '景点探索', icon: '🏔️', color: '#2A9D8F', bg: 'linear-gradient(135deg, #e8f5e9, #c8e6c9)', route: '/spots' },
  { name: '美食之旅', icon: '🍜', color: '#F28F3B', bg: 'linear-gradient(135deg, #fff3e0, #ffe0b2)', route: '/foods' },
  { name: '文化寻踪', icon: '🎭', color: '#7B68EE', bg: 'linear-gradient(135deg, #e8eaf6, #c5cae9)', route: '/cultures' },
  { name: '游记分享', icon: '📝', color: '#1890FF', bg: 'linear-gradient(135deg, #e3f2fd, #bbdefb)', route: '/travelogues' }
]

const loadingSpots = ref(true)
const spotItems = ref([])

const loadingFoods = ref(true)
const foodItems = ref([])

const loadingCultures = ref(true)
const cultureItems = ref([])

const loadingTravelogues = ref(true)
const travelogueItems = ref([])

// 平台公开统计（首页展示数字，来自接口而非写死）
const shareCount = ref(0)
const spotCount = ref(0)
const cityCount = ref(0)

// 滚动容器引用
const spotsScroll = ref(null)
const foodsScroll = ref(null)
const culturesScroll = ref(null)
const traveloguesScroll = ref(null)

const favoriteSet = ref(new Set())

function isFav(type, id) {
  return favoriteSet.value.has(`${type}-${id}`)
}

function toggleFav(type, id) {
  const key = `${type}-${id}`
  if (favoriteSet.value.has(key)) {
    favoriteSet.value.delete(key)
  } else {
    favoriteSet.value.add(key)
  }
  favoriteSet.value = new Set(favoriteSet.value)
}

function parseImages(images) {
  if (!images) return []
  if (Array.isArray(images)) return images
  try {
    const parsed = JSON.parse(images)
    return Array.isArray(parsed) ? parsed : []
  } catch { return [] }
}

function getImg(item) {
  // coverImage 是纯URL字符串，直接用
  if (item.coverImage) return item.coverImage
  const imgs = parseImages(item.images)
  return imgs[0] || '/images/placeholder.png'
}

function getSpotBadge(item) {
  const tags = parseImages(item.tags)
  if (tags.includes('自然风光')) return '网红打卡'
  if (tags.includes('历史古迹')) return '历史名胜'
  if (item.rating >= 4.8) return '5A景区'
  if (item.rating >= 4.5) return '热门景点'
  return tags[0] || '值得一去'
}

// 滚动卡片函数
const scrollRefs = { spots: spotsScroll, foods: foodsScroll, cultures: culturesScroll, travelogues: traveloguesScroll }

function scrollCards(module, direction) {
  const scrollEl = scrollRefs[module]?.value
  if (!scrollEl) return
  const cardWidth = 278 // 卡片宽度 + gap
  const scrollAmount = cardWidth * 2
  scrollEl.scrollBy({ left: direction * scrollAmount, behavior: 'smooth' })
}

onMounted(async () => {
  // 加载景点
  try {
    const res = await getHotSpots(6)
    spotItems.value = res.data || []
  } catch (e) { console.error('Spots load error:', e) }
  finally { loadingSpots.value = false }

  // 加载美食
  try {
    const [f1, f2] = await Promise.all([getFoodsByCity('北京', 3), getFoodsByCity('成都', 3)])
    const all = [...(f1.data || []), ...(f2.data || [])]
    foodItems.value = all.filter((f, i, arr) => arr.findIndex(x => x.id === f.id) === i).slice(0, 6)
  } catch (e) { console.error('Foods load error:', e) }
  finally { loadingFoods.value = false }

  // 加载文化
  try {
    const [c1, c2] = await Promise.all([getCulturesByCategory('非遗', 3), getCulturesByCategory('民俗', 3)])
    const all = [...(c1.data || []), ...(c2.data || [])]
    cultureItems.value = all.filter((c, i, arr) => arr.findIndex(x => x.id === c.id) === i).slice(0, 6)
  } catch (e) { console.error('Cultures load error:', e) }
  finally { loadingCultures.value = false }

  // 加载游记
  try {
    const res = await getPublishedTravelogues({ pageSize: 6 })
    const pageData = res.data || {}
    travelogueItems.value = pageData.rows || pageData.records || []
  } catch (e) { console.error('Travelogues load error:', e) }
  finally { loadingTravelogues.value = false }

  // 加载平台统计
  try {
    const res = await getPublicStats()
    shareCount.value = res.data?.travelogues || 0
    spotCount.value = res.data?.spots || 0
    cityCount.value = res.data?.cities || 0
  } catch (e) { console.error('Stats load error:', e) }

  // 加载猜你喜欢（仅登录用户）
  if (userStore.isLoggedIn) {
    try {
      loadingRecommend.value = true
      const res = await getProfileRecommendation()
      const items = (res.data || []).slice(0, 4)
      // 为每个推荐景点加载理由
      for (const item of items) {
        try {
          const reasonRes = await getRecommendReasons(item.id)
          const reasons = reasonRes.data || []
          item._reason = reasons[0] || '基于您的浏览偏好推荐'
        } catch {
          item._reason = '基于您的浏览偏好推荐'
        }
      }
      recommendItems.value = items
    } catch (e) { console.error('Recommend load error:', e) }
    finally { loadingRecommend.value = false }
  }
})

// 显示反馈弹窗
function showFeedback(item, idx) {
  feedbackTarget.value = item
  feedbackTargetIdx.value = idx
}

// 提交反馈
async function submitFeedback(reason) {
  if (!feedbackTarget.value) return
  try {
    await submitRecommendFeedback({ spotId: feedbackTarget.value.id, reason })
    // 从列表中移除
    recommendItems.value.splice(feedbackTargetIdx.value, 1)
    feedbackTarget.value = null
    feedbackTargetIdx.value = -1
    ElMessage.success('感谢反馈，我们会为你优化推荐')
  } catch {
    ElMessage.error('提交失败')
  }
}
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Playfair+Display:ital,wght@0,400;0,600;0,700;1,400&family=DM+Sans:wght@300;400;500;600&family=Noto+Serif+SC:wght@400;600;700&display=swap');

.home {
  --c-bg: #FAF6F1;
  --c-surface: #FFFFFF;
  --c-text: #1A1614;
  --c-text2: #4A4540;
  --c-text3: #8A8580;
  --c-primary: #C8553D;
  --c-primary-light: #E87461;
  --c-accent: #F28F3B;
  --c-border: rgba(0,0,0,0.06);
  --font-display: 'Playfair Display', 'Noto Serif SC', Georgia, serif;
  --font-body: 'DM Sans', 'Noto Serif SC', -apple-system, sans-serif;
  --radius: 16px;
  --radius-sm: 10px;
  --radius-pill: 100px;
  background: var(--c-bg);
  min-height: 100vh;
}

/* AI Banner */
.ai-banner { padding: 24px 24px 0; }
.ai-banner-inner {
  max-width: 1200px; margin: 0 auto;
  background: linear-gradient(135deg, #C8553D 0%, #F28F3B 50%, #D4A853 100%);
  border-radius: 20px; padding: 40px 44px;
  display: flex; align-items: center; gap: 40px;
  position: relative; overflow: hidden;
}
.ai-banner-inner::before {
  content: ''; position: absolute; inset: 0;
  background: radial-gradient(circle at 80% 20%, rgba(255,255,255,0.15) 0%, transparent 50%);
  pointer-events: none;
}
.ai-banner-left { flex: 1; position: relative; z-index: 2; }
.ai-badge {
  display: inline-flex; align-items: center; gap: 6px;
  font-family: var(--font-body); font-size: 12px; font-weight: 600;
  color: rgba(255,255,255,0.9);
  background: rgba(255,255,255,0.15); padding: 5px 14px;
  border-radius: var(--radius-pill); margin-bottom: 16px;
  backdrop-filter: blur(4px); letter-spacing: 0.05em;
}
.ai-title {
  font-family: var(--font-display); font-size: 28px; font-weight: 700;
  color: #fff; margin-bottom: 8px; line-height: 1.3;
}
.ai-desc {
  font-family: var(--font-body); font-size: 14px;
  color: rgba(255,255,255,0.8); margin-bottom: 20px; line-height: 1.6;
}
.ai-tags { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 20px; }
.ai-tag {
  font-family: var(--font-body); font-size: 13px; color: #fff;
  background: rgba(255,255,255,0.18); border: 1px solid rgba(255,255,255,0.25);
  border-radius: var(--radius-pill); padding: 7px 16px; cursor: pointer;
  transition: all 0.25s; display: flex; align-items: center; gap: 5px;
}
.ai-tag:hover { background: rgba(255,255,255,0.3); transform: translateY(-2px); }
.ai-tag-icon { font-size: 14px; }
.ai-cta {
  display: inline-flex; align-items: center; gap: 8px;
  font-family: var(--font-body); font-size: 14px; font-weight: 600;
  color: var(--c-primary); background: #fff; border: none;
  border-radius: var(--radius-pill); padding: 12px 28px; cursor: pointer;
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
  box-shadow: 0 4px 16px rgba(0,0,0,0.1);
}
.ai-cta:hover { transform: translateY(-3px) scale(1.02); box-shadow: 0 8px 28px rgba(0,0,0,0.15); }
.ai-cta:active { transform: scale(0.97); }
.ai-banner-right { position: relative; z-index: 2; flex-shrink: 0; }
.ai-illustration { position: relative; width: 140px; height: 140px; }
.ai-globe { font-size: 80px; animation: globeFloat 4s ease-in-out infinite; }
.ai-float { position: absolute; font-size: 28px; animation: floatAround 5s ease-in-out infinite; }
.ai-float-1 { top: -10px; right: 0; animation-delay: 0s; }
.ai-float-2 { bottom: 10px; right: -10px; animation-delay: -1.5s; }
.ai-float-3 { bottom: 0; left: 0; animation-delay: -3s; }
@keyframes globeFloat { 0%,100%{transform:translateY(0)} 50%{transform:translateY(-10px)} }
@keyframes floatAround {
  0%,100%{transform:translate(0,0) rotate(0deg)}
  25%{transform:translate(5px,-8px) rotate(5deg)}
  50%{transform:translate(-3px,-12px) rotate(-3deg)}
  75%{transform:translate(8px,-5px) rotate(3deg)}
}

/* AI Overlay */
.ai-overlay {
  position: fixed; inset: 0; background: rgba(0,0,0,0.4); z-index: 1000;
  display: flex; align-items: center; justify-content: center; backdrop-filter: blur(4px);
}
.ai-chat-float {
  width: 440px; max-width: 90vw; background: #fff;
  border-radius: 20px; box-shadow: 0 24px 80px rgba(0,0,0,0.2); overflow: hidden;
}
.ai-chat-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 18px 22px; border-bottom: 1px solid var(--c-border);
  background: linear-gradient(135deg, #C8553D, #F28F3B);
}
.ai-chat-header h3 { font-family: var(--font-display); font-size: 17px; color: #fff; }
.ai-close-btn {
  background: rgba(255,255,255,0.2); border: none; border-radius: 50%;
  width: 32px; height: 32px; display: flex; align-items: center; justify-content: center;
  cursor: pointer; color: #fff; transition: background 0.2s;
}
.ai-close-btn:hover { background: rgba(255,255,255,0.3); }
.ai-chat-body { padding: 22px; }
.ai-chat-welcome { display: flex; gap: 12px; margin-bottom: 18px; }
.ai-chat-avatar {
  width: 36px; height: 36px; border-radius: 50%;
  background: linear-gradient(135deg, #C8553D, #F28F3B);
  display: flex; align-items: center; justify-content: center; font-size: 18px; flex-shrink: 0;
}
.ai-chat-welcome p {
  font-family: var(--font-body); font-size: 14px; color: var(--c-text2); line-height: 1.6; padding-top: 6px;
}
.ai-quick-questions { display: flex; flex-direction: column; gap: 8px; }
.ai-quick-btn {
  font-family: var(--font-body); font-size: 13px; color: var(--c-primary);
  background: rgba(200,85,61,0.06); border: 1px solid rgba(200,85,61,0.12);
  border-radius: var(--radius-sm); padding: 10px 16px; cursor: pointer;
  text-align: left; transition: all 0.2s;
}
.ai-quick-btn:hover { background: rgba(200,85,61,0.12); border-color: rgba(200,85,61,0.2); }
.ai-chat-input-area {
  display: flex; gap: 8px; padding: 16px 22px; border-top: 1px solid var(--c-border);
}
.ai-chat-input-area input {
  flex: 1; border: 1px solid var(--c-border); border-radius: var(--radius-pill);
  padding: 10px 18px; font-family: var(--font-body); font-size: 14px; outline: none;
  transition: border-color 0.2s;
}
.ai-chat-input-area input:focus { border-color: var(--c-primary); }
.ai-send-btn {
  width: 40px; height: 40px; border-radius: 50%; border: none;
  background: var(--c-primary); color: #fff; display: flex;
  align-items: center; justify-content: center; cursor: pointer;
  transition: all 0.2s; flex-shrink: 0;
}
.ai-send-btn:hover { background: var(--c-primary-light); transform: scale(1.05); }
.overlay-fade-enter-active,.overlay-fade-leave-active { transition: opacity 0.3s; }
.overlay-fade-enter-from,.overlay-fade-leave-to { opacity: 0; }

/* Categories */
.section-categories { padding: 32px 24px 0; }
.categories-grid {
  max-width: 1200px; margin: 0 auto;
  display: grid; grid-template-columns: repeat(4, 1fr); gap: 20px;
}
.category-card {
  display: flex; flex-direction: column; align-items: center; gap: 10px;
  padding: 24px 12px; background: var(--c-surface); border-radius: var(--radius);
  cursor: pointer; transition: all 0.3s cubic-bezier(0.16, 1, 0.3, 1);
  animation: cardFadeIn 0.5s cubic-bezier(0.16, 1, 0.3, 1) both;
  animation-delay: calc(var(--ci, 0) * 0.06s); border: 1px solid var(--c-border);
}
.category-card:hover { transform: translateY(-6px); box-shadow: 0 12px 32px rgba(0,0,0,0.08); border-color: rgba(200,85,61,0.15); }
.category-card:active { transform: scale(0.96); }
.cat-icon-wrap {
  width: 56px; height: 56px; border-radius: 50%;
  display: flex; align-items: center; justify-content: center;
}
.cat-icon { font-size: 28px; }
.cat-name { font-family: var(--font-body); font-size: 14px; font-weight: 600; color: var(--c-text); }
@keyframes cardFadeIn { from{opacity:0;transform:translateY(16px)} to{opacity:1;transform:translateY(0)} }

/* Section Header */
.section-header {
  max-width: 1200px; margin: 0 auto 20px;
  display: flex; align-items: flex-end; justify-content: space-between;
}
.section-header-left { flex: 1; }
.section-title { font-family: var(--font-display); font-size: 24px; font-weight: 700; color: var(--c-text); margin-bottom: 4px; }
.section-subtitle { font-family: var(--font-body); font-size: 14px; color: var(--c-text3); }
.section-more-btn {
  display: inline-flex; align-items: center; gap: 5px;
  font-family: var(--font-body); font-size: 14px; font-weight: 500;
  color: var(--c-primary); background: none; border: none; cursor: pointer;
  padding: 8px 0; transition: gap 0.2s; white-space: nowrap;
}
.section-more-btn:hover { gap: 9px; }

/* ===== 模块通用样式 ===== */
.module-section { padding: 40px 24px 0; }
.module-icon { margin-right: 6px; }
.card-scroll-wrapper {
  position: relative; max-width: 1200px; margin: 0 auto;
}
.card-scroll {
  display: flex; gap: 18px;
  overflow-x: auto; scroll-snap-type: x mandatory;
  -webkit-overflow-scrolling: touch; padding: 4px 0 16px; scrollbar-width: none;
}
.card-scroll::-webkit-scrollbar { display: none; }

/* 滚动箭头 */
.scroll-arrow {
  position: absolute; top: 50%; transform: translateY(-50%);
  width: 40px; height: 40px; border-radius: 50%; border: none;
  background: rgba(255,255,255,0.85); backdrop-filter: blur(8px);
  color: var(--c-text); cursor: pointer; z-index: 10;
  display: flex; align-items: center; justify-content: center;
  transition: all 0.25s ease; opacity: 0;
  box-shadow: 0 2px 12px rgba(0,0,0,0.1);
}
.scroll-arrow-left { left: -8px; }
.scroll-arrow-right { right: -8px; }
.card-scroll-wrapper:hover .scroll-arrow { opacity: 1; }
.scroll-arrow:hover {
  background: #fff; transform: translateY(-50%) scale(1.1);
  box-shadow: 0 4px 20px rgba(0,0,0,0.15);
}
.scroll-arrow:active { transform: translateY(-50%) scale(0.95); }
.m-card {
  flex: 0 0 260px; scroll-snap-align: start; background: var(--c-surface);
  border-radius: var(--radius); overflow: hidden; cursor: pointer;
  transition: transform 0.35s cubic-bezier(0.16,1,0.3,1), box-shadow 0.35s;
  animation: cardFadeIn 0.5s cubic-bezier(0.16,1,0.3,1) both;
  animation-delay: calc(var(--ci, 0) * 0.07s); border: 1px solid var(--c-border);
}
.m-card:hover { transform: translateY(-6px); box-shadow: 0 16px 40px rgba(0,0,0,0.1); }
.m-card:active { transform: scale(0.97); }
.m-card-img { position: relative; height: 170px; overflow: hidden; }
.m-card-img img { width:100%;height:100%;object-fit:cover;transition:transform 0.5s cubic-bezier(0.16,1,0.3,1); }
.m-card:hover .m-card-img img { transform: scale(1.06); }
.m-card-badge {
  position: absolute; top: 10px; left: 10px;
  font-family: var(--font-body); font-size: 11px; font-weight: 600;
  color: #fff; padding: 3px 10px; border-radius: var(--radius-pill); backdrop-filter: blur(4px);
}
.m-card-fav {
  position: absolute; top: 10px; right: 10px;
  width: 28px; height: 28px; border-radius: 50%; border: none;
  background: rgba(255,255,255,0.8); backdrop-filter: blur(4px); color: #ccc;
  display: flex; align-items: center; justify-content: center; cursor: pointer; transition: all 0.2s;
}
.m-card-fav:hover { background: #fff; transform: scale(1.15); }
.m-card-fav.is-fav { color: #E53E3E; animation: heartBounce 0.4s cubic-bezier(0.34,1.56,0.64,1); }
@keyframes heartBounce { 0%{transform:scale(1)} 30%{transform:scale(1.3)} 60%{transform:scale(0.9)} 100%{transform:scale(1)} }
.m-card-body { padding: 14px 16px 18px; }
.m-card-name {
  font-family: var(--font-display); font-size: 16px; font-weight: 600;
  color: var(--c-text); margin-bottom: 6px; line-height: 1.3;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.m-card-loc { font-family: var(--font-body); font-size: 13px; color: var(--c-text3); margin-bottom: 10px; }
.m-card-meta { display: flex; align-items: center; gap: 12px; }
.m-card-rating { font-family: var(--font-body); font-size: 13px; font-weight: 600; color: var(--c-accent); }
.m-card-count { font-family: var(--font-body); font-size: 12px; color: var(--c-text3); }

/* 景点 - 森林绿 */
.module-spot .m-card-badge { background: rgba(42,157,143,0.9); }
.module-spot .m-card-rating { color: #2A9D8F; }
.module-spot .m-card:hover { border-color: rgba(42,157,143,0.3); }

/* 美食 - 暖橙红 */
.module-food .m-card-badge { background: rgba(230,57,70,0.9); }
.module-food .m-card-rating { color: #E63946; }
.module-food .m-card:hover { border-color: rgba(242,143,59,0.3); }

/* 文化 - 紫金色 */
.module-culture .m-card-badge { background: rgba(123,104,238,0.9); }
.module-culture .m-card-count { color: #7B68EE; }
.module-culture .m-card:hover { border-color: rgba(123,104,238,0.3); }

/* 游记 - 天蓝灰 */
.module-travelogue .m-card-badge { background: rgba(24,144,255,0.9); }
.module-travelogue .m-card-count { color: #1890FF; }
.module-travelogue .m-card:hover { border-color: rgba(24,144,255,0.3); }

/* Skeleton */
.skeleton-card { pointer-events: none; }
.skeleton-img { height: 170px; background: #e8e4e0; }
.skeleton-body { padding: 14px 16px 18px; }
.skeleton-line { height: 14px; border-radius: 7px; background: #e8e4e0; margin-bottom: 10px; }
.skeleton-line-lg { width: 80%; height: 16px; }
.skeleton-line-sm { width: 60%; }
.shimmer { background: linear-gradient(90deg,#e8e4e0 25%,#f0ece8 50%,#e8e4e0 75%); background-size: 200% 100%; animation: shimmer 1.5s ease-in-out infinite; }
@keyframes shimmer { 0%{background-position:200% 0} 100%{background-position:-200% 0} }

/* ===== 猜你喜欢 ===== */
.module-recommend { padding: 40px 24px 0; }
.module-leaderboard { padding: 40px 24px 0; }
.module-leaderboard .leaderboard-wrap { background: #FAF8F5; border-radius: 18px; padding: 20px; }

.quick-entries { padding: 24px 24px 0; }
.quick-entries-inner, .leaderboard-inner { max-width: 1200px; margin: 0 auto; }
.quick-entry { display: flex; align-items: center; gap: 14px; width: 100%; text-align: left; padding: 16px 20px; border: 1px solid rgba(42,157,143,.2); border-radius: 16px; background: linear-gradient(135deg, #eef7f4, #f7fbf9); cursor: pointer; transition: transform .2s, box-shadow .2s; }
.quick-entry:hover { transform: translateY(-2px); box-shadow: 0 8px 20px rgba(42,157,143,.12); }
.quick-entry-icon { font-size: 26px; }
.quick-entry-text { flex: 1; display: flex; flex-direction: column; gap: 3px; }
.quick-entry-text strong { font-size: 15px; color: #1A1614; }
.quick-entry-text small { font-size: 12px; color: #7A8F85; }
.quick-entry-arrow { color: #2A9D8F; font-size: 20px; }
.knowledge-entry { border-color: rgba(123,104,238,.2); background: linear-gradient(135deg, #f3f1fb, #faf9ff); }
.knowledge-entry:hover { box-shadow: 0 8px 20px rgba(123,104,238,.12); }
.knowledge-entry .quick-entry-text small { color: #8B85A8; }
.knowledge-entry .quick-entry-arrow { color: #7B68EE; }
.recommend-grid {
  max-width: 1200px; margin: 0 auto;
  display: grid; grid-template-columns: repeat(4, 1fr); gap: 24px;
}
.recommend-card {
  background: var(--c-surface); border-radius: var(--radius); overflow: hidden;
  border: 1px solid var(--c-border);
  animation: cardFadeIn 0.5s cubic-bezier(0.16,1,0.3,1) both;
  animation-delay: calc(var(--ri, 0) * 0.08s);
  transition: all 0.3s cubic-bezier(0.16,1,0.3,1);
}
.recommend-card:hover { transform: translateY(-4px); box-shadow: 0 12px 32px rgba(0,0,0,0.08); }
.recommend-img {
  position: relative; height: 160px; overflow: hidden; cursor: pointer;
}
.recommend-img img { width:100%;height:100%;object-fit:cover;transition:transform 0.5s; }
.recommend-card:hover .recommend-img img { transform: scale(1.06); }
.recommend-badge {
  position: absolute; top: 10px; left: 10px;
  font-family: var(--font-body); font-size: 11px; font-weight: 600;
  color: #fff; padding: 3px 10px; border-radius: var(--radius-pill);
  background: rgba(200,85,61,0.9); backdrop-filter: blur(4px);
}
.recommend-body { padding: 14px 16px 16px; }
.recommend-name {
  font-family: var(--font-display); font-size: 16px; font-weight: 600;
  color: var(--c-text); margin-bottom: 4px; cursor: pointer;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.recommend-name:hover { color: var(--c-primary); }
.recommend-loc { font-family: var(--font-body); font-size: 13px; color: var(--c-text3); margin-bottom: 8px; }
.recommend-reason {
  display: flex; align-items: flex-start; gap: 6px;
  padding: 8px 10px; background: rgba(200,85,61,0.04);
  border-radius: 8px; margin-bottom: 8px;
  border-left: 2px solid var(--c-primary);
}
.recommend-reason svg { color: var(--c-primary); flex-shrink: 0; margin-top: 1px; }
.recommend-reason span {
  font-family: var(--font-body); font-size: 12px; color: var(--c-text2);
  line-height: 1.5;
}
.recommend-meta { display: flex; align-items: center; gap: 12px; margin-bottom: 6px; }
.recommend-rating { font-family: var(--font-body); font-size: 13px; font-weight: 600; color: var(--c-accent); }
.recommend-count { font-family: var(--font-body); font-size: 12px; color: var(--c-text3); }
.recommend-feedback {
  display: inline-flex; align-items: center; gap: 4px;
  font-family: var(--font-body); font-size: 11px; color: var(--c-text3);
  background: none; border: none; cursor: pointer; padding: 4px 0;
  transition: color 0.2s;
}
.recommend-feedback:hover { color: var(--c-red, #E53E3E); }

/* ===== 反馈弹窗 ===== */
.feedback-overlay {
  position: fixed; inset: 0; background: rgba(0,0,0,0.4); z-index: 1000;
  display: flex; align-items: center; justify-content: center; backdrop-filter: blur(4px);
}
.feedback-modal {
  width: 380px; max-width: 90vw; background: #fff;
  border-radius: 16px; box-shadow: 0 24px 80px rgba(0,0,0,0.2); overflow: hidden;
}
.feedback-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 18px 22px; border-bottom: 1px solid var(--c-border);
}
.feedback-header h3 {
  font-family: var(--font-display); font-size: 17px; color: var(--c-text); margin: 0;
}
.feedback-close {
  background: rgba(0,0,0,0.05); border: none; border-radius: 50%;
  width: 32px; height: 32px; display: flex; align-items: center; justify-content: center;
  cursor: pointer; color: var(--c-text3); transition: all 0.2s;
}
.feedback-close:hover { background: rgba(0,0,0,0.1); color: var(--c-text); }
.feedback-body { padding: 22px; }
.feedback-desc {
  font-family: var(--font-body); font-size: 14px; color: var(--c-text3);
  margin-bottom: 16px;
}
.feedback-options { display: flex; flex-direction: column; gap: 8px; }
.feedback-option {
  font-family: var(--font-body); font-size: 14px; color: var(--c-text2);
  background: var(--c-bg, #FAF6F1); border: 1px solid var(--c-border);
  border-radius: 10px; padding: 12px 16px; cursor: pointer;
  text-align: left; transition: all 0.2s;
}
.feedback-option:hover {
  border-color: rgba(200,85,61,0.3); background: rgba(200,85,61,0.04);
  color: var(--c-primary);
}

/* Modal transition */
.modal-enter-active, .modal-leave-active { transition: opacity 0.3s; }
.modal-enter-from, .modal-leave-to { opacity: 0; }

@media (max-width: 900px) {
  .recommend-grid { grid-template-columns: repeat(2, 1fr); gap: 14px; }
}
@media (max-width: 640px) {
  .recommend-grid { grid-template-columns: 1fr; }
  .module-recommend { padding: 28px 16px 0; }
}
/* 猜你喜欢与下方统计条之间的缝隙 */
.section-highlights { margin-top: 24px; }
.highlights-inner {
  max-width:1200px;margin:0 auto;display:flex;align-items:center;justify-content:center;
  gap:16px;flex-wrap:wrap;padding:24px 32px;background:var(--c-surface);
  border-radius:var(--radius);border:1px solid var(--c-border);
}
.highlight-item { font-family:var(--font-body);font-size:15px;color:var(--c-text2);display:flex;align-items:center;gap:6px; }
.highlight-item strong { color:var(--c-primary);font-weight:700;font-size:18px; }
.highlight-icon { font-size: 18px; }
.highlight-dot { color:var(--c-text3);opacity:0.3;font-size:14px; }

/* Responsive */
@media (max-width: 900px) {
  .ai-banner-inner { flex-direction:column;padding:28px 24px;gap:20px; }
  .ai-banner-right { display: none; }
  .ai-title { font-size: 22px; }
  .categories-grid { grid-template-columns:repeat(3,1fr);gap:12px; }
  .content-grid { grid-template-columns:repeat(2,1fr); }
}
@media (max-width: 640px) {
  .ai-banner { padding: 16px 16px 0; }
  .ai-banner-inner { padding:24px 20px;border-radius:16px; }
  .ai-title { font-size: 20px; }
  .ai-tags { gap: 6px; }
  .ai-tag { font-size:12px;padding:6px 12px; }
  .section-categories { padding: 24px 16px 0; }
  .categories-grid { grid-template-columns:repeat(2,1fr);gap:10px; }
  .category-card { padding: 16px 8px; }
  .cat-icon-wrap { width:48px;height:48px; }
  .cat-icon { font-size: 24px; }
  .cat-name { font-size: 12px; }
  .module-section { padding: 28px 16px 0; }
  .section-title { font-size: 20px; }
  .highlights-inner { flex-direction:column;gap:10px;padding:20px; }
  .highlight-dot { display: none; }
}
</style>
