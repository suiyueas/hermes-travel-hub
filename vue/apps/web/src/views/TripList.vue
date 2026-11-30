<template>
  <div class="trip-page">
    <!-- ═══ 顶部导航 ═══ -->
    <header class="page-nav">
      <div class="nav-left">
        <button class="back-btn" @click="router.back()">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <polyline points="15 18 9 12 15 6"/>
          </svg>
        </button>
        <h1 class="nav-title">{{ isGuest ? '公共行程广场' : '我的行程' }}</h1>
      </div>
      <div class="nav-right">
        <button class="share-square-btn" @click="router.push('/trips/share')">{{ t('trip.square') }}</button>
        <button v-if="!isGuest" class="create-btn" @click="showActionSheet = true">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round">
            <line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/>
          </svg>
          <span>{{ t('trip.newTrip') }}</span>
        </button>
        <button v-if="!isGuest" class="more-btn" @click="showMoreMenu = !showMoreMenu">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="12" cy="5" r="1"/><circle cx="12" cy="12" r="1"/><circle cx="12" cy="19" r="1"/>
          </svg>
        </button>
        <!-- 更多菜单 -->
        <Transition name="menu">
          <div v-if="showMoreMenu" class="more-menu" @click="showMoreMenu = false">
            <div class="menu-item" @click="refreshList">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <polyline points="23 4 23 10 17 10"/><path d="M20.49 15a9 9 0 1 1-2.12-9.36L23 10"/>
              </svg>
              <span>刷新列表</span>
            </div>
            <div class="menu-item" @click="toggleSortMenu">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <line x1="4" y1="6" x2="20" y2="6"/><line x1="4" y1="12" x2="16" y2="12"/><line x1="4" y1="18" x2="12" y2="18"/>
              </svg>
              <span>排序方式</span>
            </div>
          </div>
        </Transition>
      </div>
    </header>

    <!-- 游客只读模式提示：仅展示公开数据，个人数据隔离 -->
    <div v-if="isGuest" class="guest-banner">
      <span>👀 当前为游客只读模式，仅展示公开行程；个人行程、收藏与订单不会加载。登录后可创建和管理自己的行程。</span>
      <button @click="router.push({ path: '/login', query: { redirect: '/trips' } })">去登录</button>
    </div>

    <!-- ═══ 状态分类Tab ═══ -->
    <div v-if="!isGuest" class="status-tabs">
      <div
        v-for="tab in tabs"
        :key="tab.value"
        class="tab-item"
        :class="{ active: activeTab === tab.value }"
        @click="switchTab(tab.value)"
      >
        <span class="tab-label">{{ tab.label }}</span>
        <span class="tab-count" :class="{ active: activeTab === tab.value }">
          {{ getTabCount(tab.value) }}
        </span>
      </div>
    </div>

    <!-- ═══ 排序切换 ═══ -->
    <div class="sort-bar">
      <div
        v-for="sort in sortOptions"
        :key="sort.value"
        class="sort-item"
        :class="{ active: currentSort === sort.value }"
        @click="currentSort = sort.value"
      >
        {{ sort.label }}
        <svg v-if="currentSort === sort.value" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round">
          <polyline :points="sortOrder === 'asc' ? '18 15 12 9 6 15' : '6 9 12 15 18 9'"/>
        </svg>
      </div>
    </div>

    <!-- ═══ 行程列表 ═══ -->
    <div v-loading="loading" class="trips-container">
      <TransitionGroup name="trip-list">
        <div
          v-for="trip in filteredTrips"
          :key="trip.id"
          class="trip-card-wrapper"
          @touchstart="handleTouchStart($event, trip.id)"
          @touchmove="handleTouchMove($event, trip.id)"
          @touchend="handleTouchEnd(trip.id)"
        >
          <div class="trip-card" :style="{ transform: `translateX(${getSwipeOffset(trip.id)}px)` }">
            <!-- 封面大图 -->
            <div class="card-cover" @click="openTrip(trip)">
              <div class="cover-placeholder" :class="getStatusClass(trip)">
                <img v-if="trip.coverImage" :src="trip.coverImage" alt="" class="cover-img" />
                <template v-else>
                  <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1" opacity="0.3">
                    <path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/>
                  </svg>
                  <span class="cover-date">{{ formatCoverDate(trip.startDate) }}</span>
                </template>
              </div>
              <!-- 状态标签 -->
              <div class="status-badge" :class="getStatusClass(trip)">
                {{ getStatusLabel(trip) }}
              </div>
            </div>

            <!-- 信息区 -->
            <div class="card-info" @click="openTrip(trip)">
              <h3 class="trip-title">{{ trip.title || '未命名行程' }}</h3>

              <div class="trip-meta">
                <span class="meta-item">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <rect x="3" y="4" width="18" height="18" rx="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/>
                  </svg>
                  {{ formatDateRange(trip.startDate, trip.days) }}
                </span>
                <span class="meta-divider">·</span>
                <span class="meta-item">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/>
                  </svg>
                  {{ trip.days }}天
                </span>
              </div>

              <div class="trip-details">
                <span class="detail-item" v-if="trip.budgetTotal">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <line x1="12" y1="1" x2="12" y2="23"/><path d="M17 5H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6"/>
                  </svg>
                  ¥{{ trip.budgetTotal?.toLocaleString() }}
                </span>
                <span class="detail-item">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/>
                  </svg>
                  {{ trip.peopleCount || 2 }}人
                </span>
              </div>

              <!-- 进度条 -->
              <div class="trip-progress" v-if="getStatusClass(trip) === 'ongoing'">
                <div class="progress-bar">
                  <div class="progress-fill" :style="{ width: getProgress(trip) + '%' }"></div>
                </div>
                <span class="progress-text">行程进度 {{ getProgress(trip) }}%</span>
              </div>

              <!-- 操作按钮 -->
              <div class="card-actions">
                <button v-if="isGuest" class="action-btn" @click.stop="openTrip(trip)">查看详情</button>
                <template v-if="!isGuest">
                <button class="action-btn edit" @click.stop="editTrip(trip)">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
                  </svg>
                  编辑
                </button>
                <button class="action-btn share" @click.stop="shareTrip(trip)">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/><line x1="8.59" y1="13.51" x2="15.42" y2="17.49"/><line x1="15.41" y1="6.51" x2="8.59" y2="10.49"/>
                  </svg>
                  分享
                </button>
                <button v-if="trip.status !== 'PUBLISHED'" class="action-btn publish" @click.stop="publishTripAction(trip)">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <circle cx="18" cy="5" r="3"/><line x1="10" y1="13" x2="16" y2="7"/><path d="M3 17v3a1 1 0 0 0 1 1h16a1 1 0 0 0 1-1v-3"/>
                  </svg>
                  发布
                </button>
                <button class="action-btn copy" @click.stop="copyTrip(trip)">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <rect x="9" y="9" width="13" height="13" rx="2" ry="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/>
                  </svg>
                  复制
                </button>
                <button class="action-btn delete" @click.stop="confirmDelete(trip)">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
                  </svg>
                  删除
                </button>
                </template>
              </div>
            </div>
          </div>

          <!-- 左滑删除按钮 -->
          <div class="swipe-delete" v-if="!isGuest && getSwipeOffset(trip.id) < -50">
            <button @click.stop="confirmDelete(trip)">
              <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="white" stroke-width="2" stroke-linecap="round">
                <polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
              </svg>
            </button>
          </div>
        </div>
      </TransitionGroup>
    </div>

    <!-- ═══ 空状态 ═══ -->
    <div v-if="!loading && filteredTrips.length === 0" class="empty-state">
      <div class="empty-illustration">
        <svg width="120" height="120" viewBox="0 0 120 120" fill="none">
          <circle cx="60" cy="60" r="50" stroke="#E8E4DF" stroke-width="2" stroke-dasharray="8 4"/>
          <path d="M60 30L40 50l20 20 20-20L60 30z" stroke="#D4856A" stroke-width="2" fill="none"/>
          <path d="M50 50h20M60 40v20" stroke="#D4856A" stroke-width="2" stroke-linecap="round"/>
          <circle cx="40" cy="80" r="4" fill="#E8E4DF"/>
          <circle cx="80" cy="80" r="4" fill="#E8E4DF"/>
          <circle cx="60" cy="90" r="3" fill="#E8E4DF"/>
        </svg>
      </div>
      <h3 class="empty-title">{{ isGuest ? '暂无公开行程' : (activeTab === 'all' ? '还没有行程' : '没有符合条件的行程') }}</h3>
      <p class="empty-desc">{{ isGuest ? '登录后可创建并分享自己的行程' : (activeTab === 'all' ? '开始规划你的下一段旅程吧' : '试试切换其他状态查看') }}</p>

      <div v-if="isGuest" class="empty-actions">
        <button class="empty-btn ai" @click="router.push({ path: '/login', query: { redirect: '/trips' } })">去登录</button>
      </div>
      <div v-else class="empty-actions">
        <button class="empty-btn ai" @click="showGenerateDialog = true">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/>
          </svg>
          AI 生成行程
        </button>
        <button class="empty-btn manual" @click="router.push('/trips/create')">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/>
          </svg>
          手动创建
        </button>
      </div>

      <!-- 热门目的地 -->
      <div class="hot-destinations" v-if="activeTab === 'all'">
        <h4>热门目的地</h4>
        <div class="dest-tags">
          <span class="dest-tag" v-for="dest in hotDestinations" :key="dest" @click="quickCreate(dest)">
            {{ dest }}
          </span>
        </div>
      </div>
    </div>

    <!-- ═══ 新建行程 ActionSheet ═══ -->
    <Teleport to="body">
      <Transition name="actionsheet">
        <div class="action-sheet-mask" v-if="showActionSheet" @click.self="showActionSheet = false">
          <div class="action-sheet">
            <div class="sheet-handle"></div>
            <h3 class="sheet-title">新建行程</h3>
            <div class="sheet-options">
              <button class="sheet-option ai" @click="showActionSheet = false; showGenerateDialog = true">
                <div class="option-icon">
                  <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/>
                  </svg>
                </div>
                <div class="option-text">
                  <span class="option-title">AI 生成行程</span>
                  <span class="option-desc">智能规划，一键生成完美行程</span>
                </div>
                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                  <polyline points="9 18 15 12 9 6"/>
                </svg>
              </button>
              <button class="sheet-option manual" @click="showActionSheet = false; router.push('/trips/create')">
                <div class="option-icon">
                  <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
                  </svg>
                </div>
                <div class="option-text">
                  <span class="option-title">手动创建</span>
                  <span class="option-desc">自由规划，打造专属行程</span>
                </div>
                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                  <polyline points="9 18 15 12 9 6"/>
                </svg>
              </button>
            </div>
            <button class="sheet-cancel" @click="showActionSheet = false">取消</button>
          </div>
        </div>
      </Transition>
    </Teleport>

    <!-- ═══ 删除确认弹窗 ═══ -->
    <Teleport to="body">
      <Transition name="modal">
        <div class="modal-mask" v-if="showDeleteConfirm" @click.self="showDeleteConfirm = false">
          <div class="modal-content delete-modal">
            <div class="modal-icon delete">
              <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
              </svg>
            </div>
            <h3>确认删除</h3>
            <p>删除后将无法恢复，确定要删除「{{ tripToDelete?.title || '未命名行程' }}」吗？</p>
            <div class="modal-actions">
              <button class="btn-cancel" @click="showDeleteConfirm = false">取消</button>
              <button class="btn-delete" @click="handleDelete">确认删除</button>
            </div>
          </div>
        </div>
      </Transition>
    </Teleport>

    <!-- ═══ AI 生成行程弹窗 ═══ -->
    <Teleport to="body">
      <Transition name="modal">
        <div class="modal-mask" v-if="showGenerateDialog" @click.self="showGenerateDialog = false">
          <div class="modal-content">
            <div class="modal-header">
              <div class="modal-icon">
                <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                  <path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/>
                </svg>
              </div>
              <div>
                <h3>AI 生成行程</h3>
                <p>告诉小理你的旅行偏好</p>
              </div>
              <button class="modal-close" @click="showGenerateDialog = false">
                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                  <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
                </svg>
              </button>
            </div>

            <div class="modal-body">
              <div class="form-grid">
                <div class="form-group">
                  <label>出发日期</label>
                  <input
                    type="date"
                    v-model="generateForm.startDate"
                    :min="today"
                    class="date-input"
                  />
                </div>
                <div class="form-group">
                  <label>旅行天数</label>
                  <div class="number-input">
                    <button @click="generateForm.days = Math.max(1, generateForm.days - 1)">−</button>
                    <span>{{ generateForm.days }}</span>
                    <button @click="generateForm.days = Math.min(30, generateForm.days + 1)">+</button>
                  </div>
                </div>
                <div class="form-group">
                  <label>总预算（元）</label>
                  <div class="number-input">
                    <button @click="generateForm.totalBudget = Math.max(0, generateForm.totalBudget - 500)">−</button>
                    <span>{{ generateForm.totalBudget.toLocaleString() }}</span>
                    <button @click="generateForm.totalBudget += 500">+</button>
                  </div>
                </div>
                <div class="form-group">
                  <label>出行人数</label>
                  <div class="number-input">
                    <button @click="generateForm.peopleCount = Math.max(1, generateForm.peopleCount - 1)">−</button>
                    <span>{{ generateForm.peopleCount }}</span>
                    <button @click="generateForm.peopleCount = Math.min(20, generateForm.peopleCount + 1)">+</button>
                  </div>
                </div>
              </div>

              <div class="form-group">
                <label>行程风格</label>
                <div class="style-cards">
                  <div
                    class="style-card"
                    :class="{ active: generateForm.style === 'compact' }"
                    @click="generateForm.style = 'compact'"
                  >
                    <span class="style-icon">⚡</span>
                    <span class="style-name">紧凑版</span>
                    <span class="style-desc">景点丰富，节奏紧凑</span>
                  </div>
                  <div
                    class="style-card"
                    :class="{ active: generateForm.style === 'relaxed' }"
                    @click="generateForm.style = 'relaxed'"
                  >
                    <span class="style-icon">🌿</span>
                    <span class="style-name">悠闲版</span>
                    <span class="style-desc">精选景点，留白放松</span>
                  </div>
                </div>
              </div>

              <div class="form-group">
                <label>旅行偏好（可多选）</label>
                <div class="preference-chips">
                  <button
                    v-for="tag in PREFERENCE_OPTIONS"
                    :key="tag"
                    type="button"
                    class="preference-chip"
                    :class="{ active: selectedPreferences.includes(tag) }"
                    @click="togglePreference(tag)"
                  >{{ tag }}</button>
                </div>
              </div>

              <div v-if="showPreferenceConfirm" class="preference-confirm">
                <div class="confirm-title">小理确认一下你的需求</div>
                <p>{{ preferenceSummary() }}</p>
                <div class="confirm-actions">
                  <button class="confirm-edit" @click="showPreferenceConfirm = false; preferenceConfirmed = false">修改</button>
                  <button class="confirm-ok" @click="preferenceConfirmed = true; showPreferenceConfirm = false; doGenerate()">就按这个生成</button>
                </div>
              </div>

              <div class="form-group">
                <label>偏好描述</label>
                <textarea
                  v-model="generateForm.preferences"
                  rows="3"
                  placeholder="例如：喜欢自然风光，不要太累，想体验当地美食..."
                />
              </div>
            </div>

            <div class="modal-footer">
              <button class="btn-cancel" @click="showGenerateDialog = false">取消</button>
              <button class="btn-submit" :disabled="generating" @click="handleGenerate">
                <span v-if="!generating">
                  <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <path d="M12 2L2 7l10 5 10-5-10-5z"/>
                  </svg>
                  开始生成
                </span>
                <span v-else class="btn-loading">
                  <span class="spinner" />
                  生成中...
                </span>
              </button>
            </div>
          </div>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  getTrips, getPublishedTrips, generateTrip,
  deleteTrip as apiDeleteTrip, publishTrip as apiPublishTrip, copyTrip as apiCopyTrip
} from '@tourist/api/trip'
import { getProfile, updatePreferences } from '@tourist/api/user'
import { useI18n } from 'vue-i18n'

