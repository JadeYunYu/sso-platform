<template>
  <div class="secondary-menu-container">
    <el-scrollbar wrap-class="scrollbar-wrapper">
      <el-menu
        :default-active="activeMenu"
        :default-openeds="defaultOpeneds"
        :background-color="menuBgColor"
        :text-color="menuTextColor"
        :active-text-color="theme"
        :unique-opened="false"
        :collapse-transition="false"
        mode="vertical"
        class="secondary-menu"
      >
        <sidebar-item
          v-for="(child, index) in menuData"
          :key="child.path + index"
          :item="child"
          :base-path="basePath"
        />
      </el-menu>
    </el-scrollbar>
  </div>
</template>

<script setup>
import SidebarItem from './SidebarItem.vue'
import { useSettingsStore } from '@/store/modules'
import { useRoute } from 'vue-router'
import { isExternal } from 'sso-shared/utils/validate'
import { getNormalPath } from 'sso-shared/utils/common'

const props = defineProps({
  // 二级菜单数据
  menuData: {
    type: Array,
    default: () => []
  },
  // 一级菜单路径（作为基础路径）
  basePath: {
    type: String,
    default: ''
  }
})

const route = useRoute()
const settingsStore = useSettingsStore()

const theme = computed(() => settingsStore.theme)

const activeMenu = computed(() => {
  const { meta, path } = route
  return meta.activeMenu || path
})

// 复用 SidebarItem 的 resolvePath 逻辑
function resolvePath(basePath, routePath) {
  if (isExternal(routePath)) {
    return routePath
  }
  if (isExternal(basePath)) {
    return basePath
  }
  if (routePath.startsWith('/')) {
    return getNormalPath(routePath)
  }
  if (basePath.endsWith('/' + routePath) || basePath === '/' + routePath) {
    return getNormalPath(basePath)
  }
  return getNormalPath(basePath + '/' + routePath)
}

// 递归收集所有子菜单路径
function collectSubMenuPaths(items, currentBasePath) {
  const paths = []
  items.forEach(item => {
    if (item.children && item.children.length > 0 && !item.hidden) {
      const fullPath = resolvePath(currentBasePath, item.path)
      paths.push(fullPath)
      // 递归处理子菜单
      const childPaths = collectSubMenuPaths(item.children, fullPath)
      paths.push(...childPaths)
    }
  })
  return paths
}

// 计算默认展开的子菜单路径（所有有 children 的菜单）
const defaultOpeneds = computed(() => {
  return collectSubMenuPaths(props.menuData, props.basePath)
})

// el-menu 需要实际颜色值，不能用 CSS 变量
const menuBgColor = computed(() => {
  if (settingsStore.isDark) return '#141414'
  return settingsStore.sideTheme === 'theme-dark' ? '#304156' : '#ffffff'
})

const menuTextColor = computed(() => {
  if (settingsStore.isDark) return '#ffffff'
  return settingsStore.sideTheme === 'theme-dark' ? '#bfcbd9' : '#303133'
})
</script>

<style lang="scss" scoped>
@use '@/assets/styles/variables.module.scss' as vars;

.secondary-menu-container {
  flex: 1;
  overflow: hidden;

  .el-scrollbar {
    height: 100%;
  }

  .secondary-menu {
    border: none;
    width: 100% !important;
    background: transparent;

    // hover 效果
    :deep(.el-menu-item:hover),
    :deep(.el-sub-menu__title:hover) {
      background-color: var(--menu-hover-bg) !important;
    }

    // 激活状态
    :deep(.el-menu-item.is-active) {
      background-color: var(--menu-hover-bg) !important;
      color: v-bind(theme);
    }
  }
}
</style>