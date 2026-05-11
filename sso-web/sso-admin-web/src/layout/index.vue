<template>
  <!-- 布局路由器：根据设置选择对应布局组件 -->
  <SidebarLayout v-if="layoutType === 'sidebar'" />
  <MixedLayout v-else-if="layoutType === 'mixed'" />
  <TopnavLayout v-else-if="layoutType === 'topnav'" />
  <TopSidebarLayout v-else-if="layoutType === 'topSidebar'" />
  <DualSidebarLayout v-else-if="layoutType === 'dualSidebar'" />
  <SidebarLayout v-else />

  <!-- 设置面板：放在顶层，不受布局切换影响 -->
  <Settings ref="settingsRef" />
</template>

<script setup>
import SidebarLayout from './layouts/SidebarLayout.vue'
import MixedLayout from './layouts/MixedLayout.vue'
import TopnavLayout from './layouts/TopnavLayout.vue'
import TopSidebarLayout from './layouts/TopSidebarLayout.vue'
import DualSidebarLayout from './layouts/DualSidebarLayout.vue'
import Settings from './components/Settings/index.vue'
import { useSettingsStore, useAppStore } from '@/store/modules'
import emitter, { EVENT_TYPES } from 'sso-shared/utils/eventBus'
import { useWindowSize } from '@vueuse/core'

const settingsStore = useSettingsStore()
const layoutType = computed(() => settingsStore.layoutType)

const settingsRef = ref(null)
function openSetting() {
  settingsRef.value?.openSetting()
}

// 监听 eventBus 事件，打开设置面板
emitter.on(EVENT_TYPES.OPEN_SETTINGS, openSetting)

// 监听窗口大小，自动切换设备类型
const { width } = useWindowSize()
const WIDTH = 992

watchEffect(() => {
  const appStore = useAppStore()
  if (width.value - 1 < WIDTH) {
    appStore.toggleDevice('mobile')
    appStore.closeSideBar({ withoutAnimation: true })
  } else {
    appStore.toggleDevice('desktop')
  }
})
</script>