import { useUserStore } from '../stores/user'
import { PREFERENCE_OPTIONS, parsePreferenceString, serializePreferences } from '../utils/preferences'
import { ElMessage } from 'element-plus'
const { t } = useI18n()

const router = useRouter()
const userStore = useUserStore()
// 游客只读模式：只看公开行程，不加载任何个人数据
const isGuest = computed(() => !userStore.isLoggedIn)
const trips = ref([])
const loading = ref(false)
const generating = ref(false)
const showGenerateDialog = ref(false)
const showActionSheet = ref(false)
const showMoreMenu = ref(false)
const showDeleteConfirm = ref(false)
const tripToDelete = ref(null)

// 状态分类Tab
const activeTab = ref('all')
const tabs = [
  { label: '全部', value: 'all' },
  { label: '待出发', value: 'upcoming' },
  { label: '进行中', value: 'ongoing' },
  { label: '已结束', value: 'ended' }
]

// 排序选项
const currentSort = ref('startDate')
const sortOrder = ref('asc')
const sortOptions = [
  { label: '按出发时间', value: 'startDate' },
  { label: '按创建时间', value: 'createdAt' },
  { label: '按目的地', value: 'destination' }
]

// 热门目的地
const hotDestinations = ['北京', '上海', '成都', '杭州', '西安', '重庆', '三亚', '丽江']

