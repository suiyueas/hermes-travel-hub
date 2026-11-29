<template>
  <div class="admin-layout">
    <!-- 侧边栏 -->
    <aside class="sidebar" :class="{ collapsed: sidebarCollapsed }">
      <!-- 噪点纹理叠加 -->
      <div class="sidebar-noise" />
      <!-- 装饰性顶部渐变线 -->
      <div class="sidebar-accent-line" />

      <div class="sidebar-header">
        <div class="sidebar-brand">
          <svg viewBox="0 0 28 28" fill="none">
            <circle cx="14" cy="14" r="13" stroke="currentColor" stroke-width="1.5"/>
            <path d="M9 18c0-2.761 2.239-5 5-5s5 2.239 5 5" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/>
            <circle cx="14" cy="10" r="2.5" fill="currentColor"/>
          </svg>
          <span v-show="!sidebarCollapsed" class="brand-text">{{ t('header.brand') }}</span>
        </div>
        <span v-show="!sidebarCollapsed" class="sidebar-badge">{{ t('header.admin') }}</span>
      </div>

      <nav class="sidebar-nav">
        <router-link
          v-for="item in menuItems"
          :key="item.path"
          :to="item.path"
          class="nav-item"
          :class="{ active: isActive(item.path) }"
        >
          <span class="nav-icon" v-html="item.icon"></span>
          <span v-show="!sidebarCollapsed" class="nav-label">{{ t('nav.' + item.i18nKey) }}</span>
        </router-link>
      </nav>

      <div class="sidebar-footer">
        <a :href="webUrl" class="nav-item back-link">
          <span class="nav-icon">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M19 12H5"/><polyline points="12 19 5 12 12 5"/>
            </svg>
          </span>
          <span v-show="!sidebarCollapsed" class="nav-label">{{ t('header.backSite') }}</span>
        </a>
      </div>
    </aside>

    <!-- 主内容区 -->
    <div class="admin-main">
      <!-- 顶栏 -->
      <header class="admin-header">
        <button class="toggle-btn" @click="sidebarCollapsed = !sidebarCollapsed">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <line x1="3" y1="6" x2="21" y2="6"/><line x1="3" y1="12" x2="21" y2="12"/><line x1="3" y1="18" x2="21" y2="18"/>
          </svg>
        </button>

        <div class="header-right">
          <a class="switch-view-btn" :href="webUrl">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/>
            </svg>
            {{ t('header.backUser') }} /
          </a>
          <span class="admin-user">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="12" cy="8" r="4"/><path d="M6 21v-2a4 4 0 0 1 4-4h4a4 4 0 0 1 4 4v2"/>
            </svg>
            {{ adminStore.userInfo?.username }}
          </span>
          <button class="lang-btn" @click="toggleAdminLocale" title="切换语言">中 / EN</button>
          <button class="logout-btn" @click="handleLogout">{{ t('header.logout') }}</button>
        </div>
      </header>

      <!-- 内容 -->
      <main class="admin-content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { toggleAdminLocale } from '../i18n'
import { useRouter, useRoute } from 'vue-router'
import { useAdminAuthStore } from '../stores/adminAuth'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()
const { t } = useI18n()
const adminStore = useAdminAuthStore()
const sidebarCollapsed = ref(false)

