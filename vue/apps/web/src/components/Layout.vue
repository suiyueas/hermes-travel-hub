<template>
  <div class="layout">
    <a class="skip-link" href="#main-content">{{ t('nav.skip') }}</a>
    <!-- 顶部水平导航栏 -->
    <header class="top-nav">
      <div class="nav-inner">
        <!-- 左侧 Logo -->
        <div class="nav-brand" @click="router.push('/')">
          <svg viewBox="0 0 28 28" fill="none">
            <circle cx="14" cy="14" r="13" stroke="currentColor" stroke-width="1.5"/>
            <path d="M9 18c0-2.761 2.239-5 5-5s5 2.239 5 5" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/>
            <circle cx="14" cy="10" r="2.5" fill="currentColor"/>
          </svg>
          <span class="brand-text">小理旅行</span>
        </div>

        <!-- 中部导航链接 -->
        <nav class="nav-links">
          <router-link
            v-for="item in visibleNavItems"
            :key="item.path"
            :to="item.path"
            class="nav-link"
            :class="{ active: isActive(item.path) }"
          >
            <span class="nav-link-icon" v-html="item.icon"></span>
            <span class="nav-link-text">{{ t(item.i18nKey) }}</span>
          </router-link>
        </nav>

        <!-- 搜索框 -->
        <div class="nav-search" :class="{ 'has-suggestions': showSuggestions && suggestions.length }">
          <svg class="search-icon" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/>
          </svg>
          <input
            v-model="searchQuery"
            type="text"
            :placeholder="t('nav.search')"
            @keydown.enter="handleSearch"
            @input="onSearchInput"
            @focus="showSuggestions = true"
            @blur="hideSuggestions"
          />
          <!-- 联想建议下拉 -->
          <div v-if="showSuggestions && suggestions.length" class="suggestions-dropdown">
            <div
              v-for="(item, idx) in suggestions"
              :key="idx"
              class="suggestion-item"
              @mousedown.prevent="selectSuggestion(item)"
            >
              <span class="suggestion-type" :class="item.type">{{ item.typeName }}</span>
              <span class="suggestion-text">{{ item.text }}</span>
              <span v-if="item.extra" class="suggestion-extra">{{ item.extra }}</span>
            </div>
          </div>
        </div>

        <!-- 热门标签（长辈模式隐藏以简化导航） -->
        <div class="hot-tags" v-if="!elderMode">
          <button
            v-for="tag in hotTags"
            :key="tag"
            class="hot-tag"
            @click="searchQuery = tag; handleSearch()"
          >{{ tag }}</button>
        </div>

        <!-- 右侧功能区 -->
        <div class="nav-right">
          <!-- 长辈模式切换 -->
          <button class="lang-toggle" :title="locale === 'zh' ? 'Switch to English' : '切换到中文'" @click="toggleLocale">
            {{ locale === 'zh' ? 'EN' : '中' }}
          </button>
          <button class="elder-toggle" :class="{ active: elderMode }" :aria-pressed="elderMode" @click="toggleElderMode">
            {{ elderMode ? t('nav.normal') : t('nav.elder') }}
          </button>
          <!-- 通知铃铛 -->
          <button class="icon-btn notification-btn" type="button" aria-label="通知" title="通知" @click="goToNotifications">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/>
              <path d="M13.73 21a2 2 0 0 1-3.46 0"/>
            </svg>
            <span v-if="notificationStore.hasUnread" class="notification-badge">{{ notificationStore.unreadCount > 99 ? '99+' : notificationStore.unreadCount }}</span>
          </button>

          <!-- 用户区 -->
          <template v-if="userStore.isLoggedIn">
            <el-dropdown trigger="click">
              <span class="user-dropdown">
                <div class="user-avatar">
                  <img
                    v-if="userStore.userInfo?.avatar && !avatarLoadFailed"
                    :src="userStore.userInfo.avatar"
                    alt="我的头像"
                    class="avatar-img"
                    @error="avatarLoadFailed = true"
                  />
                  <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                    <circle cx="12" cy="8" r="4"/><path d="M6 21v-2a4 4 0 0 1 4-4h4a4 4 0 0 1 4 4v2"/>
                  </svg>
                </div>
                <span class="username">{{ userStore.userInfo?.username }}</span>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="router.push('/profile')">个人资料</el-dropdown-item>
                  <el-dropdown-item @click="router.push('/favorites')">我的收藏</el-dropdown-item>
                  <el-dropdown-item @click="router.push('/trips')">我的行程</el-dropdown-item>
                  <el-dropdown-item @click="router.push('/my-travelogues')">我的游记</el-dropdown-item>
                  <el-dropdown-item @click="router.push('/orders')">我的订单</el-dropdown-item>
                  <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <button class="btn-login" @click="router.push('/login')">{{ t('nav.login') }}</button>
            <button class="btn-register" @click="router.push('/register')">{{ t('nav.register') }}</button>
          </template>
        </div>
      </div>
    </header>

    <!-- 主内容区（100%全屏） -->
    <main class="main-content" id="main-content">
      <router-view v-slot="{ Component }">
        <transition name="page-fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>

    <!-- 全局页脚（沉浸式详情页使用独立底栏，隐藏全局页脚避免遮挡） -->
    <footer v-if="!route.meta.hideFooter" class="layout-footer">
      <div class="footer-links">
        <a href="javascript:void(0)" class="footer-link">关于我们</a>
        <span class="footer-divider">|</span>
        <a href="javascript:void(0)" class="footer-link">帮助中心</a>
        <span class="footer-divider">|</span>
        <a href="javascript:void(0)" class="footer-link">用户协议</a>
        <span class="footer-divider">|</span>
        <a href="javascript:void(0)" class="footer-link">隐私政策</a>
      </div>
      <p class="footer-copy">&copy; 2026 小理旅行 旅游景点智能推荐平台</p>
    </footer>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '../stores/user'