// 左滑删除相关
const touchStartX = ref(0)
const touchCurrentX = ref(0)
const swipingTripId = ref(null)
const swipeOffsets = reactive({})

const generateForm = reactive({
  days: 3,
  totalBudget: 3000,
  peopleCount: 2,
  startDate: '',
  preferences: '',
  style: 'compact'
})

// 需求澄清：可多选的旅行偏好标签（与 Profile 偏好编辑共用同一份标签库）
const selectedPreferences = ref([])
const preferenceConfirmed = ref(false)
const showPreferenceConfirm = ref(false)

function togglePreference(tag) {
  const idx = selectedPreferences.value.indexOf(tag)
  if (idx >= 0) selectedPreferences.value.splice(idx, 1)
  else selectedPreferences.value.push(tag)
}

function resetGenerateState() {
  selectedPreferences.value = []
  preferenceConfirmed.value = false
  showPreferenceConfirm.value = false
  generateForm.preferences = ''
}

// 打开弹窗时从画像回填偏好（优先读服务端，失败则用本地缓存兜底）
async function loadPreferencesFromProfile() {
  let value = userStore.userInfo?.preferences || ''
  if (userStore.isLoggedIn) {
    try {
      const res = await getProfile()
      value = res.data?.preferences || ''
    } catch {
      // 使用本地缓存兜底
    }
  }
  const { tags, note } = parsePreferenceString(value)
  selectedPreferences.value = tags
  return note
}

const quickDestination = ref('')
watch(showGenerateDialog, async (open) => {
  if (!open) return
  resetGenerateState()
  const profileNote = await loadPreferencesFromProfile()
  const quickText = quickDestination.value ? `我想去${quickDestination.value}旅游` : ''
  quickDestination.value = ''
  generateForm.preferences = [quickText, profileNote].filter(Boolean).join('，')
})

