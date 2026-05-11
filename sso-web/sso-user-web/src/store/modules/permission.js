import { ref } from 'vue'

/**
 * 权限状态管理 (Setup Store 格式)
 * 用于侧边栏菜单生成（从本地路由配置生成，不请求后端）
 */
const usePermissionStore = defineStore('permission', () => {
  // 状态
  const routes = ref([])
  const defaultRoutes = ref([])
  const sidebarRouters = ref([])

  // 设置路由
  function setRoutes(newRoutes) {
    routes.value = newRoutes
  }

  // 设置默认路由
  function setDefaultRoutes(newRoutes) {
    defaultRoutes.value = newRoutes
  }

  // 设置侧边栏路由
  function setSidebarRouters(newRoutes) {
    sidebarRouters.value = newRoutes
  }

  /**
   * 从本地路由配置生成侧边栏菜单
   * 不请求后端，直接使用路由配置
   * @returns {Promise<Array>}
   */
  function generateRoutes() {
    return new Promise(resolve => {
      // 从路由配置获取需要显示的菜单（排除hidden的路由）
      // 获取Layout下的children作为菜单
      const layoutRoute = routes.value.find(r => r.path === '/') ||
        (window.__SSO_ROUTER__ && window.__SSO_ROUTER__.options?.routes?.find(r => r.path === '/'))

      if (layoutRoute && layoutRoute.children) {
        // 过滤掉hidden的路由
        const visibleRoutes = layoutRoute.children.filter(child => !child.meta?.hidden)
        setSidebarRouters(visibleRoutes)
      }

      resolve(routes.value)
    })
  }

  /**
   * 初始化路由数据
   * 在路由守卫中调用，传入router实例的路由配置
   * @param {Array} routerRoutes 路由配置数组
   */
  function initRoutes(routerRoutes) {
    setRoutes(routerRoutes)
  }

  return {
    routes,
    defaultRoutes,
    sidebarRouters,
    setRoutes,
    setDefaultRoutes,
    setSidebarRouters,
    generateRoutes,
    initRoutes
  }
})

export default usePermissionStore