import { useNotificationStore } from '../stores/notification'
import { ElMessage } from 'element-plus'
import { getSearchSuggestions } from '@tourist/api/search'
import { elderMode, toggleElderMode } from '../utils/theme'
import { useI18n } from 'vue-i18n'
import { toggleLocale } from '../i18n'

const { t, locale } = useI18n()

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const notificationStore = useNotificationStore()
// 头像 URL 加载失败时回退到默认图标；URL 变化后重置
const avatarLoadFailed = ref(false)
watch(() => userStore.userInfo?.avatar, () => { avatarLoadFailed.value = false })
const searchQuery = ref('')
const suggestions = ref([])
const showSuggestions = ref(false)

const navItems = [
  {
    path: '/',
    label: '首页', i18nKey: 'nav.home',
    icon: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><polyline points="9 22 9 12 15 12 15 22"/></svg>'
  },
  {
    path: '/ai-guide',
    label: 'AI 导游', i18nKey: 'nav.guide',
    simple: false,
    icon: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/></svg>'
  },
  {
    path: '/explore',
    label: '探索', i18nKey: 'nav.explore',
    icon: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>'
  },
  {
    path: '/trips',
    label: '行程', i18nKey: 'nav.trips',
    icon: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><polygon points="1 6 1 22 8 18 16 22 23 18 23 2 16 6 8 2 1 6"/><line x1="8" y1="2" x2="8" y2="18"/><line x1="16" y1="6" x2="16" y2="22"/></svg>'
  },
  {
    path: '/travelogues',
    label: '社区', i18nKey: 'nav.community',
    simple: false,
    icon: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>'
  },
  {
    path: '/leaderboard',
    label: '榜单', i18nKey: 'nav.leaderboard',
    simple: false,
    icon: '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M8 21h8M12 17v4M7 4h10v4a5 5 0 0 1-10 0V4z"/><path d="M7 6H4v2a3 3 0 0 0 3 3M17 6h3v2a3 3 0 0 1-3 3"/></svg>'
  }
]

const hotTags = ['三亚', '云南', '故宫', '火锅']

// 长辈模式只保留首页 / 探索 / 行程，减少选择负担
const visibleNavItems = computed(() => elderMode.value ? navItems.filter(item => item.simple !== false) : navItems)

