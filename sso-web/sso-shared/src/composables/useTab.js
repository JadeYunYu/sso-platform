/**
 * Tab 页签管理 composable
 *
 * 用于管理多页签应用中的页签操作（关闭、刷新等）
 *
 * 用法：
 * import { useTab } from 'sso-shared/composables'
 * const tab = useTab(router, getTagsViewStore)
 * tab.closePage() // 关闭当前页签
 * tab.closeOpenPage({ path: '/system/user' }) // 关闭当前页签并跳转
 */

/**
 * @param {Object} router - Vue Router 实例
 * @param {Function} getTagsViewStore - 获取 tagsView store 的函数
 */
export function useTab(router, getTagsViewStore) {
  const tagsViewStore = getTagsViewStore()

  /**
   * 刷新当前tab页签
   * @param {Object} obj - 可选，页签对象 { name, path, query }
   */
  function refreshPage(obj) {
    const { path, query, matched } = router.currentRoute.value
    if (obj === undefined) {
      matched.forEach((m) => {
        if (m.components && m.components.default && m.components.default.name) {
          if (!['Layout', 'ParentView'].includes(m.components.default.name)) {
            obj = { name: m.components.default.name, path: path, query: query }
          }
        }
      })
    }
    return tagsViewStore.delCachedView(obj).then(() => {
      const { path, query } = obj
      router.replace({
        path: '/redirect' + path,
        query: query
      })
    })
  }

  /**
   * 关闭当前tab页签，打开新页签
   * @param {Object} obj - 跳转目标 { path, query }
   */
  function closeOpenPage(obj) {
    tagsViewStore.delView(router.currentRoute.value)
    if (obj !== undefined) {
      return router.push(obj)
    }
  }

  /**
   * 关闭指定tab页签
   * @param {Object} obj - 可选，页签对象。不传则关闭当前页签
   */
  function closePage(obj) {
    if (obj === undefined) {
      return tagsViewStore.delView(router.currentRoute.value).then(({ visitedViews }) => {
        const latestView = visitedViews.slice(-1)[0]
        if (latestView) {
          return router.push(latestView.fullPath)
        }
        return router.push('/')
      })
    }
    return tagsViewStore.delView(obj)
  }

  /**
   * 关闭所有tab页签
   */
  function closeAllPage() {
    return tagsViewStore.delAllViews()
  }

  /**
   * 关闭左侧tab页签
   * @param {Object} obj - 可选，页签对象
   */
  function closeLeftPage(obj) {
    return tagsViewStore.delLeftTags(obj || router.currentRoute.value)
  }

  /**
   * 关闭右侧tab页签
   * @param {Object} obj - 可选，页签对象
   */
  function closeRightPage(obj) {
    return tagsViewStore.delRightTags(obj || router.currentRoute.value)
  }

  /**
   * 关闭其他tab页签
   * @param {Object} obj - 可选，页签对象
   */
  function closeOtherPage(obj) {
    return tagsViewStore.delOthersViews(obj || router.currentRoute.value)
  }

  /**
   * 打开tab页签
   * @param {string} title - 页签标题
   * @param {string} url - 页签路径
   * @param {Object} params - 查询参数
   */
  function openPage(title, url, params) {
    const obj = { path: url, meta: { title: title } }
    tagsViewStore.addView(obj)
    return router.push({ path: url, query: params })
  }

  /**
   * 修改tab页签
   * @param {Object} obj - 页签对象
   */
  function updatePage(obj) {
    return tagsViewStore.updateVisitedView(obj)
  }

  return {
    refreshPage,
    closeOpenPage,
    closePage,
    closeAllPage,
    closeLeftPage,
    closeRightPage,
    closeOtherPage,
    openPage,
    updatePage
  }
}