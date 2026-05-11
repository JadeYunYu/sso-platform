<template>
  <div class="mixed-layout" :class="{ 'sidebar-collapsed': sidebarCollapsed, 'hideSidebar': sidebarCollapsed, 'content-maximized': contentMaximized }">
    <!-- 移动端遮罩 -->
    <div v-if="isMobile && sidebarOpened" class="mobile-mask" @click="closeSidebar" />

    <!-- 侧边栏：显示当前一级菜单的二级菜单 -->
    <aside v-show="!contentMaximized && hasSecondaryMenu" class="layout-sidebar">
      <Sidebar :show-logo="true" :menu-data="secondaryMenuData" :base-path="activePrimaryRoute?.path || ''" />
    </aside>

    <!-- 主区域 -->
    <div class="layout-main" :class="{ 'has-tags': showTagsView }">
      <!-- 顶部导航栏 -->
      <HeaderBar
        left-type="collapseBtn"
        middle-type="topMenu"
        :show-spacer="true"
        :content-maximized="contentMaximized"
        :active-route="activePrimaryRoute"
        @toggle-sidebar="toggleSidebar"
        @select-primary="handlePrimarySelect"
      />

      <!-- 标签栏 -->
      <TagsView v-if="showTagsView" />

      <!-- 内容区 -->
      <AppMain />
    </div>
  </div>
</template>

<script setup>
import Sidebar from '../components/Sidebar/index.vue'
import HeaderBar from '../components/Header/HeaderBar.vue'
import TagsView from '../components/TagsView/index.vue'
import AppMain from '../components/AppMain.vue'
import { usePrimaryMenu } from '../composables'
import { useAppStore } from '@/store/modules'
import { useSettingsStore } from '@/store/modules'

const appStore = useAppStore()
const settingsStore = useSettingsStore()

// 使用一级菜单管理 composable（启用自动导航）
const {
  activePrimaryRoute,
  secondaryMenuData,
  hasSecondaryMenu,
  handlePrimarySelect
} = usePrimaryMenu({ autoNavigate: true })

const sidebarOpened = computed(() => appStore.sidebar.opened)
const sidebarCollapsed = computed(() => !sidebarOpened.value)
const isMobile = computed(() => appStore.device === 'mobile')
const showTagsView = computed(() => settingsStore.tagsView)
const contentMaximized = computed(() => settingsStore.contentMaximized)

// 切换侧边栏
function toggleSidebar() {
  appStore.toggleSideBar()
}

// 关闭侧边栏
function closeSidebar() {
  appStore.closeSideBar({ withoutAnimation: false })
}
</script>

<style lang="scss" scoped>
.mixed-layout {
  display: flex;
  height: 100vh;
  overflow: hidden;

  // layout-main 需要上下排列（header + tagsView + content）
  .layout-main {
    flex-direction: column;
  }
}
</style>