function isActive(path) {
  if (path === '/') return route.path === '/'
  return route.path.startsWith(path)
}

function handleSearch() {
  const q = searchQuery.value.trim()
  if (q) {
    showSuggestions.value = false
    router.push({ path: '/search', query: { q } })
    searchQuery.value = ''
  }
}

let searchTimer = null
function onSearchInput() {
  if (searchTimer) clearTimeout(searchTimer)
  const q = searchQuery.value.trim()
  if (q.length < 1) {
    suggestions.value = []
    return
  }
  searchTimer = setTimeout(async () => {
    try {
      const res = await getSearchSuggestions(q, 6)
      suggestions.value = res.data || []
    } catch (e) {
      suggestions.value = []
    }
  }, 200)
}

function selectSuggestion(item) {
  searchQuery.value = ''
  showSuggestions.value = false
  router.push({ path: '/search', query: { q: item.text } })
}

function hideSuggestions() {
  setTimeout(() => { showSuggestions.value = false }, 200)
}

function handleLogout() {
  userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/')
}

// 跳转到通知页面
function goToNotifications() {
  router.push('/notifications')
}

onMounted(() => {
  if (userStore.isLoggedIn) {
    notificationStore.startPolling()
    notificationStore.connectWebSocket()
  }
})

onUnmounted(() => {
  notificationStore.stopPolling()
  notificationStore.disconnectWebSocket()
})
</script>

<style>
/* 全局设计变量 */
@import url('https://fonts.googleapis.com/css2?family=DM+Serif+Display:ital@0;1&family=Crimson+Pro:ital,wght@0,300;0,400;0,600;1,300;1,400&family=Noto+Serif+SC:wght@400;600;700&display=swap');

:root {
  --primary: #C8553D;
  --primary-light: #E87461;
  --accent: #F28F3B;
  --accent-gold: #D4A853;
  --bg-hero: #1A1614;
  --bg-warm: #FAF6F1;
  --bg-card: #FFFFFF;
  --bg-sidebar: #1E1B18;
  --text-dark: #1A1614;
  --text-body: #4A4540;
  --text-muted: #8A8580;
  --text-on-dark: #F5F0EB;
  --radius-sm: 6px;
  --radius-md: 14px;
  --radius-lg: 24px;
  --radius-pill: 100px;
  --font-display: 'DM Serif Display', 'Noto Serif SC', Georgia, serif;
  --font-body: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;

  /* 详情页统一设计令牌（所有内容详情页共享同一套，避免各页自定义色板不一致） */
  --c-bg: #FAF9F7;
  --c-surface: #FFFFFF;
  --c-text: #1A1614;
  --c-text2: #6B6560;
  --c-text3: #A8A29E;
  --c-accent: #C8553D;
  --c-accent2: #E87461;
  --c-accent-light: rgba(200, 85, 61, 0.08);
  --c-border: rgba(26, 22, 20, 0.06);
  --c-border2: rgba(26, 22, 20, 0.12);
  --radius: 16px;
  --detail-radius-sm: 10px;
  --radius-pill: 100px;
}

* { margin: 0; padding: 0; box-sizing: border-box; }

body {
  font-family: var(--font-body);
  background: var(--bg-warm);
  color: var(--text-body);
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
}

::-webkit-scrollbar { width: 6px; }
::-webkit-scrollbar-track { background: transparent; }
::-webkit-scrollbar-thumb { background: rgba(0,0,0,0.12); border-radius: 3px; }
::-webkit-scrollbar-thumb:hover { background: rgba(0,0,0,0.2); }

.el-loading-mask { background: rgba(250,246,241,0.8) !important; }
</style>

<style scoped>
.layout {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background: var(--bg-warm);
}

/* ========== 顶部导航栏 ========== */
.top-nav {
  position: sticky;
  top: 0;
  z-index: 100;
  background: rgba(255,255,255,0.92);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-bottom: 1px solid rgba(0,0,0,0.06);
  box-shadow: 0 1px 8px rgba(0,0,0,0.04);
}

