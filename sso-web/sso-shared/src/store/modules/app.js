import { defineStore } from 'pinia'
import Cookies from 'js-cookie'

/**
 * 应用状态 Store (Setup Store 格式)
 */
const useAppStore = defineStore('app', () => {
  // 侧边栏状态
  const sidebar = ref({
    opened: Cookies.get('sidebarStatus') ? !!+Cookies.get('sidebarStatus') : true,
    withoutAnimation: false,
    hide: false
  })

  // 设备类型
  const device = ref('desktop')

  // 元素尺寸
  const size = ref(Cookies.get('size') || 'default')

  /**
   * 切换侧边栏展开/收起
   * @param {boolean} withoutAnimation 是否禁用动画
   */
  const toggleSideBar = (withoutAnimation) => {
    if (sidebar.value.hide) return

    sidebar.value.opened = !sidebar.value.opened
    sidebar.value.withoutAnimation = withoutAnimation
    Cookies.set('sidebarStatus', sidebar.value.opened ? '1' : '0')
  }

  /**
   * 关闭侧边栏
   * @param {Object} options 配置对象
   */
  const closeSideBar = ({ withoutAnimation }) => {
    Cookies.set('sidebarStatus', '0')
    sidebar.value.opened = false
    sidebar.value.withoutAnimation = withoutAnimation
  }

  /**
   * 切换设备类型
   * @param {string} newDevice 设备类型
   */
  const toggleDevice = (newDevice) => {
    device.value = newDevice
  }

  /**
   * 设置元素尺寸
   * @param {string} newSize 尺寸值
   */
  const setSize = (newSize) => {
    size.value = newSize
    Cookies.set('size', newSize)
  }

  /**
   * 设置侧边栏隐藏状态
   * @param {boolean} status 隐藏状态
   */
  const toggleSideBarHide = (status) => {
    sidebar.value.hide = status
  }

  return {
    sidebar,
    device,
    size,
    toggleSideBar,
    closeSideBar,
    toggleDevice,
    setSize,
    toggleSideBarHide
  }
})

export default useAppStore