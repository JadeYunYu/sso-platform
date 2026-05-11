<template>
  <div class="topnav-layout">
    <!-- 顶部导航栏 -->
    <HeaderBar
      left-type="logo"
      middle-type="topnavMenu"
      :show-spacer="true"
      :always-show="true"
    />

    <!-- 主区域 -->
    <div class="layout-main" :class="{ 'has-tags': showTagsView }">
      <!-- 标签栏 -->
      <TagsView v-if="showTagsView" />

      <!-- 内容区 -->
      <AppMain />
    </div>
  </div>
</template>

<script setup>
import HeaderBar from '../components/Header/HeaderBar.vue'
import TagsView from '../components/TagsView/index.vue'
import AppMain from '../components/AppMain.vue'
import { useSettingsStore } from '@/store/modules'

const settingsStore = useSettingsStore()

const showTagsView = computed(() => settingsStore.tagsView)
</script>

<style lang="scss" scoped>
.topnav-layout {
  display: flex;
  flex-direction: column;
  height: 100vh;
  overflow: hidden;

  // layout-main 需要上下排列（tagsView + content）
  .layout-main {
    flex-direction: column;
  }
}
</style>