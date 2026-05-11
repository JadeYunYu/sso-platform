/**
 * Composables 统一导出
 *
 * 从 sso-shared 导入，并对需要注入依赖的函数进行包装
 *
 * 用法：
 * import { useDict, usePermission, useMessage, useTab, useDownload, getDictLabel, hasPermissionOr, hasRoleOr } from '@/composables'
 */
import {
  useDict as sharedUseDict,
  getDictLabel,
  getDictLabels,
  getDictItem,
  clearDictCache,
  usePermission,
  hasPermissionOr,
  hasPermissionAnd,
  hasRoleOr,
  hasRoleAnd,
  authPermission,
  authRole,
  useMessage,
  useTab as sharedUseTab,
  useDownload as sharedUseDownload,
  useSimpleDownload
} from 'sso-shared/composables'
import { getDicts } from '@/api/system/dict/data'
import router from '@/router'
import { useTagsViewStore } from '@/store/modules'

/**
 * 字典 composable（注入 getDicts API）
 */
export function useDict(...dictTypes) {
  return sharedUseDict(...dictTypes, getDicts)
}

/**
 * Tab 管理 composable（注入 router 和 store）
 */
export function useTab() {
  return sharedUseTab(router, () => useTagsViewStore())
}

/**
 * 下载 composable（注入 baseURL 和 clientId）
 */
export function useDownload() {
  const baseURL = import.meta.env.VITE_APP_BASE_API
  const clientId = import.meta.env.VITE_APP_CLIENT_ID
  return sharedUseDownload(baseURL, clientId)
}

// 直接导出不需要包装的函数
export {
  getDictLabel,
  getDictLabels,
  getDictItem,
  clearDictCache,
  usePermission,
  hasPermissionOr,
  hasPermissionAnd,
  hasRoleOr,
  hasRoleAnd,
  authPermission,
  authRole,
  useMessage,
  useSimpleDownload
}