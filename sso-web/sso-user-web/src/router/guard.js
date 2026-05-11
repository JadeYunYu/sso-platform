import NProgress from 'nprogress'
import 'nprogress/nprogress.css'
import { ElMessage } from 'element-plus'
import { getToken, getTgt } from 'sso-shared/utils/auth'
import { useUserStore, usePermissionStore } from '@/store/modules'

NProgress.configure({ showSpinner: false })

/**
 * 注册路由导航守卫
 *
 * sso-user-web 是统一登录页，路由守卫逻辑与业务应用（如 sso-admin-web）不同：
 *
 * 业务应用路由守卫：
 *   - 未登录 → 重定向到统一登录页 + 带 service 参数
 *   - 登录页是外部地址
 *
 * 统一登录页路由守卫：
 *   - 登录页完全放行，让 login/index.vue 处理 SSO 流程
 *   - 未登录访问其他页面 → 直接跳转登录页（不带 service）
 *
 * @param {Router} router Vue Router 实例
 */
export function setupRouterGuards(router) {
  router.beforeEach(async (to, from, next) => {
    NProgress.start()

    // 1. 登录页和错误页完全放行
    // login/index.vue 会处理 SSO 流程：
    //   - 解析 service/oauth_client_id 等参数
    //   - 检查 TGT 状态
    //   - 已登录自动生成 ST/Code 重定向
    //   - 未登录显示登录表单
    if (to.path === '/login' || to.path === '/404') {
      next()
      NProgress.done()
      return
    }

    // 2. 其他页面需要检查登录状态
    const hasToken = getToken()
    const hasTgt = getTgt()

    if (hasToken && hasTgt) {
      // 已登录，检查用户信息
      const userStore = useUserStore()
      // 使用 userId 判断是否已获取用户信息（userId 必然有值）
      if (!userStore.userInfo.userId) {
        try {
          await userStore.getUserInfoAction()
          // 生成侧边栏菜单（从本地路由生成，不请求后端）
          const permissionStore = usePermissionStore()
          permissionStore.initRoutes(router.options.routes)
          await permissionStore.generateRoutes()
          // 使用 replace 避免重复添加历史记录
          next({ ...to, replace: true })
        } catch (error) {
          // 获取用户信息失败，清除登录状态并重定向到登录页
          await userStore.logoutAction()
          ElMessage.error(error.message || '获取用户信息失败')
          // sso-user-web 未登录直接去登录页，不需要带 service 参数
          next('/login')
          NProgress.done()
        }
      } else {
        // 已有用户信息，直接放行
        next()
      }
    } else {
      // 3. 未登录，重定向到登录页
      // sso-user-web 本身就是统一登录页，不需要带 service 参数
      // service 参数用于业务应用跳转时告诉统一登录页要跳回哪里
      next('/login')
      NProgress.done()
    }
  })

  router.afterEach(() => {
    NProgress.done()
  })
}