function preferenceSummary() {
  const parts = [
    `${generateForm.days}天`,
    `${generateForm.peopleCount}人`,
    `预算¥${generateForm.totalBudget.toLocaleString()}`,
    generateForm.style === 'compact' ? '紧凑节奏' : '悠闲节奏'
  ]
  if (selectedPreferences.value.length) parts.push(selectedPreferences.value.join('、'))
  if (generateForm.preferences.trim()) parts.push(generateForm.preferences.trim())
  return parts.join(' · ')
}

// 今天日期（用于日期选择器最小值）
const today = new Date().toISOString().split('T')[0]

// 计算行程状态
function getStatusClass(trip) {
  if (!trip.startDate) return 'upcoming'
  const startDate = new Date(trip.startDate)
  const endDate = new Date(startDate)
  endDate.setDate(endDate.getDate() + (trip.days || 1))
  const now = new Date()
  
  if (now < startDate) return 'upcoming'
  if (now >= startDate && now < endDate) return 'ongoing'
  return 'ended'
}

function getStatusLabel(trip) {
  const status = getStatusClass(trip)
  const labels = {
    upcoming: '待出发',
    ongoing: '进行中',
    ended: '已结束'
  }
  return labels[status] || '待出发'
}

// Tab数量统计
function getTabCount(tabValue) {
  if (tabValue === 'all') return trips.value.length
  return trips.value.filter(trip => getStatusClass(trip) === tabValue).length
}

// 过滤和排序后的行程列表
const filteredTrips = computed(() => {
  let result = [...trips.value]
  
  // 按状态过滤
  if (activeTab.value !== 'all') {
    result = result.filter(trip => getStatusClass(trip) === activeTab.value)
  }
  
  // 排序
  result.sort((a, b) => {
    let valueA, valueB
    
    switch (currentSort.value) {
      case 'startDate':
        valueA = a.startDate ? new Date(a.startDate).getTime() : Infinity
        valueB = b.startDate ? new Date(b.startDate).getTime() : Infinity
        break
      case 'createdAt':
        valueA = a.createdAt ? new Date(a.createdAt).getTime() : 0
        valueB = b.createdAt ? new Date(b.createdAt).getTime() : 0
        return sortOrder.value === 'asc' ? valueB - valueA : valueA - valueB
      case 'destination':
        valueA = a.title || ''
        valueB = b.title || ''
        return sortOrder.value === 'asc' ? valueA.localeCompare(valueB) : valueB.localeCompare(valueA)
      default:
        return 0
    }
    
    return sortOrder.value === 'asc' ? valueA - valueB : valueB - valueA
  })
  
  return result
})

// 日期格式化
function formatCoverDate(dateStr) {
  if (!dateStr) return '待定'
  const d = new Date(dateStr)
  const month = d.getMonth() + 1
  const day = d.getDate()
  return `${month}月${day}日`
}

function formatDateRange(startDate, days) {
  if (!startDate) return '日期待定'
  const start = new Date(startDate)
  const end = new Date(start)
  end.setDate(end.getDate() + (days || 1) - 1)
  
  const startMonth = start.getMonth() + 1
  const startDay = start.getDate()
  const endMonth = end.getMonth() + 1
  const endDay = end.getDate()
  
  if (startMonth === endMonth) {
    return `${startMonth}月${startDay}日 - ${endDay}日`
  }
  return `${startMonth}月${startDay}日 - ${endMonth}月${endDay}日`
}

// 进度计算
function getProgress(trip) {
  if (!trip.startDate) return 0
  const startDate = new Date(trip.startDate)
  const endDate = new Date(startDate)
  endDate.setDate(endDate.getDate() + (trip.days || 1))
  const now = new Date()
  
  if (now < startDate) return 0
  if (now >= endDate) return 100
  
  const totalDuration = endDate.getTime() - startDate.getTime()
  const elapsed = now.getTime() - startDate.getTime()
  return Math.round((elapsed / totalDuration) * 100)
}

// Tab切换
function switchTab(tabValue) {
  activeTab.value = tabValue
}

// 排序菜单切换
function toggleSortMenu() {
  showMoreMenu.value = false
  const currentIndex = sortOptions.findIndex(opt => opt.value === currentSort.value)
  const nextIndex = (currentIndex + 1) % sortOptions.length
  currentSort.value = sortOptions[nextIndex].value
}

// 刷新列表
async function refreshList() {
  showMoreMenu.value = false
  loading.value = true
  try {
    const res = await getTrips()
    trips.value = res.data || []
    ElMessage.success('刷新成功')
  } catch (e) {
    ElMessage.error('刷新失败')
  } finally {
    loading.value = false
  }
}

// 左滑删除
function handleTouchStart(event, tripId) {
  touchStartX.value = event.touches[0].clientX
  touchCurrentX.value = event.touches[0].clientX
  swipingTripId.value = tripId
}

function handleTouchMove(event, tripId) {
  if (swipingTripId.value !== tripId) return
  touchCurrentX.value = event.touches[0].clientX
  const diff = touchCurrentX.value - touchStartX.value
  swipeOffsets[tripId] = Math.min(0, Math.max(-100, diff))
}

function handleTouchEnd(tripId) {
  if (swipeOffsets[tripId] < -50) {
    swipeOffsets[tripId] = -80
  } else {
    swipeOffsets[tripId] = 0
  }
  swipingTripId.value = null
}

function getSwipeOffset(tripId) {
  return swipeOffsets[tripId] || 0
}

// 编辑行程
function editTrip(trip) {
  router.push(`/trips/${trip.id}`)
}

// 分享行程：已发布行程给公开链接，未发布则提示先发布
function shareTrip(trip) {
  if (trip.status !== 'PUBLISHED') {
    ElMessage.warning('发布后即可生成匿名可访问的分享链接')
    return
  }
  const url = window.location.origin + `/trips/share/${trip.id}`
  if (navigator.share) {
    navigator.share({ title: trip.title || '我的行程', text: `来看看我的${trip.days}天旅行计划！`, url })
  } else {
    navigator.clipboard.writeText(url)
    ElMessage.success('公开链接已复制到剪贴板')
  }
}

// 发布行程到分享广场
async function publishTripAction(trip) {
  try {
    const res = await apiPublishTrip(trip.id)
    const idx = trips.value.findIndex(t => t.id === trip.id)
    if (idx >= 0) trips.value[idx] = res.data
    ElMessage.success('行程已发布，可在分享广场匿名查看')
  } catch (e) {
    // 拦截器已提示
  }
}

// 复制行程：调用后端生成新记录（替换原前端 TODO）
async function copyTrip(trip) {
  try {
    const res = await apiCopyTrip(trip.id)
    trips.value.unshift(res.data)
    ElMessage.success('已复制到我的行程')
  } catch (e) {
    ElMessage.error('复制失败')
  }
}

