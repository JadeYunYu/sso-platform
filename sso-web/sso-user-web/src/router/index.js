import { createRouter, createWebHistory } from 'vue-router'
import { setupRouterGuards } from './guard'

// 公共路由（无需登录）
const publicRoutes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/logout',
    name: 'Logout',
    component: () => import('@/views/logout/index.vue'),
    meta: { title: '退出成功', public: true }
  },
  {
    path: '/consent',
    name: 'Consent',
    component: () => import('@/views/consent/index.vue'),
    meta: { title: '授权确认', public: true }
  },
  {
    path: '/404',
    name: 'NotFound',
    component: () => import('@/views/error/404.vue'),
    meta: { title: '页面不存在', public: true }
  }
]

// 需要登录的路由（侧边栏菜单从这里生成）
const authRoutes = [
  {
    path: '/',
    name: 'Layout',
    component: () => import('@/layout/index.vue'),
    redirect: '/home',
    children: [
      {
        path: 'home',
        name: 'Home',
        component: () => import('@/views/home/index.vue'),
        meta: { title: '我的应用', icon: 'dashboard',affix: true  }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/profile/index.vue'),
        meta: { title: '个人信息', icon: 'user' }
      },
      {
        path: 'session',
        name: 'Session',
        component: () => import('@/views/session/index.vue'),
        meta: { title: '登录历史', icon: 'log' }
      }
    ]
  }
]

const routes = [...publicRoutes, ...authRoutes, {
  path: '/:pathMatch(.*)*',
  redirect: '/404'
}]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 注册路由守卫
setupRouterGuards(router)

export default router