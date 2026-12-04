import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '../stores/user'

// 用户端路由：只保留前台页面，管理端已拆分为独立应用（apps/admin，部署在 /admin/）
const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Auth.vue'),
    meta: { public: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('../views/Auth.vue'),
    meta: { public: true }
  },
  {
    path: '/',
    component: () => import('../components/Layout.vue'),
    children: [
      { path: '', name: 'Home', component: () => import('../views/Home.vue'), meta: { public: true } },
      // /explore：多合一探索界面（景点/美食/文化切换），顶部导航「探索」入口
      { path: 'explore', name: 'Explore', component: () => import('../views/SpotList.vue'), meta: { public: true } },
      // /spots：景点专属列表页（与 /foods、/cultures 对称）
      { path: 'spots', name: 'SpotList', component: () => import('../views/SpotExplore.vue'), meta: { public: true } },
      { path: 'spots/:id', name: 'SpotDetail', component: () => import('../views/SpotDetail.vue'), meta: { public: true, hideFooter: true } },
      // 首页三条入口的专属落地页（复用探索列表组件，但拥有独立 URL 与页面状态）
      { path: 'avoid-crowd', name: 'AvoidCrowd', component: () => import('../views/SpotList.vue'), meta: { public: true } },
      { path: 'nearby', name: 'Nearby', component: () => import('../views/SpotList.vue'), meta: { public: true } },
      { path: 'trips', name: 'TripList', component: () => import('../views/TripList.vue'), meta: { public: true } },
      { path: 'trips/share', name: 'SharedTrips', component: () => import('../views/SharedTrips.vue'), meta: { public: true } },
      { path: 'trips/share/:id', name: 'SharedTripDetail', component: () => import('../views/SharedTrips.vue'), meta: { public: true } },
      { path: 'knowledge', name: 'RagDemo', component: () => import('../views/RagDemo.vue'), meta: { public: true } },
      { path: 'trips/:id', name: 'TripDetail', component: () => import('../views/TripDetail.vue') },
      { path: 'travelogues', name: 'TravelogueList', component: () => import('../views/TravelogueList.vue'), meta: { public: true } },
      { path: 'travelogues/create', name: 'TravelogueCreate', component: () => import('../views/TravelogueForm.vue') },
      { path: 'travelogues/edit/:id', name: 'TravelogueEdit', component: () => import('../views/TravelogueForm.vue') },
      { path: 'travelogues/:id', name: 'TravelogueDetail', component: () => import('../views/TravelogueDetail.vue'), meta: { public: true, hideFooter: true } },
      { path: 'my-travelogues', name: 'MyTravelogues', component: () => import('../views/MyTravelogues.vue') },
      { path: 'favorites', name: 'FavoriteList', component: () => import('../views/FavoriteList.vue') },
      { path: 'profile', name: 'Profile', component: () => import('../views/Profile.vue') },
      { path: 'member-center', name: 'MemberCenter', component: () => import('../views/MemberCenter.vue') },
      { path: 'ai-chat', name: 'AiChat', component: () => import('../views/AiChat.vue'), meta: { public: true } },
      { path: 'ai-guide', name: 'AiGuide', component: () => import('../views/AiGuide.vue'), meta: { public: true } },
      { path: 'leaderboard', name: 'Leaderboard', component: () => import('../views/Leaderboard.vue'), meta: { public: true } },
      { path: 'foods', name: 'FoodList', component: () => import('../views/FoodList.vue'), meta: { public: true } },
      { path: 'foods/:id', name: 'FoodDetail', component: () => import('../views/FoodDetail.vue'), meta: { public: true, hideFooter: true } },
      { path: 'cultures', name: 'CultureList', component: () => import('../views/CultureList.vue'), meta: { public: true } },
      { path: 'cultures/:id', name: 'CultureDetail', component: () => import('../views/CultureDetail.vue'), meta: { public: true, hideFooter: true } },
      { path: 'search', name: 'SearchResult', component: () => import('../views/SearchResult.vue'), meta: { public: true } },
      { path: 'notifications', name: 'NotificationCenter', component: () => import('../views/NotificationCenter.vue') },
      { path: 'notifications/settings', name: 'NotificationSetting', component: () => import('../views/NotificationSetting.vue') },
      // 订单（模拟交易闭环）
      { path: 'orders', name: 'OrderList', component: () => import('../views/OrderList.vue') },
      // 通知跳转落地页：历史数据里的 /orders、/promotion、/travel-notes 地址
      { path: 'orders/:orderNo', name: 'OrderDetail', component: () => import('../views/OrderDetail.vue') },
      { path: 'promotion/:id', name: 'PromotionDetail', component: () => import('../views/PromotionDetail.vue') },
      { path: 'travel-notes/:id', redirect: (to) => ({ name: 'TravelogueDetail', params: { id: to.params.id } }) }
    ]
  },
  {
    path: '/share/wishlist/:token',
    name: 'SharedWishlist',
    component: () => import('../views/SharedWishlist.vue'),
    meta: { public: true }
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({ history: createWebHistory(), routes })

router.beforeEach((to, from, next) => {
  const userStore = useUserStore()
  if (to.meta.public) { next(); return }
  if (!userStore.token) { next({ path: '/login', query: { redirect: to.fullPath } }); return }
  next()
})

export default router