// 确认删除
function confirmDelete(trip) {
  tripToDelete.value = trip
  showDeleteConfirm.value = true
  swipeOffsets[trip.id] = 0
}

// 执行删除
async function handleDelete() {
  if (!tripToDelete.value) return
  
  try {
    await apiDeleteTrip(tripToDelete.value.id)
    trips.value = trips.value.filter(t => t.id !== tripToDelete.value.id)
    ElMessage.success('行程已删除')
    showDeleteConfirm.value = false
    tripToDelete.value = null
  } catch (e) {
    ElMessage.error('删除失败')
  }
}

// 快速创建（热门目的地）
function quickCreate(destination) {
  quickDestination.value = destination
  showGenerateDialog.value = true
}

// 游客不进入个人行程详情（该接口有归属校验），改走公开分享页
function openTrip(trip) {
  router.push(isGuest.value ? `/trips/share/${trip.id}` : `/trips/${trip.id}`)
}

onMounted(async () => {
  loading.value = true
  try {
    if (isGuest.value) {
      // 只读模式：仅公开行程，个人行程接口不发起请求
      const res = await getPublishedTrips({ pageNum: 1, pageSize: 100 })
      const data = res.data || {}
      trips.value = Array.isArray(data) ? data : (data.rows || data.list || [])
    } else {
      const res = await getTrips()
      trips.value = res.data || []
    }
  } catch (e) {
    // 忽略
  } finally {
    loading.value = false
  }
})

async function handleGenerate() {
  // 第一步：需求澄清。先复述偏好让用户确认，避免 AI 误解意图
  if (!preferenceConfirmed.value) {
    showPreferenceConfirm.value = true
    return
  }
  await doGenerate()
}

async function doGenerate() {
  generating.value = true
  try {
    // 把确认过的偏好标签写回画像，下次打开行程弹窗自动回填
    if (userStore.isLoggedIn) {
      try {
        const preferences = serializePreferences(selectedPreferences.value, generateForm.preferences)
        const res = await updatePreferences(preferences)
        const stored = res.data?.preferences || preferences
        userStore.userInfo = { ...userStore.userInfo, preferences: stored }
        localStorage.setItem('web.userInfo', JSON.stringify(userStore.userInfo))
      } catch {
        // 画像写入失败不阻断行程生成
      }
    }

    // 把选中的标签并入偏好描述，作为 AI 生成的显式约束（不改写表单，避免重复拼接）
    const tagText = selectedPreferences.value.join('，')
    const preferenceText = [tagText, generateForm.preferences.trim()].filter(Boolean).join('，')
    const res = await generateTrip({ ...generateForm, preferences: preferenceText })
    ElMessage.success('行程生成成功')
    showGenerateDialog.value = false
    if (res.data?.id) {
      router.push(`/trips/${res.data.id}`)
    } else {
      const listRes = await getTrips()
      trips.value = listRes.data || []
    }
  } catch (e) {
    // 拦截器已弹出错误提示
  } finally {
    generating.value = false
  }
}
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Fraunces:ital,opsz,wght@0,9..144,300;0,9..144,500;0,9..144,700;1,9..144,400&family=DM+Sans:wght@300;400;500;600&family=Noto+Serif+SC:wght@400;600;700&display=swap');

/* ═══════════════════════════════════════════════════ */
/* 变量 */
/* ═══════════════════════════════════════════════════ */
.trip-page {
  --c-bg: #F7F5F2;
  --c-surface: #FFFFFF;
  --c-text: #1A1614;
  --c-text2: #5A5550;
  --c-text3: #9A9590;
  --c-accent: #D4856A;
  --c-accent2: #E8A87C;
  --c-green: #5A8F6A;
  --c-blue: #4A90D9;
  --c-border: rgba(13, 11, 9, 0.06);

  --font-display: 'Fraunces', 'Noto Serif SC', Georgia, serif;
  --font-body: 'DM Sans', 'Noto Serif SC', -apple-system, sans-serif;

  --radius: 18px;
  --radius-sm: 12px;
  --radius-pill: 100px;
  
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px 80px;
}

/* ═══════════════════════════════════════════════════ */
.guest-banner {
  display: flex; align-items: center; gap: 16px; flex-wrap: wrap;
  padding: 14px 18px; margin-bottom: 20px; border-radius: 14px;
  background: linear-gradient(135deg, #eef7f4, #f7fbf9);
  border: 1px solid rgba(42,157,143,.25); color: #2A9D8F; font-size: 13px; line-height: 1.6;
}
.guest-banner span { flex: 1; min-width: 260px; }
.guest-banner button {
  border: none; border-radius: 999px; padding: 8px 18px; cursor: pointer;
  background: #2A9D8F; color: #fff; font-size: 13px;
}

/* 顶部导航 */
/* ═══════════════════════════════════════════════════ */
.page-nav {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 0;
  margin-bottom: 24px;
  /* 不使用 sticky 吸顶：避免与 Layout 公共导航栏（sticky top:0, z-index:100）重叠遮挡 */
  background: var(--c-bg);
}

.nav-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.back-btn {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  border: none;
  background: var(--c-surface);
  color: var(--c-text);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}

.back-btn:hover {
  background: var(--c-text);
  color: white;
}

.nav-title {
  font-family: var(--font-display);
  font-size: 28px;
  font-weight: 500;
  color: var(--c-text);
}

.nav-right {
  display: flex;
  align-items: center;
  gap: 12px;
  position: relative;
}

.create-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: #fff;
  background: var(--c-accent);
  border: none;
  padding: 10px 20px;
  border-radius: var(--radius-pill);
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.create-btn:hover {
  background: #c47a60;
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(212, 133, 106, 0.3);
}

.share-square-btn {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-accent);
  background: #fff;
  border: 1px solid rgba(212,133,106,.4);
  padding: 9px 16px;
  border-radius: var(--radius-pill);
  cursor: pointer;
}
.share-square-btn:hover { background: rgba(212,133,106,.08); }

.more-btn {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  border: none;
  background: var(--c-surface);
  color: var(--c-text2);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
}

.more-btn:hover {
  background: var(--c-text);
  color: white;
}

/* 更多菜单 */
.more-menu {
  position: absolute;
  top: 100%;
  right: 0;
  margin-top: 8px;
  background: var(--c-surface);
  border-radius: var(--radius-sm);
  box-shadow: 0 8px 32px rgba(0,0,0,0.12);
  overflow: hidden;
  min-width: 160px;
  z-index: 10;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text);
  cursor: pointer;
  transition: background 0.2s;
}