const menuItems = [
  {
    path: '/dashboard',
    label: '仪表盘', i18nKey: 'dashboard',
    icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="3" y="3" width="7" height="7"/><rect x="14" y="3" width="7" height="7"/><rect x="3" y="14" width="7" height="7"/><rect x="14" y="14" width="7" height="7"/></svg>'
  },
  {
    path: '/spots',
    label: '景点管理', i18nKey: 'spots',
    icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/></svg>'
  },
  {
    path: '/foods',
    label: '美食管理', i18nKey: 'foods',
    icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M18 8h1a4 4 0 0 1 0 8h-1"/><path d="M2 8h16v9a4 4 0 0 1-4 4H6a4 4 0 0 1-4-4V8z"/><line x1="6" y1="1" x2="6" y2="4"/><line x1="10" y1="1" x2="10" y2="4"/><line x1="14" y1="1" x2="14" y2="4"/></svg>'
  },
  {
    path: '/cultures',
    label: '文化管理', i18nKey: 'cultures',
    icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z"/><path d="M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z"/></svg>'
  },
  {
    path: '/users',
    label: '用户管理', i18nKey: 'users',
    icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>'
  },
  {
    path: '/travelogues',
    label: '游记审核', i18nKey: 'travelogues',
    icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/></svg>'
  },
  {
    path: '/notifications',
    label: '通知管理', i18nKey: 'notifications',
    icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.73 21a2 2 0 0 1-3.46 0"/></svg>'
  },
  {
    path: '/reviews',
    label: '评价管理', i18nKey: 'reviews',
    icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>'
  },
  {
    path: '/comments',
    label: '评论审核', i18nKey: 'comments',
    icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/><line x1="9" y1="10" x2="15" y2="10"/><line x1="9" y1="14" x2="13" y2="14"/></svg>'
  }
]

function isActive(path) {
  return route.path === path
}

// 用户端地址（普通超链接跳转，不再走 viewMode 切换）
// 生产环境两端同源部署在 /，开发环境跑在 5173 端口（见 vite.config.js）
// 如需自定义，可建本地 .env.development 配置 VITE_WEB_URL（该文件已被 gitignore）
const webUrl = import.meta.env.VITE_WEB_URL
  || (import.meta.env.DEV ? 'http://localhost:5173/' : '/')

function handleLogout() {
  adminStore.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=DM+Serif+Display:ital@0;1&family=Crimson+Pro:ital,wght@0,300;0,400;0,600;1,300;1,400&family=Noto+Serif+SC:wght@400;600;700&display=swap');

.admin-layout {
  --primary: #C8553D;
  --primary-light: #E87461;
  --accent: #F28F3B;
  --bg-hero: #1A1614;
  --bg-warm: #FAF6F1;
  --bg-sidebar: #1E1B18;
  --text-on-dark: #F5F0EB;
  --text-muted: #8A8580;
  --font-display: 'DM Serif Display', 'Noto Serif SC', Georgia, serif;
  --font-body: 'Crimson Pro', 'Noto Serif SC', Georgia, serif;

  display: flex;
  min-height: 100vh;
  background: var(--bg-warm);
}

/* ═══ 侧边栏 ═══ */
.sidebar {
  width: 240px;
  background: var(--bg-sidebar);
  display: flex;
  flex-direction: column;
  transition: width 0.3s cubic-bezier(0.16, 1, 0.3, 1);
  flex-shrink: 0;
  position: sticky;
  top: 0;
  height: 100vh;
  overflow: hidden;
}

.sidebar.collapsed {
  width: 68px;
}

/* 噪点纹理 — 增加深度感 */
.sidebar-noise {
  position: absolute;
  inset: 0;
  opacity: 0.03;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 256 256' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='noise'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.9' numOctaves='4' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23noise)'/%3E%3C/svg%3E");
  pointer-events: none;
  z-index: 0;
}

/* 顶部装饰渐变线 */
.sidebar-accent-line {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 3px;
  background: linear-gradient(90deg, var(--primary), var(--accent), var(--primary-light));
  z-index: 1;
}

.sidebar-header {
  padding: 20px;
  padding-top: 23px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
  position: relative;
  z-index: 1;
}

.sidebar-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--text-on-dark);
}

.sidebar-brand svg {
  width: 28px;
  height: 28px;
  flex-shrink: 0;
}

.brand-text {
  font-family: var(--font-display);
  font-size: 17px;
  white-space: nowrap;
}

.sidebar-badge {
  display: block;
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.12em;
  color: var(--accent);
  margin-top: 6px;
  padding-left: 38px;
}

/* 导航 */
.sidebar-nav {
  flex: 1;
  padding: 12px 8px;
  display: flex;
  flex-direction: column;
  gap: 2px;
  position: relative;
  z-index: 1;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 10px;
  color: rgba(255, 255, 255, 0.5);
  text-decoration: none;
  transition: all 0.25s cubic-bezier(0.16, 1, 0.3, 1);
  white-space: nowrap;
  position: relative;
}

