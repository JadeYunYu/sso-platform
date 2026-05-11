import useUserStore from './user'
import { useAppStore, useDictStore, useTagsViewStore, createSettingsStore } from 'sso-shared/store'
import usePermissionStore from './permission'
import appConfig from '@/config/app.config'

// 创建 settings store（注入 appConfig）
const useSettingsStore = createSettingsStore(appConfig)

export {
  useUserStore,
  useAppStore,
  useSettingsStore,
  useTagsViewStore,
  usePermissionStore,
  useDictStore
}