.menu-item:hover {
  background: rgba(0,0,0,0.04);
}

/* ═══════════════════════════════════════════════════ */
/* 状态分类Tab */
/* ═══════════════════════════════════════════════════ */
.status-tabs {
  display: flex;
  gap: 8px;
  margin-bottom: 20px;
  padding: 4px;
  background: var(--c-surface);
  border-radius: var(--radius-sm);
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
}

.tab-item {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 12px 16px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 500;
  color: var(--c-text3);
  position: relative;
}

.tab-item:hover {
  color: var(--c-text);
  background: rgba(0,0,0,0.02);
}

.tab-item.active {
  color: var(--c-text);
  background: var(--c-accent);
  color: white;
}

.tab-count {
  font-size: 12px;
  font-weight: 600;
  padding: 2px 6px;
  border-radius: 10px;
  background: rgba(0,0,0,0.06);
}

.tab-count.active {
  background: rgba(255,255,255,0.3);
  color: white;
}

/* ═══════════════════════════════════════════════════ */
/* 排序切换 */
/* ═══════════════════════════════════════════════════ */
.sort-bar {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
}

.sort-item {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 8px 14px;
  border-radius: var(--radius-pill);
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 500;
  color: var(--c-text3);
  cursor: pointer;
  transition: all 0.2s;
  border: 1.5px solid transparent;
}

.sort-item:hover {
  color: var(--c-text);
  border-color: var(--c-border);
}

.sort-item.active {
  color: var(--c-accent);
  border-color: var(--c-accent);
  background: rgba(212, 133, 106, 0.06);
}

/* ═══════════════════════════════════════════════════ */
/* 行程列表容器 */
/* ═══════════════════════════════════════════════════ */
.trips-container {
  min-height: 400px;
}

.trip-card-wrapper {
  position: relative;
  margin-bottom: 20px;
  overflow: hidden;
  border-radius: var(--radius);
}

/* ═══════════════════════════════════════════════════ */
/* 行程卡片 */
/* ═══════════════════════════════════════════════════ */
.trip-card {
  display: flex;
  background: var(--c-surface);
  border-radius: var(--radius);
  overflow: hidden;
  border: 1px solid var(--c-border);
  transition: all 0.35s cubic-bezier(0.16, 1, 0.3, 1);
  cursor: pointer;
  position: relative;
  z-index: 1;
}

.trip-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 32px rgba(13, 11, 9, 0.08);
  border-color: rgba(212, 133, 106, 0.2);
}

/* 封面大图 */
.card-cover {
  width: 50%;
  min-height: 200px;
  position: relative;
  overflow: hidden;
}

.cover-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  background: linear-gradient(135deg, #f5f0ed 0%, #e8e4df 100%);
}

/* 景点封面图 */
.cover-img {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.4s;
}
.card-cover:hover .cover-img { transform: scale(1.05); }

.cover-placeholder.upcoming {
  background: linear-gradient(135deg, #e8f4fd 0%, #d1e9f8 100%);
}

.cover-placeholder.ongoing {
  background: linear-gradient(135deg, #e8f5e9 0%, #c8e6c9 100%);
}

.cover-placeholder.ended {
  background: linear-gradient(135deg, #f5f5f5 0%, #e0e0e0 100%);
}

.cover-date {
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 500;
  color: var(--c-text2);
}

/* 状态标签 */
.status-badge {
  position: absolute;
  top: 12px;
  right: 12px;
  padding: 6px 12px;
  border-radius: var(--radius-pill);
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  backdrop-filter: blur(10px);
}

.status-badge.upcoming {
  background: rgba(74, 144, 217, 0.9);
  color: white;
}

.status-badge.ongoing {
  background: rgba(90, 143, 106, 0.9);
  color: white;
}

.status-badge.ended {
  background: rgba(0, 0, 0, 0.6);
  color: white;
}

/* 信息区 */
.card-info {
  width: 50%;
  padding: 24px;
  display: flex;
  flex-direction: column;
}

.trip-title {
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 500;
  color: var(--c-text);
  margin-bottom: 12px;
  line-height: 1.35;
}

.trip-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text3);
}

.meta-divider {
  color: var(--c-border);
  font-size: 16px;
}

.trip-details {
  display: flex;
  gap: 16px;
  margin-bottom: 16px;
}

.detail-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text2);
}

/* 进度条 */
.trip-progress {
  margin-bottom: 16px;
}

.progress-bar {
  height: 4px;
  background: rgba(0,0,0,0.06);
  border-radius: 2px;
  overflow: hidden;
  margin-bottom: 6px;
}

.progress-fill {
  height: 100%;
  background: var(--c-green);
  border-radius: 2px;
  transition: width 0.3s;
}

.progress-text {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-green);
}

/* 操作按钮 */
.card-actions {
  display: flex;
  gap: 8px;
  margin-top: auto;
  padding-top: 16px;
  border-top: 1px solid var(--c-border);
}

.action-btn {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 8px 12px;
  border-radius: 8px;
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
  border: none;
  background: transparent;
  color: var(--c-text3);
}

.action-btn:hover {
  background: rgba(0,0,0,0.04);
  color: var(--c-text);
}

.action-btn.delete:hover {
  background: rgba(220, 53, 69, 0.08);
  color: #dc3545;
}

/* 左滑删除按钮 */
.swipe-delete {
  position: absolute;
  right: 0;
  top: 0;
  bottom: 0;
  width: 80px;
  background: #dc3545;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 0;
}

.swipe-delete button {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  border: none;
  background: rgba(255,255,255,0.2);
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background 0.2s;
}

.swipe-delete button:hover {
  background: rgba(255,255,255,0.3);
}

/* 列表动画 */
.trip-list-enter-active {
  transition: all 0.4s cubic-bezier(0.16, 1, 0.3, 1);
}

.trip-list-leave-active {
  transition: all 0.3s ease;
}

.trip-list-enter-from {
  opacity: 0;
  transform: translateY(20px);
}

.trip-list-leave-to {
  opacity: 0;
  transform: translateX(-100%);
}

/* ═══════════════════════════════════════════════════ */
/* 空状态 */
/* ═══════════════════════════════════════════════════ */
.empty-state {
  text-align: center;
  padding: 80px 20px;
}

.empty-illustration {
  margin-bottom: 32px;
  opacity: 0.8;
}

.empty-title {
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 500;
  color: var(--c-text);
  margin-bottom: 8px;
}

.empty-desc {
  font-family: var(--font-body);
  font-size: 15px;
  color: var(--c-text3);
  font-weight: 300;
  margin-bottom: 32px;
}

