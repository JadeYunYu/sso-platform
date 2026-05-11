/**
 * 顶部菜单公共逻辑 composable
 * 用于 HeaderBar 和 TopnavMenu 等顶部水平菜单组件
 */

/**
 * @param {Object} options
 * @param {number} options.itemWidth - 每个菜单项的宽度(px)，默认100
 * @param {string} options.sort - 排序方式：'pathLength'按路径长度降序，默认不排序
 * @param {number} options.parentWidthRatio - 容器宽度占body宽度的比例，默认3（即1/3）
 * @param {Function} options.getPermissionStore - 获取 permission store 的函数
 * @param {Function} options.getSettingsStore - 获取 settings store 的函数
 */
export function useTopMenu(options = {}) {
  const { itemWidth = 100, sort = false, parentWidthRatio = 3, getPermissionStore, getSettingsStore } = options

  // 获取 stores（延迟调用，避免循环依赖）
  const permissionStore = getPermissionStore ? getPermissionStore() : null
  const settingsStore = getSettingsStore ? getSettingsStore() : null

  const sidebarRouters = computed(() => permissionStore?.sidebarRouters || [])

  // 过滤 hidden，可选排序
  const allRouters = computed(() => {
    let routers = sidebarRouters.value.filter(item => !item.hidden)
    if (sort === 'pathLength') {
      routers = routers.sort((a, b) => b.path.length - a.path.length)
    }
    return routers
  })

  // 可见菜单数量（响应式，最大值来自配置）
  const maxItems = computed(() => settingsStore?.topMenuMaxItems || 5)
  const visibleNumber = ref(maxItems.value)

  // 显示的菜单项
  const topMenus = computed(() => allRouters.value.slice(0, visibleNumber.value))

  // 更多菜单项
  const moreRoutes = computed(() => allRouters.value.slice(visibleNumber.value))

  // 是否有更多菜单
  const hasMore = computed(() => moreRoutes.value.length > 0)

  // 计算可见数量（不超过配置的最大值）
  function setVisibleNumber() {
    const width = document.body.getBoundingClientRect().width / parentWidthRatio
    const calculated = parseInt(width / itemWidth)
    visibleNumber.value = Math.min(calculated, maxItems.value)
  }

  // resize 监听
  onMounted(() => {
    setVisibleNumber()
    window.addEventListener('resize', setVisibleNumber)
  })

  onBeforeUnmount(() => {
    window.removeEventListener('resize', setVisibleNumber)
  })

  // 监听配置变化，实时更新显示数量
  watch(maxItems, () => {
    setVisibleNumber()
  })

  return {
    allRouters,
    visibleNumber,
    topMenus,
    moreRoutes,
    hasMore,
    setVisibleNumber
  }
}