<template>
  <div class="top-sidebar-layout" :class="{ 'sidebar-collapsed': sidebarCollapsed, 'hideSidebar': sidebarCollapsed, 'content-maximized': contentMaximized }">
    <!-- 顶部导航栏 -->
    <HeaderBar
      left-type="logo"
      middle-type="none"
      :show-spacer="true"
      :always-show="true"
    />

    <!-- 主区域 -->
    <div class="layout-main">
      <!-- 移动端遮罩 -->
      <div v-if="isMobile && sidebarOpened" class="mobile-mask" @click="closeSidebar" />

      <!-- 侧边栏 -->
      <aside v-show="!contentMaximized" class="layout-sidebar">
        <Sidebar :show-logo="false" />
      </aside>

      <!-- 内容区 -->
      <section class="layout-content" :class="{ 'has-tags': showTagsView }">
        <TagsView v-if="showTagsView" />
        <AppMain />
      </section>
    </div>
  </div>
</template>

<script setup>
import HeaderBar from '../components/Header/HeaderBar.vue'
import Sidebar from '../components/Sidebar/index.vue'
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

function closeSidebar() {
  appStore.closeSideBar({ withoutAnimation: false })
}
</script>

<style lang="scss" scoped>
.top-sidebar-layout {
  display: flex;
  flex-direction: column;
  height: 100vh;
  overflow: hidden;
}
</style>