.empty-actions {
  display: flex;
  gap: 16px;
  justify-content: center;
  margin-bottom: 48px;
}

.empty-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  padding: 14px 28px;
  border-radius: var(--radius-pill);
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.empty-btn.ai {
  color: #fff;
  background: var(--c-accent);
  border: none;
}

.empty-btn.ai:hover {
  background: #c47a60;
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(212, 133, 106, 0.3);
}

.empty-btn.manual {
  color: var(--c-text);
  background: transparent;
  border: 2px solid var(--c-border);
}

.empty-btn.manual:hover {
  border-color: var(--c-text);
  background: var(--c-text);
  color: white;
}

/* 热门目的地 */
.hot-destinations {
  padding-top: 32px;
  border-top: 1px solid var(--c-border);
}

.hot-destinations h4 {
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: var(--c-text3);
  margin-bottom: 16px;
  text-transform: uppercase;
  letter-spacing: 0.1em;
}

.dest-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: center;
}

.dest-tag {
  padding: 8px 18px;
  border-radius: var(--radius-pill);
  background: var(--c-surface);
  border: 1px solid var(--c-border);
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text2);
  cursor: pointer;
  transition: all 0.2s;
}

.dest-tag:hover {
  border-color: var(--c-accent);
  color: var(--c-accent);
  background: rgba(212, 133, 106, 0.06);
}

/* ═══════════════════════════════════════════════════ */
/* ActionSheet */
/* ═══════════════════════════════════════════════════ */
.action-sheet-mask {
  position: fixed;
  inset: 0;
  background: rgba(0,0,0,0.5);
  display: flex;
  align-items: flex-end;
  justify-content: center;
  z-index: 2000;
}

.action-sheet {
  width: 100%;
  max-width: 500px;
  background: var(--c-surface);
  border-radius: var(--radius) var(--radius) 0 0;
  padding: 20px;
  padding-bottom: 40px;
}

.sheet-handle {
  width: 40px;
  height: 4px;
  background: var(--c-border);
  border-radius: 2px;
  margin: 0 auto 20px;
}

.sheet-title {
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 500;
  color: var(--c-text);
  text-align: center;
  margin-bottom: 24px;
}

.sheet-options {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 20px;
}

.sheet-option {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  border-radius: var(--radius-sm);
  border: 1.5px solid var(--c-border);
  background: var(--c-surface);
  cursor: pointer;
  transition: all 0.2s;
  text-align: left;
}

.sheet-option:hover {
  border-color: var(--c-accent);
  background: rgba(212, 133, 106, 0.04);
}

.option-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.sheet-option.ai .option-icon {
  background: rgba(212, 133, 106, 0.1);
  color: var(--c-accent);
}

.sheet-option.manual .option-icon {
  background: rgba(90, 143, 106, 0.1);
  color: var(--c-green);
}

.option-text {
  flex: 1;
}

.option-title {
  display: block;
  font-family: var(--font-body);
  font-size: 16px;
  font-weight: 600;
  color: var(--c-text);
  margin-bottom: 4px;
}

.option-desc {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text3);
}

.sheet-option > svg:last-child {
  color: var(--c-text3);
  flex-shrink: 0;
}

.sheet-cancel {
  width: 100%;
  padding: 14px;
  border-radius: var(--radius-sm);
  border: none;
  background: var(--c-bg);
  font-family: var(--font-body);
  font-size: 16px;
  font-weight: 500;
  color: var(--c-text2);
  cursor: pointer;
  transition: background 0.2s;
}

.sheet-cancel:hover {
  background: rgba(0,0,0,0.06);
}

/* ActionSheet动画 */
.actionsheet-enter-active {
  transition: opacity 0.3s ease;
}
.actionsheet-enter-active .action-sheet {
  transition: transform 0.3s cubic-bezier(0.16, 1, 0.3, 1);
}
.actionsheet-leave-active {
  transition: opacity 0.2s ease;
}
.actionsheet-leave-active .action-sheet {
  transition: transform 0.2s ease;
}
.actionsheet-enter-from {
  opacity: 0;
}
.actionsheet-enter-from .action-sheet {
  transform: translateY(100%);
}
.actionsheet-leave-to {
  opacity: 0;
}
.actionsheet-leave-to .action-sheet {
  transform: translateY(100%);
}

/* ═══════════════════════════════════════════════════ */
/* 删除确认弹窗 */
/* ═══════════════════════════════════════════════════ */
.delete-modal {
  text-align: center;
  padding: 32px;
}

.modal-icon.delete {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  background: rgba(220, 53, 69, 0.1);
  color: #dc3545;
  margin: 0 auto 20px;
}

.delete-modal h3 {
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 500;
  color: var(--c-text);
  margin-bottom: 8px;
}

.delete-modal p {
  font-family: var(--font-body);
  font-size: 15px;
  color: var(--c-text3);
  margin-bottom: 24px;
}

.modal-actions {
  display: flex;
  gap: 12px;
  justify-content: center;
}

.btn-delete {
  padding: 12px 28px;
  border-radius: var(--radius-pill);
  border: none;
  background: #dc3545;
  color: white;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.btn-delete:hover {
  background: #c82333;
}

/* ═══════════════════════════════════════════════════ */
/* 弹窗 */
/* ═══════════════════════════════════════════════════ */
.modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(13, 11, 9, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
}

.modal-content {
  background: #fff;
  border-radius: var(--radius);
  width: 500px;
  max-width: 92vw;
  box-shadow: 0 24px 80px rgba(13, 11, 9, 0.2);
  overflow: hidden;
}

.modal-header {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 28px 28px 0;
}

.modal-icon {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  background: rgba(212, 133, 106, 0.1);
  color: var(--c-accent);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.modal-header h3 {
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 500;
  color: var(--c-text);
}

.modal-header p {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text2);
  margin-top: 2px;
}

.modal-close {
  margin-left: auto;
  background: none;
  border: none;
  color: var(--c-text3);
  cursor: pointer;
  padding: 4px;
  transition: color 0.2s;
}

.modal-close:hover {
  color: var(--c-text);
}

.modal-body {
  padding: 24px 28px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
  margin-bottom: 20px;
}

.form-group label {
  display: block;
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  color: var(--c-text2);
  text-transform: uppercase;
  letter-spacing: 0.08em;
  margin-bottom: 8px;
}

.number-input {
  display: flex;
  align-items: center;
  border: 1.5px solid rgba(13, 11, 9, 0.15);
  border-radius: var(--radius-sm);
  overflow: hidden;
  background: #fff;
}

.number-input button {
  width: 40px;
  height: 40px;
  border: none;
  background: none;
  font-size: 18px;
  color: var(--c-text2);
  cursor: pointer;
  transition: all 0.2s;
}

.number-input button:hover {
  background: rgba(13, 11, 9, 0.04);
  color: var(--c-text);
}

.number-input span {
  flex: 1;
  text-align: center;
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 500;
  color: var(--c-text);
}

.form-group textarea {
  width: 100%;
  border: 1.5px solid rgba(13, 11, 9, 0.15);
  border-radius: var(--radius-sm);
  padding: 14px 16px;
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text);
  background: #fff;
  resize: vertical;
  transition: border-color 0.2s;
  box-sizing: border-box;
}