.nav-inner {
  max-width: 1400px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  gap: 20px;
  height: 64px;
  padding: 0 24px;
}

/* Logo */
.nav-brand {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  flex-shrink: 0;
  transition: opacity 0.2s;
}
.nav-brand:hover { opacity: 0.85; }
.nav-brand svg {
  width: 28px; height: 28px;
  color: var(--primary);
  flex-shrink: 0;
}
.brand-text {
  font-family: var(--font-display);
  font-size: 18px;
  color: var(--text-dark);
  white-space: nowrap;
  letter-spacing: -0.02em;
}

/* 导航链接 */
.nav-links {
  display: flex;
  align-items: center;
  gap: 2px;
  flex-shrink: 0;
}

.nav-link {
  display: flex;
  align-items: center;
  gap: 5px;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 500;
  color: var(--text-muted);
  text-decoration: none;
  padding: 8px 14px;
  border-radius: 8px;
  transition: all 0.25s;
  position: relative;
  white-space: nowrap;
}
.nav-link:hover {
  color: var(--text-dark);
  background: rgba(0,0,0,0.04);
}
.nav-link.active {
  color: var(--primary);
  font-weight: 600;
}
.nav-link.active::after {
  content: '';
  position: absolute;
  bottom: 0; left: 50%;
  transform: translateX(-50%);
  width: 18px; height: 2.5px;
  background: var(--primary);
  border-radius: 2px;
}
.nav-link-icon {
  display: flex;
  align-items: center;
}
.nav-link-icon :deep(svg) {
  width: 16px; height: 16px;
}

/* 搜索框 */
.nav-search {
  flex: 1;
  max-width: 360px;
  display: flex;
  align-items: center;
  gap: 8px;
  background: rgba(0,0,0,0.03);
  border: 1px solid rgba(0,0,0,0.06);
  border-radius: var(--radius-pill);
  padding: 0 16px;
  transition: all 0.25s;
  position: relative;
}
.nav-search:focus-within {
  border-color: rgba(200,85,61,0.3);
  background: #fff;
  box-shadow: 0 0 0 3px rgba(200,85,61,0.06);
}
.nav-search .search-icon {
  color: var(--text-muted);
  flex-shrink: 0;
}
.nav-search input {
  flex: 1;
  background: transparent;
  border: none;
  outline: none;
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--text-dark);
  padding: 9px 0;
  min-width: 0;
}
.nav-search input::placeholder { color: var(--text-muted); }
.nav-search.has-suggestions {
  border-radius: 16px 16px 0 0;
  border-bottom-color: transparent;
}

.suggestions-dropdown {
  position: absolute;
  top: 100%; left: 0; right: 0;
  background: #fff;
  border: 1px solid rgba(0,0,0,0.08);
  border-top: none;
  border-radius: 0 0 12px 12px;
  box-shadow: 0 8px 24px rgba(0,0,0,0.08);
  padding: 6px 0;
  z-index: 200;
}
.suggestion-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  cursor: pointer;
  transition: background 0.15s;
}
.suggestion-item:hover { background: rgba(200,85,61,0.05); }
.suggestion-type {
  font-size: 11px; font-weight: 500;
  padding: 2px 8px; border-radius: 4px;
  flex-shrink: 0; color: #fff;
  background: #C8553D;
}
.suggestion-type.food { background: #F28F3B; }
.suggestion-type.culture { background: #7B68EE; }
.suggestion-type.travelogue { background: #52C41A; }
.suggestion-text {
  flex: 1; font-size: 13px;
  color: var(--text-dark);
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.suggestion-extra { font-size: 12px; color: var(--text-muted); flex-shrink: 0; }

/* 热门标签 */
.hot-tags {
  display: flex;
  gap: 6px;
  flex-shrink: 0;
}
.hot-tag {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--text-muted);
  background: rgba(200,85,61,0.06);
  border: 1px solid rgba(200,85,61,0.1);
  border-radius: var(--radius-pill);
  padding: 4px 12px;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}
.hot-tag:hover {
  color: var(--primary);
  background: rgba(200,85,61,0.12);
  border-color: rgba(200,85,61,0.2);
}

/* 右侧功能区 */
.nav-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  margin-left: auto;
}

.icon-btn {
  position: relative;
  width: 36px; height: 36px;
  border-radius: 50%;
  border: none;
  background: rgba(0,0,0,0.04);
  color: var(--text-body);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
}
.icon-btn:hover {
  background: rgba(0,0,0,0.08);
  color: var(--text-dark);
}
.notification-badge {
  position: absolute;
  top: 4px; right: 6px;
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  font-size: 10px;
  font-weight: 600;
  color: #fff;
  background: #E53E3E;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  line-height: 1;
}

.user-dropdown {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 10px;
  border-radius: 10px;
  transition: background 0.2s;
}
.user-dropdown:hover { background: rgba(0,0,0,0.04); }

.user-avatar {
  width: 32px; height: 32px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--primary), var(--accent));
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
}
.user-avatar svg { width: 16px; height: 16px; }
.user-avatar .avatar-img {
  width: 100%; height: 100%; border-radius: 50%; object-fit: cover; display: block;
}
.username {
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--text-body);
}

