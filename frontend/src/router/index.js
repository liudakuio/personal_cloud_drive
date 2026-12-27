// 路由配置与登录守卫：/share/:token 公开，其余页面需登录。
import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/', redirect: '/drive' },
  { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue'), meta: { public: true } },
  { path: '/drive', name: 'drive', component: () => import('@/views/DriveView.vue') },
  { path: '/trash', name: 'trash', component: () => import('@/views/TrashView.vue') },
  { path: '/shares', name: 'shares', component: () => import('@/views/SharesView.vue') },
  { path: '/share/:token', name: 'share-public', component: () => import('@/views/SharePublicView.vue'), meta: { public: true } },
  { path: '/:pathMatch(.*)*', redirect: '/drive' }
]

const router = createRouter({ history: createWebHistory(), routes })

// 守卫：未登录跳登录页（带回跳地址），已登录访问登录页跳云盘。
router.beforeEach((to) => {
  const token = localStorage.getItem('token')
  if (!to.meta.public && !token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.path === '/login' && token) return '/drive'
  return true
})

export default router