.form-group textarea:focus {
  outline: none;
  border-color: var(--c-accent);
}

.form-group textarea::placeholder {
  color: var(--c-text3);
}

/* 需求澄清：偏好标签与确认卡 */
.preference-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.preference-chip {
  padding: 7px 14px;
  border: 1px solid var(--c-border2, rgba(13, 11, 9, 0.15));
  border-radius: 100px;
  background: none;
  color: var(--c-text2, #5A5550);
  font-family: var(--font-body);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}

.preference-chip:hover { border-color: var(--c-accent); color: var(--c-accent); }
.preference-chip.active {
  background: var(--c-accent);
  border-color: var(--c-accent);
  color: #fff;
}

.preference-confirm {
  margin: 4px 0 18px;
  padding: 16px 18px;
  border: 1px solid rgba(212, 133, 106, 0.35);
  border-radius: var(--radius-sm);
  background: rgba(212, 133, 106, 0.06);
}

.confirm-title {
  font-family: var(--font-display);
  font-size: 15px;
  font-weight: 600;
  color: var(--c-text);
  margin-bottom: 6px;
}

.preference-confirm p {
  font-family: var(--font-body);
  font-size: 13px;
  line-height: 1.7;
  color: var(--c-text2, #5A5550);
  margin-bottom: 12px;
}

.confirm-actions { display: flex; gap: 10px; justify-content: flex-end; }
.confirm-edit, .confirm-ok {
  padding: 7px 18px;
  border-radius: 8px;
  font-family: var(--font-body);
  font-size: 13px;
  cursor: pointer;
}
.confirm-edit { border: 1px solid var(--c-border2, rgba(13, 11, 9, 0.15)); background: #fff; color: var(--c-text2); }
.confirm-ok { border: none; background: var(--c-accent); color: #fff; }
.confirm-ok:hover { background: var(--c-accent2, #E8A87C); }

.style-cards {
  display: flex;
  gap: 12px;
}

.style-card {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 16px 12px;
  border: 1.5px solid rgba(13, 11, 9, 0.15);
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: all 0.25s cubic-bezier(0.16, 1, 0.3, 1);
  text-align: center;
}

.style-card:hover {
  border-color: rgba(212, 133, 106, 0.3);
  transform: translateY(-2px);
}

.style-card.active {
  border-color: var(--c-accent);
  background: rgba(212, 133, 106, 0.06);
  box-shadow: 0 0 0 3px rgba(212, 133, 106, 0.1);
}

.style-icon {
  font-size: 24px;
}

.style-name {
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: var(--c-text);
}

.style-desc {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
}

.date-input {
  width: 100%;
  border: 1.5px solid rgba(13, 11, 9, 0.15);
  border-radius: var(--radius-sm);
  padding: 10px 14px;
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text);
  background: var(--c-surface);
  transition: border-color 0.2s;
  box-sizing: border-box;
}

.date-input:focus {
  outline: none;
  border-color: var(--c-accent);
}

.modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 0 28px 24px;
}

.btn-cancel {
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 500;
  padding: 10px 22px;
  border-radius: var(--radius-pill);
  border: 1.5px solid var(--c-border);
  background: var(--c-surface);
  color: var(--c-text2);
  cursor: pointer;
  transition: all 0.2s;
}

.btn-cancel:hover {
  background: var(--c-bg);
}

.btn-submit {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  padding: 10px 24px;
  border-radius: var(--radius-pill);
  border: none;
  background: var(--c-accent);
  color: #fff;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.btn-submit:hover:not(:disabled) {
  background: #c47a60;
  transform: translateY(-1px);
}

.btn-submit:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.btn-loading {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.spinner {
  width: 15px;
  height: 15px;
  border: 2px solid rgba(255, 255, 255, 0.25);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

/* 弹窗动效 */
.modal-enter-active {
  transition: opacity 0.3s ease;
}
.modal-enter-active .modal-content {
  transition: transform 0.4s cubic-bezier(0.16, 1, 0.3, 1), opacity 0.3s;
}
.modal-leave-active {
  transition: opacity 0.2s ease;
}
.modal-leave-active .modal-content {
  transition: transform 0.2s ease, opacity 0.2s;
}
.modal-enter-from {
  opacity: 0;
}
.modal-enter-from .modal-content {
  transform: translateY(24px) scale(0.96);
  opacity: 0;
}
.modal-leave-to {
  opacity: 0;
}
.modal-leave-to .modal-content {
  transform: translateY(12px) scale(0.98);
  opacity: 0;
}

/* 菜单动效 */
.menu-enter-active {
  transition: all 0.2s ease-out;
}
.menu-leave-active {
  transition: all 0.15s ease-in;
}
.menu-enter-from,
.menu-leave-to {
  opacity: 0;
  transform: translateY(-8px) scale(0.95);
}

/* ═══════════════════════════════════════════════════ */
/* 响应式 */
/* ═══════════════════════════════════════════════════ */
@media (max-width: 768px) {
  .trip-page {
    padding: 0 16px 80px;
  }

  .page-nav {
    padding: 16px 0;
  }

  .nav-title {
    font-size: 22px;
  }

  .create-btn span {
    display: none;
  }

  .create-btn {
    padding: 10px;
    border-radius: 50%;
  }

  .status-tabs {
    overflow-x: auto;
    -webkit-overflow-scrolling: touch;
  }

  .tab-item {
    white-space: nowrap;
    min-width: 70px;
  }

  .sort-bar {
    overflow-x: auto;
    -webkit-overflow-scrolling: touch;
  }

  .sort-item {
    white-space: nowrap;
  }

  .trip-card {
    flex-direction: column;
  }

  .card-cover {
    width: 100%;
    min-height: 160px;
  }

  .card-info {
    width: 100%;
    padding: 16px;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }

  .empty-actions {
    flex-direction: column;
  }

  .empty-btn {
    width: 100%;
    justify-content: center;
  }

  .dest-tags {
    justify-content: flex-start;
  }
}
</style>