.lang-toggle { padding: 7px 12px; border: 1px solid rgba(0,0,0,.12); border-radius: 100px; background: #fff; color: #5A5550; font-size: 12px; font-weight: 600; cursor: pointer; }
.lang-toggle:hover { border-color: #C8553D; color: #C8553D; }
.elder-toggle { padding: 7px 14px; border: 1px solid rgba(0,0,0,.12); border-radius: 100px; background: #fff; color: #5A5550; font-size: 12px; cursor: pointer; white-space: nowrap; }
.elder-toggle:hover, .elder-toggle.active { border-color: #C8553D; color: #C8553D; background: rgba(200,85,61,.06); }
.btn-login {
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--text-body);
  background: none;
  border: none;
  padding: 8px 16px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;
}
.btn-login:hover { background: rgba(0,0,0,0.04); }

.btn-register {
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: #fff;
  background: var(--primary);
  border: none;
  padding: 8px 20px;
  border-radius: var(--radius-pill);
  cursor: pointer;
  transition: background 0.2s, transform 0.15s;
}
.btn-register:hover {
  background: var(--primary-light);
  transform: translateY(-1px);
}

/* ========== 主内容区 ========== */
.main-content {
  flex: 1;
  width: 100%;
}

/* 页面切换过渡 */
.page-fade-enter-active,
.page-fade-leave-active {
  transition: opacity 0.3s ease;
}
.page-fade-enter-from,
.page-fade-leave-to {
  opacity: 0;
}

/* ========== 全局页脚 ========== */
.layout-footer {
  border-top: 1px solid rgba(0,0,0,0.06);
  padding: 28px 24px;
  text-align: center;
  background: rgba(0,0,0,0.015);
}
.footer-links {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  margin-bottom: 10px;
}
.footer-link {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--text-muted);
  text-decoration: none;
  transition: color 0.2s;
}
.footer-link:hover { color: var(--primary); }
.footer-divider {
  color: var(--text-muted);
  opacity: 0.3;
  font-size: 12px;
}
.footer-copy {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--text-muted);
  opacity: 0.7;
}

/* ========== 响应式 ========== */
@media (max-width: 900px) {
  .nav-inner { gap: 12px; padding: 0 16px; }
  .nav-links { gap: 0; }
  .nav-link { padding: 8px 10px; font-size: 13px; }
  .nav-link-text { display: inline; }
  .hot-tags { display: none; }
  .nav-search { max-width: 200px; }
  .username { display: none; }
}

@media (max-width: 640px) {
  .nav-inner { height: 56px; gap: 8px; padding: 0 12px; }
  .brand-text { display: none; }
  .nav-link-icon { display: flex; }
  .nav-link-text { display: none; }
  .nav-link { padding: 8px; }
  .nav-search { max-width: 160px; }
  .nav-search input { font-size: 12px; }
  .btn-login { padding: 6px 10px; font-size: 13px; }
  .btn-register { padding: 6px 14px; font-size: 13px; }
}
</style>