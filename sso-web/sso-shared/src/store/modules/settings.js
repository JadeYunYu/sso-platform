/**
 * 设置状态 Store
 *
 * 注意：此 store 依赖于应用级的 app.config.js 配置文件
 * 使用时需要在各应用中提供 appConfig 导入
 *
 * 用法示例（在各应用中）：
 * // app.config.js 需要导出以下配置：
 * export const layoutType = 'SidebarLayout'
 * export const sideTheme = 'theme-light'
 * ...
 */
import { useDark, useToggle } from '@vueuse/core'
import cache from '../../utils/cache'

const vueuseIsDark = useDark()
const toggleDark = useToggle(vueuseIsDark)

/**
 * 创建 settings store
 * @param {Object} appConfig - 应用配置对象
 * @returns {Function} useSettingsStore
 */
export function createSettingsStore(appConfig) {
  const { layoutType, sideTheme, showPreferenceButton, tagsView, sidebarLogo, dynamicTitle, theme, footerVisible, footerContent, topMenuMaxItems } = appConfig

  const storageSetting = cache.local.getJSON('layout-setting') || {}

  const useSettingsStore = defineStore('settings', {
    state: () => ({
      title: '',
      theme: storageSetting.theme || theme,
      layoutType: storageSetting.layoutType || layoutType,
      sideTheme: storageSetting.sideTheme || sideTheme,
      showPreferenceButton: showPreferenceButton,
      tagsView: storageSetting.tagsView === undefined ? tagsView : storageSetting.tagsView,
      sidebarLogo: storageSetting.sidebarLogo === undefined ? sidebarLogo : storageSetting.sidebarLogo,
      dynamicTitle: storageSetting.dynamicTitle === undefined ? dynamicTitle : storageSetting.dynamicTitle,
      footerVisible: storageSetting.footerVisible === undefined ? footerVisible : storageSetting.footerVisible,
      footerContent: footerContent,
      topMenuMaxItems: storageSetting.topMenuMaxItems || topMenuMaxItems,
      isDark: storageSetting.isDark === true,
      contentMaximized: false
    }),
    actions: {
      // 修改布局设置
      changeSetting(data) {
        const { key, value } = data
        if (this.hasOwnProperty(key)) {
          this[key] = value
        }
      },
      // 设置网页标题
      setTitle(title) {
        this.title = title
        // 动态修改标题
        if (this.dynamicTitle) {
          document.title = title + ' - ' + appConfig.title
        } else {
          document.title = appConfig.title
        }
      },
      // 切换暗黑模式
      toggleTheme() {
        this.isDark = !this.isDark
        toggleDark()
      },
      // 切换内容最大化模式
      toggleContentMaximized() {
        this.contentMaximized = !this.contentMaximized
      },
      // 设置内容最大化状态
      setContentMaximized(value) {
        this.contentMaximized = value
      }
    }
  })

  // 初始化时同步暗黑模式状态
  if (storageSetting.isDark === true && !vueuseIsDark.value) {
    toggleDark()
  }

  return useSettingsStore
}

export default createSettingsStore