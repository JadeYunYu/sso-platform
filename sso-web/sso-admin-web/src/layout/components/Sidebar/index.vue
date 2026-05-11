<template>
  <div class="sidebar-container" :class="{ collapsed: isCollapse, 'no-logo': !showLogo }">
    <!-- Logo（仅 SidebarLayout/MixedLayout 使用） -->
    <sidebar-logo v-if="showLogo" :collapse="isCollapse" />

    <!-- 菜单 -->
    <el-scrollbar wrap-class="scrollbar-wrapper">
      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        :background-color="menuBgColor"
        :text-color="menuTextColor"
        :active-text-color="theme"
        :unique-opened="true"
        :collapse-transition="false"
        mode="vertical"
      >
        <sidebar-item
          v-for="(route, index) in menuData"
          :key="route.path + index"
          :item="route"
          :base-path="basePath"
        />
      </el-menu>
    </el-scrollbar>
  </div>
</template>

<script setup>
import SidebarLogo from './SidebarLogo.vue'
import SidebarItem from './SidebarItem.vue'
import { useAppStore } from '@/store/modules'
import { useSettingsStore } from '@/store/modules'
import usePermissionStore from '@/store/modules/permission'

const props = defineProps({
  showLogo: {
    type: Boolean,
    default: true
  },
  // 外部传入的菜单数据（可选，不传则使用 store 数据）
  menuData: {
    type: Array,
    default: null
  },
  // 外部传入的基础路径（可选，默认为根路径 '/'）
  basePath: {
    type: String,
    default: '/'
  }
})

const route = useRoute()
const appStore = useAppStore()
const settingsStore = useSettingsStore()
const permissionStore = usePermissionStore()

// 如果外部传入菜单数据则使用，否则从 store 获取
const sidebarRouters = computed(() => permissionStore.sidebarRouters)
const menuData = computed(() => props.menuData || sidebarRouters.value)
const isCollapse = computed(() => !appStore.sidebar.opened)
const theme = computed(() => settingsStore.theme)

const activeMenu = computed(() => {
  const { meta, path } = route
  return meta.activeMenu || path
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
.sidebar-container {
  // 组件特有的样式 - hover 效果和激活状态使用主题色
  :deep(.el-menu-item.is-active) {
    color: v-bind(theme);
  }
}
</style>