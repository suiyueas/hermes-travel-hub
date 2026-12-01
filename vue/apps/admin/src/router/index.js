import { createRouter, createWebHistory } from 'vue-router'
import { useAdminAuthStore } from '../stores/adminAuth'

const routes = [
  {
    path: '/login',
    name: 'AdminLogin',
    component: () => import('../views/AdminLogin.vue'),
    meta: { public: true }
  },
  {
    path: '/',
    component: () => import('../components/AdminLayout.vue'),
    children: [
      { path: '', redirect: 'dashboard' },
      { path: 'dashboard', name: 'AdminDashboard', component: () => import('../views/Dashboard.vue') },
      { path: 'spots', name: 'AdminSpotManage', component: () => import('../views/SpotManage.vue') },
      { path: 'users', name: 'AdminUserManage', component: () => import('../views/UserManage.vue') },
      { path: 'travelogues', name: 'AdminTravelogueManage', component: () => import('../views/TravelogueManage.vue') },
      { path: 'foods', name: 'AdminFoodManage', component: () => import('../views/FoodManage.vue') },
      { path: 'cultures', name: 'AdminCultureManage', component: () => import('../views/CultureManage.vue') },
      { path: 'members', name: 'AdminMemberManage', component: () => import('../views/MemberManage.vue') },
      { path: 'notifications', name: 'AdminNotifications', component: () => import('../views/AdminNotifications.vue') },
      { path: 'notifications/send', name: 'AdminNotificationForm', component: () => import('../views/AdminNotificationForm.vue') },
      { path: 'notifications/edit/:id', name: 'AdminNotificationEdit', component: () => import('../views/AdminNotificationForm.vue') },
      { path: 'notifications/dashboard', name: 'AdminNotificationDashboard', component: () => import('../views/AdminNotificationDashboard.vue') },
      { path: 'notifications/users', name: 'AdminUserNotifications', component: () => import('../views/UserNotifications.vue') },
      { path: 'rag', name: 'AdminRag', component: () => import('../views/RagManage.vue') },
      { path: 'reviews', name: 'AdminReview', component: () => import('../views/AdminReview.vue') },
      { path: 'comments', name: 'AdminComment', component: () => import('../views/AdminComment.vue') }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({ history: createWebHistory('/admin/'), routes })

router.beforeEach((to, from, next) => {
  const adminStore = useAdminAuthStore()

  if (to.meta.public) {
    if (to.path === '/login' && adminStore.isLoggedIn) {
      next({ path: '/dashboard' })
      return
    }
    next()
    return
  }

  if (!adminStore.isLoggedIn) {
    next({ path: '/login', query: { redirect: to.fullPath } })
    return
  }
  next()
})

export default router