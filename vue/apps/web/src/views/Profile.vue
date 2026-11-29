<template>
  <div class="profile-page">
    <!-- ═══ 页头 ═══ -->
    <header class="page-head">
      <div class="head-label">
        <span class="label-line"></span>
        <span class="label-text">PROFILE</span>
      </div>
      <h1 class="page-title">{{ t('page.profile') }}</h1>
    </header>

    <!-- ═══ 主体布局：左右两栏 ═══ -->
    <div class="profile-layout" v-loading="loading">
      <!-- 左侧边栏 -->
      <aside class="sidebar">
        <!-- 用户信息卡 -->
        <div class="user-card">
          <div class="user-card-bg"></div>
          <div class="user-card-content">
            <!-- 头像 -->
            <div class="avatar-wrapper" @click="handleChangeAvatar">
              <div class="avatar" :class="memberClass">
                <img v-if="avatarUrl" :src="avatarUrl" alt="用户头像" class="avatar-img" />
                <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                  <circle cx="12" cy="8" r="4"/><path d="M6 21v-2a4 4 0 0 1 4-4h4a4 4 0 0 1 4 4v2"/>
                </svg>
              </div>
              <input ref="avatarInputRef" type="file" accept="image/jpeg,image/png,image/webp"
                     class="avatar-file-input" @change="handleAvatarFile" />
              <div class="avatar-badge">
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="white" stroke-width="2.5">
                  <path d="M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z"/><circle cx="12" cy="13" r="4"/>
                </svg>
              </div>
            </div>

            <!-- 用户名 -->
            <h2 class="user-name">{{ form.username || '旅行者' }}</h2>

            <!-- 标签区 -->
            <div class="user-tags">
              <span class="tag member-level" :style="{ background: (memberLevelInfo?.color || '#6b7280') + '20', color: memberLevelInfo?.color || '#6b7280' }">
                <span class="tag-icon">{{ memberLevelInfo?.icon || '🌱' }}</span> {{ memberLevelInfo?.levelName || '普通会员' }}
              </span>
              <span class="tag traveler">
                <span class="tag-icon">✈️</span> 旅行达人
              </span>
              <span class="tag days">
                <span class="tag-icon">📅</span> 使用{{ useDays }}天
              </span>
              <button
                class="tag checkin-tag"
                :disabled="checkinState.checkedInToday || checking"
                @click="handleQuickCheckin"
              >
                <span class="tag-icon">📌</span>
                {{ checking ? '签到中...' : checkinState.checkedInToday ? `已连签 ${checkinState.streak} 天` : '签到 +10' }}
              </button>
            </div>

            <!-- 会员积分进度 -->
            <div class="member-points-bar" v-if="memberInfo">
              <div class="points-info">
                <span>{{ memberInfo.currentPoints || 0 }} 积分</span>
                <span v-if="memberInfo.nextLevel">{{ memberInfo.nextLevel.minPoints }} 分升级</span>
              </div>
              <div class="points-bar">
                <div class="points-fill" :style="{ width: (memberInfo.progress || 0) + '%', background: memberLevelInfo?.color || '#6b7280' }"></div>
              </div>
              <router-link to="/member-center" class="member-link">查看会员中心 →</router-link>
            </div>

            <!-- 编辑资料按钮 -->
            <button class="edit-btn" @click="showEditModal = true">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
              </svg>
              编辑资料
            </button>
          </div>
        </div>

        <!-- 统计卡片 -->
        <div class="stats-card">
          <div class="stat-item" @click="router.push('/trips')">
            <span class="stat-num">{{ trips.length }}</span>
            <span class="stat-label">行程</span>
          </div>
          <div class="stat-item" @click="router.push('/favorites')">
            <span class="stat-num">{{ favorites.length }}</span>
            <span class="stat-label">收藏</span>
          </div>
          <div class="stat-item" @click="router.push('/ai-chat')">
            <span class="stat-num">{{ sessions.length }}</span>
            <span class="stat-label">会话</span>
          </div>
          <div class="stat-item" @click="router.push('/my-travelogues')">
            <span class="stat-num">{{ travelogues.length }}</span>
            <span class="stat-label">游记</span>
          </div>
        </div>

        <!-- 会员信息卡片（替代VIP升级卡片） -->
        <div class="vip-card" v-if="form.memberLevel === 0">
          <h3>升级会员</h3>
          <ul class="vip-benefits">
            <li>✦ AI 推荐次数无限制</li>
            <li>✦ 专属行程规划</li>
            <li>✦ 优先客服响应</li>
          </ul>
          <router-link to="/member-center" class="vip-btn-link">
            <button class="vip-btn" @click.prevent.stop>查看会员等级</button>
          </router-link>
        </div>
      </aside>

      <!-- 右侧主内容区 -->
      <main class="main-content">
        <!-- 个人信息卡片 -->
        <div class="content-card">
          <div class="card-header">
            <h3 class="card-title">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>
              </svg>
              个人信息
            </h3>
            <button class="card-action" @click="showEditModal = true">
              编辑
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
              </svg>
            </button>
          </div>
          <div class="card-body">
            <div class="info-grid">
              <div class="info-item">
                <span class="info-label">用户名</span>
                <span class="info-value">{{ form.username || '-' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">邮箱</span>
                <span class="info-value">{{ form.email || '未绑定' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">手机号</span>
                <span class="info-value">{{ maskPhone(form.phone) }}</span>
              </div>
            </div>
            <div class="info-item full-width">
              <span class="info-label">旅行偏好</span>
              <div class="pref-tags" v-if="profilePreferences.tags.length || profilePreferences.note">
                <span class="pref-tag" v-for="tag in profilePreferences.tags" :key="tag">{{ tag }}</span>
                <span class="pref-note" v-if="profilePreferences.note">{{ profilePreferences.note }}</span>
              </div>
              <span class="info-value" v-else>未设置</span>
            </div>
          </div>
        </div>

        <!-- 账号安全卡片 -->
        <div class="content-card">
          <div class="card-header">
            <h3 class="card-title">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <rect x="3" y="11" width="18" height="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/>
              </svg>
              账号安全
            </h3>
            <button class="card-action" @click="showPasswordModal = true">
              修改密码
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
              </svg>
            </button>
          </div>
          <div class="card-body">
            <div class="info-grid">
              <div class="info-item">
                <span class="info-label">用户ID</span>
                <span class="info-value">{{ form.id }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">会员等级</span>
                <span class="info-value" :class="memberClass">{{ memberLabel }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">角色</span>
                <span class="info-value">{{ form.role === 'ADMIN' ? '管理员' : '普通用户' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">注册时间</span>
                <span class="info-value">{{ formatDate(form.createdAt) }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 隐私与 AI 透明卡片 -->
        <div class="content-card">
          <div class="card-header">
            <h3 class="card-title">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <rect x="3" y="11" width="18" height="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/>
              </svg>
              {{ t('profile.privacy') }}
            </h3>
            <button class="card-action" @click="savePrivacy">{{ t('profile.saveSettings') }}</button>
          </div>
          <div class="card-body">
            <div class="privacy-row">
              <div>
                <strong>个性化推荐</strong>
                <p>关闭后「猜你喜欢」将回到热门推荐，不再使用你的收藏与画像</p>
              </div>
              <label class="switch">
                <input type="checkbox" v-model="privacyForm.personalizationEnabled" />
                <span class="switch-slider" />
              </label>
            </div>
            <div class="privacy-row">
              <div>
                <strong>AI 会话保留期限</strong>
                <p>超过期限的对话不再展示（可选 1–365 天）</p>
              </div>
              <select v-model.number="privacyForm.aiRetentionDays" class="privacy-select">
                <option :value="7">7 天</option>
                <option :value="30">30 天</option>
                <option :value="90">90 天</option>
                <option :value="180">180 天</option>
                <option :value="365">365 天</option>
              </select>
            </div>
            <div class="privacy-row">
              <div>
                <strong>长辈模式</strong>
                <p>放大字号、提高对比度并简化导航，一键切换</p>
              </div>
              <label class="switch">
                <input type="checkbox" :checked="elderMode" @change="toggleElderMode" />
                <span class="switch-slider" />
              </label>
            </div>
            <p class="privacy-note">AI 生成或辅助的内容会在列表中标注「AI 生成 / AI 辅助」，便于区分。</p>
          </div>
        </div>

        <!-- 最近会话卡片 -->
        <div class="content-card" v-if="sessions.length > 0">
          <div class="card-header">
            <h3 class="card-title">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
              </svg>
              最近会话
            </h3>
            <router-link to="/ai-chat" class="card-action">
              查看全部
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <polyline points="9 18 15 12 9 6"/>
              </svg>
            </router-link>
          </div>
          <div class="card-body">
            <div class="sessions-list">
              <div
                v-for="s in recentSessions"
                :key="s.id"
                class="session-item"
                @click="openSession(s)"
              >
                <div class="session-icon" :class="s.type">
                  <svg v-if="s.type === 'RECOMMEND'" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
                  </svg>
                  <svg v-else width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <polygon points="1 6 1 22 8 18 16 22 23 18 23 2 16 6 8 2 1 6"/>
                  </svg>
                </div>
                <div class="session-content">
                  <h4 class="session-title">{{ s.title || '未命名会话' }}</h4>
                  <div class="session-meta">
                    <span class="session-count">{{ s.messageCount || 0 }} 条消息</span>
                    <span class="session-time">{{ formatSessionTime(s.updatedAt) }}</span>
                  </div>
                </div>
                <svg class="item-arrow" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                  <polyline points="9 18 15 12 9 6"/>
                </svg>
              </div>
            </div>
          </div>
        </div>

        <!-- 我的收藏卡片 -->
        <div class="content-card" v-if="favorites.length > 0">
          <div class="card-header">
            <h3 class="card-title">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
              </svg>
              我的收藏
            </h3>
            <router-link to="/favorites" class="card-action">
              查看全部
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <polyline points="9 18 15 12 9 6"/>
              </svg>
            </router-link>
          </div>
          <div class="card-body">
            <div class="favorites-grid">
              <div
                v-for="fav in recentFavorites"
                :key="fav.id"
                class="fav-card"
                @click="goToFavDetail(fav)"
              >
                <div class="fav-icon">
                  <svg v-if="fav.itemType === 'spot'" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/>
                  </svg>
                  <svg v-else-if="fav.itemType === 'food'" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <path d="M18 8h1a4 4 0 0 1 0 8h-1"/><path d="M2 8h16v9a4 4 0 0 1-4 4H6a4 4 0 0 1-4-4V8z"/><line x1="6" y1="1" x2="6" y2="4"/><line x1="10" y1="1" x2="10" y2="4"/><line x1="14" y1="1" x2="14" y2="4"/>
                  </svg>
                  <svg v-else width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <path d="M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z"/><path d="M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z"/>
                  </svg>
                </div>
                <div class="fav-content">
                  <h4 class="fav-title">{{ fav.itemName || `${getFavTypeLabel(fav.itemType)} #${fav.itemId}` }}</h4>
                  <div class="fav-meta">
                    <span class="fav-type" :class="fav.itemType">{{ getFavTypeLabel(fav.itemType) }}</span>
                    <span class="fav-time">{{ formatDate(fav.createdAt) }}</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </main>
    </div>

    <!-- ═══ 编辑资料弹窗 ═══ -->
    <Teleport to="body">
      <Transition name="modal">
        <div class="modal-mask" v-if="showEditModal" @click.self="showEditModal = false">
          <div class="modal-content">
            <div class="modal-header">
              <h3>编辑资料</h3>
              <button class="modal-close" @click="showEditModal = false">
                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                  <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
                </svg>
              </button>
            </div>
            <div class="modal-body">
              <div class="form-group">
                <label>用户名</label>
                <input v-model="editForm.username" type="text" placeholder="请输入用户名" />
              </div>
              <div class="form-group">
                <label>邮箱</label>
                <input v-model="editForm.email" type="email" placeholder="请输入邮箱" />
              </div>
              <div class="form-group">
                <label>手机号</label>
                <input v-model="editForm.phone" type="tel" placeholder="请输入手机号" />
              </div>
              <div class="form-group">
                <label>旅行偏好（可多选，行程生成时会自动带出）</label>
                <div class="preference-chips">
                  <button
                    v-for="tag in PREFERENCE_OPTIONS"
                    :key="tag"
                    type="button"
                    class="preference-chip"
                    :class="{ active: editForm.preferenceTags.includes(tag) }"
                    @click="togglePreferenceTag(tag)"
                  >{{ tag }}</button>
                </div>
                <textarea
                  v-model="editForm.preferenceNote"
                  rows="2"
                  class="preference-note"
                  placeholder="补充说明（可选），例如：不要太累，想体验当地美食..."
                ></textarea>
              </div>
            </div>
            <div class="modal-footer">
              <button class="btn-cancel" @click="showEditModal = false">取消</button>
              <button class="btn-submit" @click="handleSave" :disabled="saving">
                <span v-if="!saving">保存</span>
                <span v-else>保存中...</span>
              </button>
            </div>
          </div>
        </div>
      </Transition>
    </Teleport>

    <!-- ═══ 修改密码弹窗 ═══ -->
    <Teleport to="body">
      <Transition name="modal">
        <div class="modal-mask" v-if="showPasswordModal" @click.self="showPasswordModal = false">
          <div class="modal-content">
            <div class="modal-header">
              <h3>修改密码</h3>
              <button class="modal-close" @click="showPasswordModal = false">
                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                  <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
                </svg>
              </button>
            </div>
            <div class="modal-body">
              <div class="form-group">
                <label>当前密码</label>
                <input v-model="pwdForm.oldPassword" type="password" placeholder="请输入当前密码" />
              </div>
              <div class="form-group">
                <label>新密码</label>
                <input v-model="pwdForm.newPassword" type="password" placeholder="请输入新密码（至少 6 位）" />
              </div>
              <div class="form-group">
                <label>确认新密码</label>
                <input v-model="pwdForm.confirmPassword" type="password" placeholder="请再次输入新密码" />
              </div>
            </div>
            <div class="modal-footer">
              <button class="btn-cancel" @click="showPasswordModal = false">取消</button>
              <button class="btn-submit" @click="handleChangePassword" :disabled="changingPwd">
                <span v-if="!changingPwd">确认修改</span>
                <span v-else>提交中...</span>
              </button>
            </div>
          </div>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getProfile, updateProfile, getCheckinStatus, checkin as apiCheckin } from '@tourist/api/user'
import { uploadImage } from '@tourist/api/upload'
import { getMemberInfo, getMemberLevels } from '@tourist/api/member'
import { getSessions } from '@tourist/api/session'
import { getFavorites, removeFavorite, removeFavoriteItem } from '@tourist/api/favorite'
import { getTrips, deleteTrip } from '@tourist/api/trip'
import { getMyTravelogues } from '@tourist/api/travelogue'
import { useUserStore } from '../stores/user'
import { PREFERENCE_OPTIONS, parsePreferenceString, serializePreferences } from '../utils/preferences'
import { elderMode, toggleElderMode } from '../utils/theme'
import { useI18n } from 'vue-i18n'

import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@tourist/api/request'
const { t } = useI18n()

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const saving = ref(false)
const checking = ref(false)
const checkinState = ref({ checkedInToday: false, streak: 0, maxStreak: 0 })
const privacyForm = ref({ personalizationEnabled: true, aiRetentionDays: 30 })
const upgrading = ref(false)
const changingPwd = ref(false)
const showEditModal = ref(false)
const showPasswordModal = ref(false)

// 数据
const sessions = ref([])
const favorites = ref([])
const trips = ref([])
const travelogues = ref([])

// 会员信息
const memberInfo = ref(null)
const memberLevelInfo = ref(null)

// 编辑表单
const editForm = reactive({
  username: '',
  email: '',
  phone: '',
  preferenceTags: [],
  preferenceNote: ''
})

const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const form = reactive({
  id: '',
  username: '',
  role: '',
  memberLevel: 0,
  email: '',
  phone: '',
  preferences: '',
  personalizationEnabled: true,
  aiRetentionDays: 30,
  avatar: '',
  createdAt: ''
})

const avatarInputRef = ref(null)
const avatarUrl = computed(() => form.avatar || userStore.userInfo?.avatar || '')

// 计算属性
const memberClass = computed(() => {
  if (form.memberLevel >= 1) return 'vip'
  return 'free'
})

const memberLabel = computed(() => {
  if (form.memberLevel >= 1) return 'VIP 会员'
  return '免费用户'
})

const profilePreferences = computed(() => parsePreferenceString(form.preferences))

function togglePreferenceTag(tag) {
  const idx = editForm.preferenceTags.indexOf(tag)
  if (idx >= 0) editForm.preferenceTags.splice(idx, 1)
  else editForm.preferenceTags.push(tag)
}

// 使用天数
const useDays = computed(() => {
  if (!form.createdAt) return 0
  const created = new Date(form.createdAt)
  const now = new Date()
  return Math.floor((now - created) / (1000 * 60 * 60 * 24))
})

// 最近3条会话
const recentSessions = computed(() => {
  return sessions.value.slice(0, 3)
})

// 最近3条收藏
const recentFavorites = computed(() => {
  return favorites.value.slice(0, 3)
})

// 工具函数
function formatDate(dateStr) {
  if (!dateStr) return '-'
  const d = new Date(dateStr)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

function maskPhone(phone) {
  if (!phone) return '未绑定'
  if (phone.length < 7) return phone
  return phone.slice(0, 3) + '****' + phone.slice(-4)
}

function formatSessionTime(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const now = new Date()
  const diff = now - d
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  return d.toLocaleDateString()
}

function getFavTypeLabel(itemType) {
  const labels = { spot: '景点', food: '美食', culture: '文化' }
  return labels[itemType] || '景点'
}

async function savePrivacy() {
  saving.value = true
  try {
    const res = await updateProfile({
      personalizationEnabled: privacyForm.value.personalizationEnabled,
      aiRetentionDays: privacyForm.value.aiRetentionDays
    })
    const data = res.data || {}
    form.personalizationEnabled = data.personalizationEnabled
    form.aiRetentionDays = data.aiRetentionDays
    userStore.userInfo = {
      ...userStore.userInfo,
      personalizationEnabled: form.personalizationEnabled,
      aiRetentionDays: form.aiRetentionDays
    }
    localStorage.setItem('web.userInfo', JSON.stringify(userStore.userInfo))
    ElMessage.success('隐私设置已保存')
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

async function loadCheckinStatus() {
  try {
    const res = await getCheckinStatus()
    checkinState.value = res.data || checkinState.value
  } catch (e) {
    // 未登录或接口异常时忽略
  }
}

async function handleQuickCheckin() {
  if (checking.value || checkinState.value.checkedInToday) return
  checking.value = true
  try {
    const res = await apiCheckin()
    const data = res.data || {}
    if (data.alreadyCheckedIn) {
      ElMessage.info('今天已经签到过啦')
      return
    }
    checkinState.value = {
      checkedInToday: true,
      streak: data.streak || 0,
      maxStreak: data.maxStreak || 0
    }
    ElMessage.success(`签到成功，+${data.points || 0} 积分`)
    await loadMemberInfo()
  } catch (e) {
    // 拦截器已提示
  } finally {
    checking.value = false
  }
}

// 生命周期
onMounted(async () => {
  loading.value = true
  try {
    const res = await getProfile()
    Object.assign(form, res.data)
    privacyForm.value = {
      personalizationEnabled: form.personalizationEnabled !== false,
      aiRetentionDays: form.aiRetentionDays || 30
    }
    // 同步编辑表单
    editForm.username = form.username
    editForm.email = form.email
    editForm.phone = form.phone
    const preferences = parsePreferenceString(form.preferences)
    editForm.preferenceTags = preferences.tags
    editForm.preferenceNote = preferences.note
  } catch (e) {
    // 忽略
  } finally {
    loading.value = false
  }
  // 加载数据
  loadSessions()
  loadFavorites()
  loadTrips()
  loadTravelogues()
  loadMemberInfo()
  loadCheckinStatus()
})

// 数据加载
async function loadSessions() {
  try {
    const res = await getSessions({ pageNum: 1, pageSize: 5 })
    sessions.value = res.data?.rows || []
  } catch (e) {
    // 忽略
  }
}

async function loadFavorites() {
  try {
    const res = await getFavorites()
    favorites.value = res.data || []
  } catch (e) {
    // 忽略
  }
}

async function loadTrips() {
  try {
    const res = await getTrips()
    trips.value = res.data || res.rows || []
  } catch (e) {
    // 忽略
  }
}

async function loadTravelogues() {
  try {
    const res = await getMyTravelogues()
    travelogues.value = res.data || res.rows || []
  } catch (e) {
    // 忽略
  }
}

async function loadMemberInfo() {
  try {
    const res = await getMemberInfo()
    memberInfo.value = res.data || null
    if (memberInfo.value?.currentLevel) {
      memberLevelInfo.value = memberInfo.value.currentLevel
    }
  } catch (e) {
    // 忽略
  }
}

// 操作函数
function openSession(session) {
  if (session.type === 'RECOMMEND') {
    router.push({ path: '/ai-chat', query: { sessionId: session.id } })
  } else if (session.type === 'TRIP' && session.tripId) {
    router.push(`/trips/${session.tripId}`)
  }
}

function goToFavDetail(fav) {
  const id = fav.spotId || fav.itemId
  if (!id) return
  if (fav.itemType === 'food') {
    router.push(`/foods/${id}`)
  } else if (fav.itemType === 'culture') {
    router.push(`/cultures/${id}`)
  } else {
    router.push(`/spots/${id}`)
  }
}

function handleChangeAvatar() {
  avatarInputRef.value?.click()
}

async function handleAvatarFile(event) {
  const file = event.target.files?.[0]
  if (!file) return
  if (!/^image\/(jpeg|png|webp)$/.test(file.type)) {
    ElMessage.warning('仅支持 JPG / PNG / WebP 图片')
    event.target.value = ''
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片不能超过 5MB')
    event.target.value = ''
    return
  }
  try {
    const uploaded = await uploadImage(file)
    const url = uploaded.data?.url
    if (!url) throw new Error('上传失败')
    await updateProfile({ avatar: url })
    form.avatar = url
    userStore.userInfo = { ...userStore.userInfo, avatar: url }
    localStorage.setItem('web.userInfo', JSON.stringify(userStore.userInfo))
    ElMessage.success('头像已更新')
  } catch (e) {
    ElMessage.error('头像更新失败，请稍后重试')
  } finally {
    event.target.value = ''
  }
}

async function handleSave() {
  if (!editForm.username) {
    ElMessage.warning('请输入用户名')
    return
  }
  saving.value = true
  try {
    const preferences = serializePreferences(editForm.preferenceTags, editForm.preferenceNote)
    const res = await updateProfile({
      username: editForm.username,
      email: editForm.email,
      phone: editForm.phone,
      preferences
    })
    // 更新本地数据（后端会把偏好文本规范化为 JSON 数组，回显以服务端为准）
    const storedPreferences = res.data?.preferences || preferences
    Object.assign(form, {
      username: editForm.username,
      email: editForm.email,
      phone: editForm.phone,
      preferences: storedPreferences
    })
    userStore.userInfo = {
      ...userStore.userInfo,
      username: editForm.username,
      email: editForm.email,
      phone: editForm.phone,
      preferences: storedPreferences
    }
    localStorage.setItem('web.userInfo', JSON.stringify(userStore.userInfo))
    ElMessage.success('保存成功')
    showEditModal.value = false
  } catch (e) {
    // 忽略
  } finally {
    saving.value = false
  }
}

async function handleUpgrade() {
  upgrading.value = true
  try {
    const res = await request.put('/user/upgrade')
    if (res.code === 200) {
      form.memberLevel = 1
      userStore.userInfo = { ...userStore.userInfo, memberLevel: 1 }
      localStorage.setItem('web.userInfo', JSON.stringify(userStore.userInfo))
      ElMessage.success('恭喜，升级成功！')
    }
  } catch (e) {
    // 忽略
  } finally {
    upgrading.value = false
  }
}

async function handleChangePassword() {
  if (!pwdForm.oldPassword || !pwdForm.newPassword) {
    ElMessage.warning('请填写完整')
    return
  }
  if (pwdForm.newPassword.length < 6) {
    ElMessage.warning('新密码至少 6 位')
    return
  }
  if (pwdForm.newPassword !== pwdForm.confirmPassword) {
    ElMessage.warning('两次输入的密码不一致')
    return
  }
  changingPwd.value = true
  try {
    await request.put('/user/password', {
      oldPassword: pwdForm.oldPassword,
      newPassword: pwdForm.newPassword
    })
    ElMessage.success('密码修改成功')
    pwdForm.oldPassword = ''
    pwdForm.newPassword = ''
    pwdForm.confirmPassword = ''
    showPasswordModal.value = false
  } catch (e) {
    // 忽略
  } finally {
    changingPwd.value = false
  }
}
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=DM+Serif+Display:ital@0;1&family=Crimson+Pro:ital,wght@0,300;0,400;0,600;1,300;1,400&family=Noto+Serif+SC:wght@400;600;700&display=swap');

.profile-page {
  --primary: #C8553D;
  --primary-light: #E87461;
  --accent: #F28F3B;
  --gold: #D4A853;
  --bg-warm: #FAF6F1;
  --text-dark: #1A1614;
  --text-body: #4A4540;
  --text-muted: #8A8580;
  --font-display: 'DM Serif Display', 'Noto Serif SC', Georgia, serif;
  --font-body: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;
  
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px 80px;
}

/* ═══ 页头 ═══ */
.page-head {
  margin-bottom: 32px;
}

.head-label {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.label-line {
  width: 32px;
  height: 2px;
  background: var(--primary);
  border-radius: 1px;
}

.label-text {
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.15em;
  color: var(--primary);
}

.page-title {
  font-family: var(--font-display);
  font-size: clamp(28px, 4vw, 38px);
  color: var(--text-dark);
}

/* ═══ 主体布局：左右两栏 ═══ */
.profile-layout {
  display: grid;
  grid-template-columns: 280px 1fr;
  gap: 24px;
  align-items: start;
}

/* ═══ 左侧边栏 ═══ */
.sidebar {
  position: sticky;
  top: 88px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* ═══ 用户信息卡 ═══ */
.user-card {
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}

.user-card-bg {
  height: 100px;
  background: linear-gradient(135deg, var(--primary), var(--accent));
}

.user-card-content {
  padding: 0 20px 24px;
  text-align: center;
  margin-top: -40px;
}

.avatar-wrapper {
  position: relative;
  display: inline-block;
  cursor: pointer;
}

.avatar {
  width: 120px;
  height: 120px;
  border-radius: 50%;
  border: 4px solid #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  box-shadow: 0 4px 12px rgba(0,0,0,0.15);
}

.avatar.free {
  background: linear-gradient(135deg, #6b7280, #9ca3af);
}

.avatar.vip {
  background: linear-gradient(135deg, var(--gold), var(--accent));
}

.avatar svg {
  width: 48px;
  height: 48px;
}

.avatar-img {
  width: 100%;
  height: 100%;
  border-radius: 50%;
  object-fit: cover;
}

.avatar-file-input {
  display: none;
}

.avatar-badge {
  position: absolute;
  bottom: 4px;
  right: 4px;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: var(--primary);
  border: 3px solid #fff;
  display: flex;
  align-items: center;
  justify-content: center;
}

.user-name {
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 500;
  color: var(--text-dark);
  margin: 16px 0 8px;
}

.user-tags {
  display: flex;
  justify-content: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  border-radius: 100px;
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 500;
}

.tag.vip {
  background: rgba(212, 168, 83, 0.15);
  color: var(--gold);
}

.checkin-tag { border: none; background: rgba(200,85,61,.1); color: var(--primary); cursor: pointer; }
.checkin-tag:hover:not(:disabled) { background: rgba(200,85,61,.18); }
.checkin-tag:disabled { background: rgba(0,0,0,.05); color: #9A9590; cursor: default; }

.privacy-row { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 14px 0; border-bottom: 1px solid rgba(0,0,0,.05); }
.privacy-row:last-of-type { border-bottom: none; }
.privacy-row strong { font-size: 14px; color: var(--text-dark); }
.privacy-row p { margin: 4px 0 0; font-size: 12px; color: #9A9590; }
.switch { position: relative; display: inline-block; width: 44px; height: 24px; flex-shrink: 0; }
.switch input { opacity: 0; width: 0; height: 0; }
.switch-slider { position: absolute; inset: 0; background: #D8D2CB; border-radius: 24px; cursor: pointer; transition: .2s; }
.switch-slider::before { content: ''; position: absolute; width: 18px; height: 18px; left: 3px; bottom: 3px; background: #fff; border-radius: 50%; transition: .2s; }
.switch input:checked + .switch-slider { background: var(--primary); }
.switch input:checked + .switch-slider::before { transform: translateX(20px); }
.privacy-select { padding: 8px 12px; border: 1px solid rgba(0,0,0,.1); border-radius: 8px; background: #fff; font-size: 13px; color: var(--text-dark); cursor: pointer; }
.privacy-note { margin: 10px 0 0; font-size: 12px; color: #9A9590; }

.tag.traveler {
  background: rgba(90, 143, 106, 0.1);
  color: #5A8F6A;
}

.tag.days {
  background: rgba(0,0,0,0.05);
  color: var(--text-muted);
}

.tag-icon {
  font-size: 14px;
}

.edit-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 10px 24px;
  border-radius: 100px;
  border: 1.5px solid rgba(0,0,0,0.1);
  background: transparent;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: var(--text-body);
  cursor: pointer;
  transition: all 0.2s;
}

.edit-btn:hover {
  border-color: var(--primary);
  color: var(--primary);
  background: rgba(200, 85, 61, 0.05);
}

/* ═══ 统计卡片 ═══ */
.stats-card {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  background: #fff;
  border-radius: 12px;
  padding: 16px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 12px 8px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.stat-item:hover {
  background: rgba(0,0,0,0.04);
}

.stat-num {
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 700;
  color: var(--primary);
  line-height: 1;
}

.stat-label {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--text-muted);
}

/* ═══ VIP升级卡片 ═══ */
.vip-card {
  background: linear-gradient(135deg, #1A1614, #2a2520);
  border-radius: 12px;
  padding: 24px;
}

.vip-card h3 {
  font-family: var(--font-display);
  font-size: 18px;
  color: #F5F0EB;
  margin-bottom: 12px;
}

.vip-benefits {
  list-style: none;
  padding: 0;
  margin: 0 0 16px;
}

.vip-benefits li {
  font-family: var(--font-body);
  font-size: 13px;
  color: rgba(255,255,255,0.6);
  padding: 3px 0;
}

.vip-btn {
  width: 100%;
  padding: 12px;
  border-radius: 100px;
  border: none;
  background: linear-gradient(135deg, var(--gold), var(--accent));
  color: var(--text-dark);
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.vip-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(212, 168, 83, 0.35);
}

.vip-btn:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

.vip-btn-link {
  text-decoration: none;
  display: block;
}

/* 会员积分进度 */
.member-points-bar {
  padding: 12px 16px;
  background: rgba(0,0,0,0.02);
  border-radius: 8px;
  margin: 12px 0;
}

.points-info {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--text-muted);
}

.points-bar {
  height: 6px;
  background: rgba(0,0,0,0.08);
  border-radius: 3px;
  overflow: hidden;
  margin-bottom: 8px;
}

.points-fill {
  height: 100%;
  border-radius: 3px;
  transition: width 0.5s ease;
}

.member-link {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--primary);
  text-decoration: none;
  font-weight: 600;
}

.member-link:hover {
  text-decoration: underline;
}

/* 会员等级标签 */
.tag.member-level {
  font-weight: 600;
}

/* ═══ 右侧主内容区 ═══ */
.main-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.content-card {
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
  overflow: hidden;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px 24px 0;
}

.card-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 500;
  color: var(--text-dark);
}

.card-title svg {
  color: var(--primary);
}

.card-action {
  display: flex;
  align-items: center;
  gap: 4px;
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--primary);
  text-decoration: none;
  cursor: pointer;
  background: none;
  border: none;
  transition: opacity 0.2s;
}

.card-action:hover {
  opacity: 0.7;
}

.card-body {
  padding: 20px 24px 24px;
}

/* ═══ 信息网格 ═══ */
.info-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
  margin-bottom: 16px;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.info-item.full-width {
  grid-column: 1 / -1;
}

.info-label {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--text-muted);
}

.info-value {
  font-family: var(--font-body);
  font-size: 15px;
  font-weight: 600;
  color: var(--text-dark);
}

.info-value.vip {
  color: var(--gold);
}

.pref-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.pref-tag {
  padding: 4px 12px;
  border-radius: 100px;
  background: rgba(200, 85, 61, 0.08);
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--primary);
}

.pref-note {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--text-light, #9A9590);
  line-height: 26px;
}

.preference-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.preference-chip {
  padding: 6px 14px;
  border-radius: 100px;
  border: 1.5px solid rgba(0,0,0,0.1);
  background: #fff;
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--text-dark);
  cursor: pointer;
  transition: all 0.2s;
}
.preference-chip:hover { border-color: var(--primary); color: var(--primary); }
.preference-chip.active {
  background: var(--primary);
  border-color: var(--primary);
  color: #fff;
}

.preference-note { min-height: 60px; }

/* ═══ 会话列表 ═══ */
.sessions-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.session-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 16px;
  border-radius: 10px;
  background: rgba(0,0,0,0.02);
  cursor: pointer;
  transition: all 0.2s;
}

.session-item:hover {
  background: rgba(0,0,0,0.04);
}

.session-icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.session-icon.RECOMMEND {
  background: rgba(212, 133, 106, 0.1);
  color: #D4856A;
}

.session-icon.TRIP {
  background: rgba(90, 143, 106, 0.1);
  color: #5A8F6A;
}

.session-content {
  flex: 1;
  min-width: 0;
}

.session-title {
  font-family: var(--font-display);
  font-size: 15px;
  font-weight: 500;
  color: var(--text-dark);
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.session-meta {
  display: flex;
  gap: 12px;
}

.session-count,
.session-time {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--text-muted);
}

.item-arrow {
  color: var(--text-muted);
  flex-shrink: 0;
  opacity: 0;
  transition: opacity 0.2s;
}

.session-item:hover .item-arrow {
  opacity: 1;
}

/* ═══ 收藏网格 ═══ */
.favorites-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.fav-card {
  padding: 16px;
  border-radius: 10px;
  background: rgba(0,0,0,0.02);
  cursor: pointer;
  transition: all 0.2s;
}

.fav-card:hover {
  background: rgba(0,0,0,0.04);
  transform: translateY(-2px);
}

.fav-icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  background: rgba(200, 85, 61, 0.1);
  color: var(--primary);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 10px;
}

.fav-title {
  font-family: var(--font-display);
  font-size: 14px;
  font-weight: 500;
  color: var(--text-dark);
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.fav-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.fav-type {
  display: inline-block;
  width: fit-content;
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 4px;
}

.fav-type.spot {
  background: rgba(74, 144, 217, 0.1);
  color: #4A90D9;
}

.fav-type.food {
  background: rgba(242, 143, 59, 0.1);
  color: var(--accent);
}

.fav-type.culture {
  background: rgba(123, 104, 238, 0.1);
  color: #7B68EE;
}

.fav-time {
  font-family: var(--font-body);
  font-size: 11px;
  color: var(--text-muted);
}

/* ═══ 弹窗 ═══ */
.modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(0,0,0,0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
  padding: 20px;
}

.modal-content {
  background: #fff;
  border-radius: 16px;
  width: 100%;
  max-width: 480px;
  overflow: hidden;
  box-shadow: 0 20px 60px rgba(0,0,0,0.2);
}

.modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 24px 28px 0;
}

.modal-header h3 {
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 500;
  color: var(--text-dark);
}

.modal-close {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  border: none;
  background: rgba(0,0,0,0.05);
  color: var(--text-muted);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
}

.modal-close:hover {
  background: rgba(0,0,0,0.1);
  color: var(--text-dark);
}

.modal-body {
  padding: 24px 28px;
}

.form-group {
  margin-bottom: 18px;
}

.form-group:last-child {
  margin-bottom: 0;
}

.form-group label {
  display: block;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: var(--text-dark);
  margin-bottom: 8px;
}

.form-group input,
.form-group textarea {
  width: 100%;
  padding: 12px 16px;
  border: 1.5px solid rgba(0,0,0,0.1);
  border-radius: 10px;
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--text-dark);
  background: #fff;
  transition: border-color 0.2s;
  box-sizing: border-box;
}

.form-group input:focus,
.form-group textarea:focus {
  outline: none;
  border-color: var(--primary);
  box-shadow: 0 0 0 3px rgba(200, 85, 61, 0.1);
}

.form-group textarea {
  resize: vertical;
  min-height: 80px;
}

.modal-footer {
  display: flex;
  gap: 12px;
  padding: 0 28px 24px;
}

.btn-cancel {
  flex: 1;
  padding: 12px;
  border-radius: 10px;
  border: 1.5px solid rgba(0,0,0,0.1);
  background: transparent;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: var(--text-body);
  cursor: pointer;
  transition: all 0.2s;
}

.btn-cancel:hover {
  background: rgba(0,0,0,0.02);
}

.btn-submit {
  flex: 1;
  padding: 12px;
  border-radius: 10px;
  border: none;
  background: var(--primary);
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: #fff;
  cursor: pointer;
  transition: all 0.2s;
}

.btn-submit:hover:not(:disabled) {
  background: var(--primary-light);
}

.btn-submit:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

/* ═══ 弹窗动效 ═══ */
.modal-enter-active {
  transition: opacity 0.3s ease;
}
.modal-enter-active .modal-content {
  transition: transform 0.3s cubic-bezier(0.16, 1, 0.3, 1);
}
.modal-leave-active {
  transition: opacity 0.2s ease;
}
.modal-leave-active .modal-content {
  transition: transform 0.2s ease;
}
.modal-enter-from {
  opacity: 0;
}
.modal-enter-from .modal-content {
  transform: scale(0.95);
}
.modal-leave-to {
  opacity: 0;
}
.modal-leave-to .modal-content {
  transform: scale(0.95);
}

/* ═══ 响应式 ═══ */
@media (max-width: 960px) {
  .profile-layout {
    grid-template-columns: 1fr;
  }

  .sidebar {
    position: static;
  }

  .favorites-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 640px) {
  .profile-page {
    padding: 0 16px 80px;
  }

  .info-grid {
    grid-template-columns: 1fr;
  }

  .favorites-grid {
    grid-template-columns: 1fr;
  }

  .stats-card {
    grid-template-columns: repeat(4, 1fr);
    gap: 8px;
  }

  .stat-item {
    padding: 8px 4px;
  }

  .stat-num {
    font-size: 20px;
  }
}
</style>
