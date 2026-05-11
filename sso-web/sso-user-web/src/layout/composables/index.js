/**
 * Layout composables 导出
 *
 * 从 sso-shared 导入，并对需要注入依赖的函数进行包装
 */
import { usePrimaryMenu as sharedUsePrimaryMenu, useTopMenu as sharedUseTopMenu } from 'sso-shared/layout'
import { usePermissionStore } from '@/store/modules'
import { useSettingsStore } from '@/store/modules'

/**
 * 一级菜单管理 composable（注入 permission store）
 */
export function usePrimaryMenu(options = {}) {
  return sharedUsePrimaryMenu({
    ...options,
    getPermissionStore: () => usePermissionStore()
  })
}

/**
 * 顶部菜单 composable（注入 permission store 和 settings store）
 */
export function useTopMenu(options = {}) {
  return sharedUseTopMenu({
    ...options,
    getPermissionStore: () => usePermissionStore(),
    getSettingsStore: () => useSettingsStore()
  })
}