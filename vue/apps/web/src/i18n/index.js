import { createI18n } from 'vue-i18n'

/** 仅覆盖静态导航与按钮文案；内容多语字段暂不做 */
const messages = {
  zh: {
    nav: {
      home: '首页', guide: 'AI 导游', explore: '探索', trips: '行程',
      community: '社区', mine: '我的', search: '搜索景点、美食、游记...',
      login: '登录', register: '注册', elder: '长辈模式', normal: '标准模式',
      skip: '跳到主要内容'
    },
    common: {
      refresh: '刷新', save: '保存', cancel: '取消', confirm: '确认',
      details: '查看详情', loadMore: '加载更多', delete: '删除', edit: '编辑',
      share: '分享', copy: '复制', publish: '发布'
    },
    home: {
      aiTitle: '让小理为你定制专属行程',
      startChat: '开始对话',
      viewAll: '查看全部',
      avoidCrowd: '避开人潮',
      nearby: '附近推荐',
      knowledge: '知识库问答',
      leaderboard: '口碑榜单'
    },
    trip: {
      newTrip: '新建行程', square: '分享广场', list: '列表', map: '地图',
      rank: '榜单', generate: '生成行程', shareImage: '保存分享图', exportPdf: '导出 PDF'
    },
    profile: {
      title: '个人资料', privacy: '隐私与 AI 透明', saveSettings: '保存设置',
      memberCenter: '会员中心', edit: '编辑资料', checkin: '签到'
    }
  },
  en: {
    nav: {
      home: 'Home', guide: 'AI Guide', explore: 'Explore', trips: 'Trips',
      community: 'Community', mine: 'Me', search: 'Search spots, food, travel notes...',
      login: 'Log in', register: 'Sign up', elder: 'Senior mode', normal: 'Standard mode',
      skip: 'Skip to main content'
    },
    common: {
      refresh: 'Refresh', save: 'Save', cancel: 'Cancel', confirm: 'Confirm',
      details: 'View details', loadMore: 'Load more', delete: 'Delete', edit: 'Edit',
      share: 'Share', copy: 'Copy', publish: 'Publish'
    },
    home: {
      aiTitle: 'Let Xiaoli plan a trip just for you',
      startChat: 'Start chat',
      viewAll: 'View all',
      avoidCrowd: 'Avoid crowds',
      nearby: 'Nearby',
      knowledge: 'Knowledge Q&A',
      leaderboard: 'Top picks'
    },
    trip: {
      newTrip: 'New trip', square: 'Trip square', list: 'List', map: 'Map',
      rank: 'Ranking', generate: 'Generate trip', shareImage: 'Save share image', exportPdf: 'Export PDF'
    },
    profile: {
      title: 'Profile', privacy: 'Privacy & AI transparency', saveSettings: 'Save settings',
      memberCenter: 'Member center', edit: 'Edit profile', checkin: 'Check in'
    }
  }
}

const savedLocale = typeof localStorage !== 'undefined' ? localStorage.getItem('web.locale') || 'zh' : 'zh'

export const i18n = createI18n({
  legacy: false,
  locale: savedLocale,
  fallbackLocale: 'zh',
  messages
})

export function setLocale(locale) {
  i18n.global.locale.value = locale
  localStorage.setItem('web.locale', locale)
  document.documentElement.setAttribute('lang', locale === 'zh' ? 'zh-CN' : 'en')
}

export function toggleLocale() {
  setLocale(i18n.global.locale.value === 'zh' ? 'en' : 'zh')
}
