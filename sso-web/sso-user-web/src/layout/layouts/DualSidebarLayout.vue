<template>
  <div class="dual-sidebar-layout" :class="{ 'content-maximized': contentMaximized }">
    <!-- 一级侧边栏：一级菜单 -->
    <aside v-show="!contentMaximized" class="primary-sidebar">
      <SidebarLogo :collapse="true" />
      <PrimaryMenu :active-route="activePrimaryRoute" @select="handlePrimarySelect" />
    </aside>

    <!-- 二级侧边栏：二级及以下菜单（仅当有子菜单时显示） -->
    <aside v-show="!contentMaximized && hasSecondaryMenu" class="secondary-sidebar">
      <div class="sidebar-title">{{ title }}</div>
      <SecondaryMenu :menu-data="secondaryMenuData" :base-path="activePrimaryRoute?.path || ''" />
    </aside>

    <!-- 内容区 -->
    <div class="layout-content" :class="{ 'has-tags': showTagsView }">
      <!-- 顶部导航栏 -->
      <HeaderBar
        left-type="none"
        middle-type="breadcrumb"
        :content-maximized="contentMaximized"
      />

      <!-- 标签栏 -->
      <TagsView v-if="showTagsView" />

      <!-- 内容主体 -->
      <AppMain />
    </div>
  </div>
</template>

<script setup>
import SidebarLogo from '../components/Sidebar/SidebarLogo.vue'
import PrimaryMenu from '../components/Sidebar/PrimaryMenu.vue'
import SecondaryMenu from '../components/Sidebar/SecondaryMenu.vue'
import HeaderBar from '../components/Header/HeaderBar.vue'
import { usePrimaryMenu } from '../composables'

const title = import.meta.env.VITE_APP_TITLE
import TagsView from '../components/TagsView/index.vue'
import AppMain from '../components/AppMain.vue'
import { useSettingsStore } from '@/store/modules'

const settingsStore = useSettingsStore()

// 使用一级菜单管理 composable（不启用自动导航）
const {
  activePrimaryRoute,
  secondaryMenuData,
  hasSecondaryMenu,
  handlePrimarySelect
} = usePrimaryMenu({ autoNavigate: false })

const showTagsView = computed(() => settingsStore.tagsView)
const contentMaximized = computed(() => settingsStore.contentMaximized)
</script>

<style lang="scss" scoped>
@use '@/assets/styles/variables.module.scss' as vars;

.dual-sidebar-layout {
  display: flex;
  height: 100vh;
  overflow: hidden;
}

// 一级侧边栏（特有样式）
.primary-sidebar {
  width: 90px;
  flex-shrink: 0;
  background: var(--sidebar-bg);
  display: flex;
  flex-direction: column;
  position: relative;
  border-right: 1px solid var(--border-color);

  // 覆盖全局 aside 样式
  padding: 0 !important;
  margin: 0 !important;
  border-radius: 0 !important;

  // 渐变阴影分隔
  &::after {
    content: '';
    position: absolute;
    top: 0;
    right: -6px;
    bottom: 0;
    width: 6px;
    background: linear-gradient(to right, var(--border-shadow), transparent);
    pointer-events: none;
    z-index: 1;
  }
}

// 二级侧边栏（特有样式）
.secondary-sidebar {
  width: vars.$base-sidebar-width;
  flex-shrink: 0;
  background: var(--sidebar-bg);
  display: flex;
  flex-direction: column;
  position: relative;
  border-right: 1px solid var(--border-color);

  // 覆盖全局 aside 样式
  padding: 0 !important;
  margin: 0 !important;
  border-radius: 0 !important;

  // 渐变阴影分隔
  &::after {
    content: '';
    position: absolute;
    top: 0;
    right: -6px;
    bottom: 0;
    width: 6px;
    background: linear-gradient(to right, var(--border-shadow), transparent);
    pointer-events: none;
    z-index: 1;
  }

  .sidebar-title {
    height: vars.$base-sidebar-logo-height;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 14px;
    font-weight: 600;
    color: var(--sidebar-text);
    border-bottom: 1px solid var(--border-color);
  }
}

// 内容最大化模式（特有样式）
.dual-sidebar-layout.content-maximized {
  .layout-content {
    width: 100%;
  }
}
</style>