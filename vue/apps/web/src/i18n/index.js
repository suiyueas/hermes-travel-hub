import { createI18n } from 'vue-i18n'

/** 仅覆盖静态导航与按钮文案；内容多语字段暂不做 */
const messages = {
  zh: {
    nav: {
      home: '首页', guide: 'AI 导游', explore: '探索', trips: '行程',
      community: '社区', leaderboard: '榜单', mine: '我的', search: '搜索景点、美食、游记...',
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
    },
    page: {
      foodTitle: '美食推荐', cultureTitle: '文化体验', travelogueTitle: '游记广场',
      myTravelogues: '我的游记', favorite: '我的收藏', profile: '个人中心',
      notificationCenter: '通知中心', notificationSetting: '通知设置',
      orderList: '我的订单', orderDetail: '订单详情', orderEmpty: '还没有订单',
      memberCenter: '会员中心', checkin: '每日签到', rag: '知识库问答',
      publicTrip: '公开行程', tripSquare: '行程分享广场', sharedWishlist: '分享的心愿单',
      unavailable: '无法查看该清单', emptyList: '这个清单还是空的',
      newTravelogue: '写游记', editTravelogue: '编辑游记', unnamedTrip: '未命名行程',
      tripMap: '行程地图', dailyPlan: '每日行程', budget: '预算详情',
      expenses: '实际开销', packing: '打包清单', versions: '版本历史',
      guessYouLike: '猜你喜欢', reviews: '用户点评', notFound: '内容不存在或已被删除',
      hotSpots: '热门景点推荐', hotFoods: '必吃美食推荐', hotCultures: '文化体验推荐',
      travelogueShare: '精彩游记分享', helloIAm: '你好，我是',
      authVisualLogin: '探索世界，<br/>从这里开始', authVisualRegister: '开启你的<br/>旅行故事',
      welcomeBack: '欢迎回来', createAccount: '创建账号'
    }
  },
  en: {
    nav: {
      home: 'Home', guide: 'AI Guide', explore: 'Explore', trips: 'Trips',
      community: 'Community', leaderboard: 'Rankings', mine: 'Me', search: 'Search spots, food, travel notes...',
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
    },
    page: {
      foodTitle: 'Food recommendations', cultureTitle: 'Culture experiences', travelogueTitle: 'Travel notes',
      myTravelogues: 'My travel notes', favorite: 'My favorites', profile: 'Profile',
      notificationCenter: 'Notifications', notificationSetting: 'Notification settings',
      orderList: 'My orders', orderDetail: 'Order detail', orderEmpty: 'No orders yet',
      memberCenter: 'Member center', checkin: 'Daily check-in', rag: 'Knowledge Q&A',
      publicTrip: 'Public trip', tripSquare: 'Trip square', sharedWishlist: 'Shared wishlist',
      unavailable: 'This list is unavailable', emptyList: 'This list is empty',
      newTravelogue: 'Write a travel note', editTravelogue: 'Edit travel note', unnamedTrip: 'Untitled trip',
      tripMap: 'Trip map', dailyPlan: 'Daily plan', budget: 'Budget',
      expenses: 'Actual expenses', packing: 'Packing list', versions: 'Version history',
      guessYouLike: 'Recommended for you', reviews: 'Reviews', notFound: 'Content not found',
      hotSpots: 'Popular spots', hotFoods: 'Must-try food', hotCultures: 'Culture experiences',
      travelogueShare: 'Travel notes', helloIAm: 'Hello, I am ',
      authVisualLogin: 'Explore the world,<br/>start here', authVisualRegister: 'Start your<br/>travel story',
      welcomeBack: 'Welcome back', createAccount: 'Create account'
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
