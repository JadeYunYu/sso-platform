/**
 * 一级菜单管理 composable
 * 用于 MixedLayout 和 DualSidebarLayout 等需要一级/二级菜单分离的布局
 */
import { useRoute, useRouter } from 'vue-router'

/**
 * @param {Object} options
 * @param {boolean} options.autoNavigate - 点击一级菜单时是否自动跳转路由（默认false）
 * @param {boolean} options.immediate - 是否立即根据当前路由定位一级菜单（默认true）
 * @param {Function} options.getPermissionStore - 获取 permission store 的函数
 */
export function usePrimaryMenu(options = {}) {
  const { autoNavigate = false, immediate = true, getPermissionStore } = options

  const route = useRoute()
  const router = useRouter()

  // 获取 permission store（延迟调用，避免循环依赖）
  const permissionStore = getPermissionStore ? getPermissionStore() : null

  // 当前激活的一级菜单路由对象
  const activePrimaryRoute = ref(null)

  // 从 store 获取侧边栏路由
  const sidebarRouters = computed(() => permissionStore?.sidebarRouters || [])

  // 过滤掉 hidden 的路由，按路径长度降序排列（优先匹配更精确的路径）
  const visibleRouters = computed(() => {
    return sidebarRouters.value
      .filter(item => !item.hidden)
      .sort((a, b) => b.path.length - a.path.length)
  })

  // 二级菜单数据：当前一级菜单的 children（过滤 hidden）
  const secondaryMenuData = computed(() => {
    if (!activePrimaryRoute.value) return []
    const routeItem = activePrimaryRoute.value

    // 没有 children
    if (!routeItem.children) return []

    // 过滤 hidden 的子菜单
    const showingChildren = routeItem.children.filter(child => !child.hidden)

    // 只有一个子菜单且不强制显示父级，不显示二级菜单
    if (showingChildren.length === 1 && !routeItem.alwaysShow) {
      return []
    }

    // 没有可显示的子菜单
    if (showingChildren.length === 0) {
      return []
    }

    return showingChildren
  })

  // 是否有二级菜单
  const hasSecondaryMenu = computed(() => {
    return secondaryMenuData.value.length > 0
  })

  // 根据当前路由自动定位一级菜单
  const selectPrimaryByPath = (path) => {
    for (const r of visibleRouters.value) {
      const parentPath = r.path
      if (path === parentPath ||
          (parentPath === '' && path.startsWith('/')) ||
          path.startsWith(parentPath + '/')) {
        // 只有当一级菜单真正变化时才更新，避免重新渲染导致展开状态丢失
        if (activePrimaryRoute.value?.path !== r.path) {
          activePrimaryRoute.value = r
        }
        break
      }
    }
  }

  // 点击一级菜单
  const handlePrimarySelect = (routeItem) => {
    activePrimaryRoute.value = routeItem

    // 如果启用自动导航且无二级菜单，跳转到第一个子菜单或自身
    if (autoNavigate) {
      const showingChildren = routeItem.children?.filter(child => !child.hidden) || []
      if (showingChildren.length <= 1 && !routeItem.alwaysShow) {
        if (showingChildren.length === 1) {
          const child = showingChildren[0]
          if (child.path.startsWith('/')) {
            router.push(child.path)
          } else {
            router.push(routeItem.path + '/' + child.path)
          }
        } else if (routeItem.redirect) {
          router.push(routeItem.redirect)
        }
      }
    }
  }

  // 监听路由变化，自动定位一级菜单
  if (immediate) {
    watch(() => route.path, selectPrimaryByPath, { immediate: true })
  }

  return {
    activePrimaryRoute,
    visibleRouters,
    secondaryMenuData,
    hasSecondaryMenu,
    handlePrimarySelect,
    selectPrimaryByPath
  }
}