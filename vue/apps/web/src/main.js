import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import './assets/compatibility.css'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import { configureAuth } from '@tourist/api'

import App from './App.vue'
import { i18n, setLocale } from './i18n'
import router from './router'
import { useUserStore } from './stores/user'

const pinia = createPinia()

// 把用户端（web）的登录态注入共享 request：shared-api 不感知任何一端的具体实现
configureAuth({
  getToken: () => useUserStore(pinia).token,
  refresh: () => useUserStore(pinia).refresh(),
  logout: () => useUserStore(pinia).logout(),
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
setLocale(i18n.global.locale.value)

app.mount('#app')

// D-4：PWA 离线缓存。仅生产环境注册，避免开发时缓存干扰热更新。
if (import.meta.env.PROD && 'serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('/sw.js').catch(() => {
      // 注册失败不影响主应用
    })
  })
}
