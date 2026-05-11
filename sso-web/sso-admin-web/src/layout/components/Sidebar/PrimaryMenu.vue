<template>
  <div class="primary-menu-container">
    <div
      v-for="(item, index) in processedMenuItems"
      :key="item.resolvedPath + index"
      class="primary-menu-item"
      :class="{ 'is-active': activeMenu === item.resolvedPath }"
      @click="handleSelect(item)"
    >
      <div class="menu-icon">
        <svg-icon :icon-class="item.icon || 'menu'" />
      </div>
      <div class="menu-title">{{ item.title }}</div>
    </div>
  </div>
</template>

<script setup>
import { useSettingsStore } from '@/store/modules'
import usePermissionStore from '@/store/modules/permission'
import { useRouter, useRoute } from 'vue-router'
import { isExternal } from 'sso-shared/utils/validate'
import { getNormalPath } from 'sso-shared/utils/common'

const props = defineProps({
  // 当前激活的一级菜单（由 DualSidebarLayout 传递）
  activeRoute: {
    type: Object,
    default: null
  }
})

const emit = defineEmits(['select'])

const router = useRouter()
const route = useRoute()
const settingsStore = useSettingsStore()
const permissionStore = usePermissionStore()

const sidebarRouters = computed(() => permissionStore.sidebarRouters)
const theme = computed(() => settingsStore.theme)

// 参考 SidebarItem.vue 的逻辑处理菜单
const processedMenuItems = computed(() => {
  const result = []
  for (const routeItem of sidebarRouters.value) {
    if (routeItem.hidden) continue

    // 检查是否只有一个可显示的子菜单
    const showingChildren = routeItem.children?.filter(child => !child.hidden) || []
    const onlyOneChild = {}

    // 判断是否只有一个子菜单需要显示
    const hasOneShowingChild = (() => {
      if (!routeItem.children) {
        return false
      }
      const validChildren = routeItem.children.filter(child => !child.hidden)
      if (validChildren.length === 1) {
        onlyOneChild.value = validChildren[0]
        return true
      }
      if (validChildren.length === 0) {
        onlyOneChild.value = { ...routeItem, path: '', noShowingChildren: true }
        return true
      }
      return false
    })()

    // 只有一个子菜单且不强制显示父级
    if (hasOneShowingChild && (!onlyOneChild.value.children || onlyOneChild.value.noShowingChildren) && !routeItem.alwaysShow) {
      const child = onlyOneChild.value
      const resolvedPath = resolvePath(child.path, routeItem.path)
      result.push({
        resolvedPath,
        icon: child.meta?.icon || routeItem.meta?.icon,
        title: child.meta?.title || routeItem.meta?.title,
        routeItem: routeItem,
        childRouteItem: child
      })
    } else {
      // 多个子菜单或强制显示父级
      result.push({
        resolvedPath: routeItem.path,
        icon: routeItem.meta?.icon,
        title: routeItem.meta?.title,
        routeItem: routeItem,
        childRouteItem: null
      })
    }
  }
  return result
})

// 解析路径（参考 SidebarItem.vue）
function resolvePath(routePath, basePath) {
  if (isExternal(routePath)) {
    return routePath
  }
  if (isExternal(basePath)) {
    return basePath
  }
  // 子菜单路径以 / 开头，直接返回
  if (routePath.startsWith('/')) {
    return getNormalPath(routePath)
  }
  // 拼接路径
  return getNormalPath(basePath + '/' + routePath)
}

// 当前激活的菜单（优先使用外部传入的 activeRoute）
const activeMenu = computed(() => {
  // 如果外部传入了激活的路由，使用它的 path
  if (props.activeRoute) {
    const activePath = props.activeRoute.path
    // 找到对应的 processedMenuItem
    for (const item of processedMenuItems.value) {
      if (item.routeItem === props.activeRoute || item.routeItem.path === activePath) {
        return item.resolvedPath
      }
    }
  }
  // 否则基于当前路由计算
  const currentPath = route.path
  for (const item of processedMenuItems.value) {
    if (currentPath === item.resolvedPath || currentPath.startsWith(item.resolvedPath + '/')) {
      return item.resolvedPath
    }
  }
  return currentPath
})

// 点击一级菜单
function handleSelect(item) {
  emit('select', item.routeItem)
  // 如果没有二级菜单，直接跳转
  if (!item.routeItem.children || item.routeItem.children.filter(c => !c.hidden).length <= 1) {
    router.push(item.resolvedPath)
  }
}
</script>

<style lang="scss" scoped>
@use '@/assets/styles/variables.module.scss' as vars;

.primary-menu-container {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;

  // 隐藏滚动条
  scrollbar-width: none;
  -ms-overflow-style: none;

  &::-webkit-scrollbar {
    display: none;
  }
}

.primary-menu-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 12px 8px;
  cursor: pointer;
  transition: all 0.3s;
  border-radius: 4px;
  margin: 4px 8px;

  .menu-icon {
    .svg-icon {
      font-size: 20px;
      color: var(--sidebar-text);
      transition: color 0.3s;
    }
  }

  .menu-title {
    font-size: 12px;
    color: var(--sidebar-text);
    margin-top: 4px;
    text-align: center;
    line-height: 1.2;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    max-width: 60px;
    transition: color 0.3s;
  }

  &:hover {
    background: var(--menu-hover-bg);

    .svg-icon,
    .menu-title {
      color: v-bind(theme);
    }
  }

  &.is-active {
    background: var(--menu-hover-bg);

    .svg-icon,
    .menu-title {
      color: v-bind(theme);
    }
  }
}
</style>