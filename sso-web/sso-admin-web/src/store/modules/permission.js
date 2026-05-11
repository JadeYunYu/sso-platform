import router from '@/router'

const usePermissionStore = defineStore(
  'permission',
  {
    state: () => ({
      routes: [],
      defaultRoutes: [],
      sidebarRouters: []
    }),
    actions: {
      setRoutes(routes) {
        this.routes = routes
      },
      setDefaultRoutes(routes) {
        this.defaultRoutes = routes
      },
      setSidebarRouters(routes) {
        this.sidebarRouters = routes
      },
      // 从本地路由生成侧边栏菜单（SSO管理后台不做权限控制）
      generateRoutes() {
        return new Promise(resolve => {
          // 获取路由配置中的所有路由
          const allRoutes = router.options.routes || []

          // 设置 routes（所有路由）
          this.setRoutes(allRoutes)

          // 设置 defaultRoutes（用于搜索功能）
          this.setDefaultRoutes(allRoutes)

          // 获取路由配置中的菜单路由（Layout 下的 children）
          const menuRoutes = allRoutes.find(r => r.path === '/')?.children || []
          // 过滤掉 hidden 的路由
          const visibleRoutes = menuRoutes.filter(r => !r.meta?.hidden)
          this.setSidebarRouters(visibleRoutes)

          resolve(allRoutes)
        })
      }
    }
  })

export default usePermissionStore