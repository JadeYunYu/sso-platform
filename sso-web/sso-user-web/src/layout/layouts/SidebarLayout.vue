<template>
  <div class="sidebar-layout" :class="{ 'sidebar-collapsed': sidebarCollapsed, 'hideSidebar': sidebarCollapsed, 'content-maximized': contentMaximized }">
    <!-- 移动端遮罩 -->
    <div v-if="isMobile && sidebarOpened" class="mobile-mask" @click="closeSidebar" />

    <!-- 侧边栏 -->
    <aside v-show="!contentMaximized" class="layout-sidebar">
      <Sidebar :show-logo="true" />
    </aside>

    <!-- 主区域 -->
    <div class="layout-main" :class="{ 'has-tags': showTagsView }">
      <!-- 顶部导航栏 -->
      <HeaderBar
        left-type="collapseBtn"
        middle-type="breadcrumb"
        :content-maximized="contentMaximized"
        @toggle-sidebar="toggleSidebar"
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
import { useAppStore } from '@/store/modules'
import { useSettingsStore } from '@/store/modules'

const appStore = useAppStore()
const settingsStore = useSettingsStore()

const sidebarOpened = computed(() => appStore.sidebar.opened)
const sidebarCollapsed = computed(() => !sidebarOpened.value)
const isMobile = computed(() => appStore.device === 'mobile')
const showTagsView = computed(() => settingsStore.tagsView)
const contentMaximized = computed(() => settingsStore.contentMaximized)

function toggleSidebar() {
  appStore.toggleSideBar()
}

function closeSidebar() {
  appStore.closeSideBar({ withoutAnimation: false })
}
</script>

<style lang="scss" scoped>
.sidebar-layout {
  display: flex;
  height: 100vh;
  overflow: hidden;

  // layout-main 需要上下排列（header + content）
  .layout-main {
    flex-direction: column;
  }
}
</style>