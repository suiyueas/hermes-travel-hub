import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import './assets/compatibility.css'
import './assets/admin-buttons.css'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import { configureAuth } from '@tourist/api'
import { i18n } from './i18n'

import App from './App.vue'
import router from './router'
import { useAdminAuthStore } from './stores/adminAuth'

const pinia = createPinia()

// 把管理端（admin）的登录态注入共享 request：shared-api 不感知任何一端的具体实现
configureAuth({
  getToken: () => useAdminAuthStore(pinia).token,
  refresh: () => useAdminAuthStore(pinia).refresh(),
  logout: () => useAdminAuthStore(pinia).logout(),
  // 401 刷新失败的跳转目标按应用注入：管理端为 /admin/login（router history base 为 /admin/）
  onSessionExpired: () => router.push('/login')
})

const app = createApp(App)

// 注册所有 Element Plus 图标
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

app.use(pinia)
app.use(router)
app.use(i18n)
app.use(ElementPlus, { locale: zhCn })

app.mount('#app')
