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
    path: '/404',
    name: 'NotFound',
    component: () => import('@/views/error/404.vue'),
    meta: { title: '页面不存在', public: true }
  }
]

// 需要登录的路由（侧边栏菜单从这里生成）
// SSO管理后台不做功能权限控制，全部可见
const authRoutes = [
  {
    path: '/',
    component: () => import('@/layout/index.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '首页', icon: 'dashboard',affix: true }
      },
      {
        path: 'app',
        name: 'AppManage',
        component: () => import('@/views/app/index.vue'),
        meta: { title: '应用管理', icon: 'documentation' }
      },
      {
        path: 'user',
        name: 'UserManage',
        component: () => import('@/views/user/index.vue'),
        meta: { title: '用户管理', icon: 'user' }
      },
      {
        path: 'dept',
        name: 'DeptManage',
        component: () => import('@/views/dept/index.vue'),
        meta: { title: '组织管理', icon: 'tree' }
      },
      {
        path: 'app/detail/:id',
        name: 'AppDetail',
        component: () => import('@/views/app/components/AppDetail.vue'),
        meta: { title: '应用详情', hidden: true, activeMenu: '/app' }
      },
      {
        path: 'role',
        name: 'RoleManage',
        component: () => import('@/views/role/index.vue'),
        meta: { title: '角色管理', icon: 'peoples' }
      },
      {
        path: 'post',
        name: 'PostManage',
        component: () => import('@/views/post/index.vue'),
        meta: { title: '职务管理', icon: 'post' }
      },
      {
        path: 'role/authUser/:roleId',
        name: 'RoleAuthUser',
        component: () => import('@/views/role/authUser.vue'),
        meta: { title: '角色授权用户', hidden: true, activeMenu: '/role' }
      },
      {
        path: 'log/auth',
        name: 'AuthLog',
        component: () => import('@/views/log/auth.vue'),
        meta: { title: '认证日志', icon: 'log' }
      },
      {
        path: 'log/sync',
        name: 'SyncLog',
        component: () => import('@/views/log/sync.vue'),
        meta: { title: '同步日志', icon: 'log' }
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