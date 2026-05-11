import NProgress from 'nprogress'
import 'nprogress/nprogress.css'
import { ElMessage } from 'element-plus'
import { getToken, getTgt } from 'sso-shared/utils/auth'
import { useUserStore, usePermissionStore } from '@/store/modules'

NProgress.configure({ showSpinner: false })

// 白名单（无需登录的路径）
const whiteList = ['/login', '/404']

// 超级管理员ID
const SUPER_ADMIN_ID = 1

// SSO管理后台允许访问的角色列表（除超级管理员外）
const SSO_ADMIN_ROLES = ['sso_admin']

// 检查是否在白名单中
const isWhiteList = (path) => {
  return whiteList.some(w => path.startsWith(w))
}

// 检查用户是否有SSO管理权限
// 超级管理员(userId=1) 或 sso_admin 角色
const hasSsoAdminPermission = (userStore) => {
  // 超级管理员直接放行
  if (userStore.userInfo.userId == SUPER_ADMIN_ID) {
    return true
  }
  // 检查是否有 sso_admin 角色
  const roles = userStore.permissions || []
  return roles.some(role => SSO_ADMIN_ROLES.includes(role))
}

/**
 * 注册路由导航守卫
 *
 *
 * 核心思想：
 * - 前端不配置 SSO 登录地址，所有跳转逻辑由后端接口决定
 * - 未登录 → 重定向到本地 login 页
 * - login.vue 调用后端 /sso/cas/login 接口，后端返回跳转地址或 token
 *
 * 职责：
 * 1. 白名单页面直接放行
 * 2. 检查登录状态（Token + TGT）
 * 3. 已登录 → 获取用户信息 → 放行
 * 4. 未登录 → 重定向到本地 login 页（不跳转外部地址）
 *
 * @param {Router} router Vue Router 实例
 */
export function setupRouterGuards(router) {
  router.beforeEach(async (to, from, next) => {
    NProgress.start()

    // 白名单页面直接放行
    if (isWhiteList(to.path) || to.meta?.public) {
      next()
      NProgress.done()
      return
    }

    // ===== 检查是否已登录 =====
    const hasToken = getToken()
    const hasTgt = getTgt()

    console.log('[SSO Guard] 检查登录状态:', { hasToken, hasTgt, path: to.path })
    debugger
    if (hasToken && hasTgt) {
      // 已登录，访问登录页则重定向到首页
      if (to.path === '/login') {
        next({ path: '/dashboard' })
        NProgress.done()
        return
      }

      // 检查是否已获取用户信息
      const userStore = useUserStore()
      if (!userStore.userInfo.userId) {
        // 未获取用户信息，先获取
        try {
          await userStore.getUserInfoAction()

          // 检查是否有SSO管理权限
          debugger
          if (!hasSsoAdminPermission(userStore)) {
            console.log('[SSO Guard] 用户无SSO管理权限，拒绝访问')
            ElMessage.warning('您没有访问SSO管理后台的权限')
            await userStore.logoutAction()
            next({ path: '/login', query: { noPermission: 'true' } })
            NProgress.done()
            return
          }

          // 生成侧边栏菜单
          const permissionStore = usePermissionStore()
          await permissionStore.generateRoutes()
          console.log('[SSO Guard] 用户信息获取成功，继续访问:', to.path)
          next({ ...to, replace: true })
        } catch (error) {
          console.error('[SSO Guard] 获取用户信息失败:', error)
          await userStore.logoutAction()
          ElMessage.error(error.message || '获取用户信息失败')
          // 重定向到本地 login 页，带上目标路径
          next({ path: '/login', query: { redirect_uri: to.path } })
          NProgress.done()
        }
      } else {
        // 已有用户信息，检查权限后放行
        if (!hasSsoAdminPermission(userStore)) {
          console.log('[SSO Guard] 用户无SSO管理权限，拒绝访问')
          ElMessage.warning('您没有访问SSO管理后台的权限')
          await userStore.logoutAction()
          next({ path: '/login', query: { noPermission: 'true' } })
          NProgress.done()
          return
        }
        console.log('[SSO Guard] 已有用户信息，直接放行:', to.path)
        next()
      }
    } else {
      // 未登录，重定向到本地 login 页（不跳转外部地址）
      console.log('[SSO Guard] 未登录，重定向到本地login页')
      next({ path: '/login', query: { redirect_uri: to.fullPath } })
      NProgress.done()
    }
  })

  router.afterEach(() => {
    NProgress.done()
  })
}