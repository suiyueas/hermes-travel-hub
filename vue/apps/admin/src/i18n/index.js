import { createI18n } from 'vue-i18n'

/** 管理端静态文案多语言（内容数据不做多语） */
const messages = {
  zh: {
    nav: {
      dashboard: '仪表盘', spots: '景点管理', foods: '美食管理', cultures: '文化管理',
      users: '用户管理', travelogues: '游记审核', notifications: '通知管理',
      reviews: '评价管理', comments: '评论审核'
    },
    header: {
      brand: '小理旅行', admin: '管理后台', backSite: '返回前台',
      backUser: '返回用户站', logout: '退出', language: '中 / EN'
    }
  },
  en: {
    nav: {
      dashboard: 'Dashboard', spots: 'Spots', foods: 'Food', cultures: 'Culture',
      users: 'Users', travelogues: 'Travel notes', notifications: 'Notifications',
      reviews: 'Reviews', comments: 'Comments'
    },
    header: {
      brand: 'Xiaoli Travel', admin: 'Admin', backSite: 'Back to site',
      backUser: 'User site', logout: 'Log out', language: '中 / EN'
    }
  }
}

const saved = typeof localStorage !== 'undefined' ? localStorage.getItem('admin.locale') || 'zh' : 'zh'

export const i18n = createI18n({
  legacy: false,
  locale: saved,
  fallbackLocale: 'zh',
  messages
})

export function toggleAdminLocale() {
  i18n.global.locale.value = i18n.global.locale.value === 'zh' ? 'en' : 'zh'
  localStorage.setItem('admin.locale', i18n.global.locale.value)
}
