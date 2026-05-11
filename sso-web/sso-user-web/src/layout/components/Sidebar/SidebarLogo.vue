<template>
  <div class="sidebar-logo-container" :class="{ collapsed: collapse }">
    <router-link class="sidebar-logo-link" to="/">
      <img v-if="logo" :src="logo" class="sidebar-logo" />
      <h1 v-if="!collapse" class="sidebar-title">{{ title }}</h1>
    </router-link>
  </div>
</template>

<script setup>
import logo from '@/assets/logo/logo.svg'
import { useSettingsStore } from '@/store/modules'
import variables from '@/assets/styles/variables.module.scss'

defineProps({
  collapse: {
    type: Boolean,
    default: false
  }
})

const title = import.meta.env.VITE_APP_TITLE
const settingsStore = useSettingsStore()
const sideTheme = computed(() => settingsStore.sideTheme)

// 获取Logo背景色
const getLogoBackground = computed(() => {
  if (settingsStore.isDark) {
    return 'var(--sidebar-bg)'
  }
  return sideTheme.value === 'theme-dark' ? variables.menuBg : variables.menuLightBg
})

// 获取Logo文字颜色
const getLogoTextColor = computed(() => {
  if (settingsStore.isDark) {
    return 'var(--sidebar-text)'
  }
  return sideTheme.value === 'theme-dark' ? '#fff' : variables.menuLightText
})
</script>

<style lang="scss" scoped>
@use '@/assets/styles/variables.module.scss' as vars;

.sidebar-logo-container {
  position: relative;
  height: vars.$base-sidebar-logo-height;
  line-height: vars.$base-sidebar-logo-height;
  background: v-bind(getLogoBackground);
  text-align: center;
  overflow: hidden;

  .sidebar-logo-link {
    display: flex;
    align-items: center;
    justify-content: center;
    height: 100%;
    width: 100%;
  }

  .sidebar-logo {
    width: 32px;
    height: 32px;
    vertical-align: middle;
    margin-right: 12px;
    transition: margin 0.3s;
  }

  .sidebar-title {
    display: inline-block;
    margin: 0;
    color: v-bind(getLogoTextColor);
    font-weight: 600;
    font-size: 14px;
    vertical-align: middle;
    white-space: nowrap;
    overflow: hidden;
  }

  &.collapsed {
    .sidebar-logo {
      margin-right: 0;
      width: 36px;
      height: 36px;
    }
  }
}
</style>