.nav-item:hover {
  color: rgba(255, 255, 255, 0.85);
  background: rgba(255, 255, 255, 0.06);
  transform: translateX(2px);
}

/* 活跃项 — 左侧彩色竖条指示器 */
.nav-item.active {
  color: var(--text-on-dark);
  background: rgba(200, 85, 61, 0.12);
}

.nav-item.active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 6px;
  bottom: 6px;
  width: 3px;
  border-radius: 0 3px 3px 0;
  background: linear-gradient(180deg, var(--primary), var(--accent));
  animation: slideIn 0.3s cubic-bezier(0.16, 1, 0.3, 1);
}

@keyframes slideIn {
  from { transform: scaleY(0); opacity: 0; }
  to { transform: scaleY(1); opacity: 1; }
}

.nav-item.active .nav-icon {
  color: var(--accent);
}

.nav-icon {
  flex-shrink: 0;
  width: 18px;
  height: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.nav-label {
  font-family: var(--font-body);
  font-size: 15px;
}

/* 底部 */
.sidebar-footer {
  padding: 8px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  position: relative;
  z-index: 1;
}

.back-link {
  color: rgba(255, 255, 255, 0.35);
  text-decoration: none;
}

.back-link:hover {
  color: rgba(255, 255, 255, 0.7);
}

/* ═══ 主内容区 ═══ */
.admin-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

/* 顶栏 */
.admin-header {
  height: 60px;
  background: rgba(255, 255, 255, 0.82);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border-bottom: 1px solid rgba(0, 0, 0, 0.05);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  position: sticky;
  top: 0;
  z-index: 10;
}

.admin-header::after {
  content: '';
  position: absolute;
  bottom: -1px;
  left: 0;
  right: 0;
  height: 2px;
  background: linear-gradient(90deg, transparent, rgba(200, 85, 61, 0.15), rgba(242, 143, 59, 0.15), transparent);
}

.toggle-btn {
  background: none;
  border: none;
  color: #666;
  cursor: pointer;
  padding: 6px;
  border-radius: 6px;
  transition: background 0.2s;
}

.toggle-btn:hover {
  background: rgba(0, 0, 0, 0.05);
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.admin-user {
  font-family: var(--font-body);
  font-size: 14px;
  color: #666;
  display: flex;
  align-items: center;
  gap: 6px;
}

.logout-btn {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--text-muted);
  background: none;
  border: 1px solid rgba(0, 0, 0, 0.1);
  padding: 5px 14px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s;
}

.logout-btn:hover {
  color: var(--primary);
  border-color: var(--primary);
}

.lang-btn {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--text-muted);
  background: none;
  border: 1px solid rgba(0, 0, 0, 0.1);
  padding: 5px 10px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s;
}

.lang-btn:hover {
  color: var(--primary);
  border-color: var(--primary);
}

.switch-view-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 500;
  color: var(--primary);
  background: rgba(200, 85, 61, 0.08);
  border: 1px solid rgba(200, 85, 61, 0.2);
  padding: 6px 16px;
  border-radius: 6px;
  cursor: pointer;
  text-decoration: none;
  transition: all 0.2s;
}

.switch-view-btn:hover {
  background: rgba(200, 85, 61, 0.15);
  border-color: var(--primary);
}

/* 内容 */
.admin-content {
  flex: 1;
  padding: 28px 32px;
  position: relative;
  background:
    radial-gradient(circle at 10% 20%, rgba(200, 85, 61, 0.02) 0%, transparent 50%),
    radial-gradient(circle at 90% 80%, rgba(242, 143, 59, 0.02) 0%, transparent 50%),
    var(--bg-warm);
}

/* 响应式 */
@media (max-width: 768px) {
  .sidebar {
    position: fixed;
    z-index: 100;
    left: 0;
    top: 0;
    height: 100vh;
  }

  .sidebar.collapsed {
    width: 0;
    overflow: hidden;
  }

  .admin-content {
    padding: 20px 16px;
  }
}
</style>
