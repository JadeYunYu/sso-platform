<template>
  <div v-if="!item.hidden">
    <!-- flat 模式：只显示一级菜单，不展开子菜单下拉 -->
    <template v-if="flat">
      <el-menu-item :index="resolvePath(item.path)" @click="handleFlatClick">
        <svg-icon :icon-class="flatIcon"/>
        <template #title><span class="menu-title" :title="hasTitle(flatTitle)">{{ flatTitle }}</span></template>
      </el-menu-item>
    </template>

    <!-- normal 模式：完整菜单树，支持单子菜单智能显示和子菜单下拉 -->
    <template v-else>
      <template v-if="hasOneShowingChild(item.children, item) && (!onlyOneChild.children || onlyOneChild.noShowingChildren) && !item.alwaysShow">
        <app-link v-if="onlyOneChild.meta" :to="resolvePath(onlyOneChild.path, onlyOneChild.query)">
          <el-menu-item :index="resolvePath(onlyOneChild.path)" :class="{ 'submenu-title-noDropdown': !isNest }">
            <svg-icon :icon-class="onlyOneChild.meta.icon || (item.meta && item.meta.icon)"/>
            <template #title><span class="menu-title" :title="hasTitle(onlyOneChild.meta.title)">{{ onlyOneChild.meta.title }}</span></template>
          </el-menu-item>
        </app-link>
      </template>

      <el-sub-menu v-else ref="subMenu" :index="resolvePath(item.path)" teleported>
        <template v-if="item.meta" #title>
          <svg-icon :icon-class="item.meta && item.meta.icon" />
          <span class="menu-title" :title="hasTitle(item.meta.title)">{{ item.meta.title }}</span>
        </template>

        <sidebar-item
          v-for="(child, index) in item.children"
          :key="child.path + index"
          :is-nest="true"
          :item="child"
          :base-path="itemFullPath"
          class="nest-menu"
        />
      </el-sub-menu>
    </template>
  </div>
</template>

<script setup>
import { isExternal } from 'sso-shared/utils/validate'
import AppLink from './Link'
import { getNormalPath } from 'sso-shared/utils/common'

const props = defineProps({
  // route object
  item: {
    type: Object,
    required: true
  },
  isNest: {
    type: Boolean,
    default: false
  },
  basePath: {
    type: String,
    default: ''
  },
  // flat 模式：只显示一级菜单标题，不展开子菜单下拉，点击触发事件
  flat: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['flat-click'])

const onlyOneChild = ref({})

// 当前 item 的完整路径（用于递归子菜单的 basePath）
const itemFullPath = computed(() => resolvePath(props.item.path))

// flat 模式下显示的图标和标题（智能处理无 meta 的容器菜单）
const flatIcon = computed(() => {
  if (props.item.meta?.icon) return props.item.meta.icon
  // 如果只有一个子菜单，使用子菜单的图标
  const showingChildren = (props.item.children || []).filter(c => !c.hidden)
  if (showingChildren.length === 1 && showingChildren[0].meta?.icon) {
    return showingChildren[0].meta.icon
  }
  return 'menu'
})

const flatTitle = computed(() => {
  if (props.item.meta?.title) return props.item.meta.title
  // 如果只有一个子菜单，使用子菜单的标题
  const showingChildren = (props.item.children || []).filter(c => !c.hidden)
  if (showingChildren.length === 1 && showingChildren[0].meta?.title) {
    return showingChildren[0].meta.title
  }
  return ''
})

// flat 模式点击事件
function handleFlatClick() {
  emit('flat-click', props.item)
}

function hasOneShowingChild(children = [], parent) {
  if (!children) {
    children = []
  }
  const showingChildren = children.filter(item => {
    if (item.hidden) {
      return false
    }
    onlyOneChild.value = item
    return true
  })

  // When there is only one child router, the child router is displayed by default
  if (showingChildren.length === 1) {
    return true
  }

  // Show parent if there are no child router to display
  // 保留 parent 的 path，不要置为空字符串
  if (showingChildren.length === 0) {
    onlyOneChild.value = { ...parent, noShowingChildren: true }
    return true
  }

  return false
}

function resolvePath(routePath, routeQuery) {
  if (isExternal(routePath)) {
    return routePath
  }
  if (isExternal(props.basePath)) {
    return props.basePath
  }
  // 如果 routePath 是绝对路径（以 / 开头），直接返回
  if (routePath.startsWith('/')) {
    if (routeQuery) {
      let query = JSON.parse(routeQuery)
      return { path: getNormalPath(routePath), query: query }
    }
    return getNormalPath(routePath)
  }
  // 如果 basePath 已经包含 routePath，避免重复拼接
  if (props.basePath.endsWith('/' + routePath) || props.basePath === '/' + routePath) {
    if (routeQuery) {
      let query = JSON.parse(routeQuery)
      return { path: getNormalPath(props.basePath), query: query }
    }
    return getNormalPath(props.basePath)
  }
  // 正常拼接
  if (routeQuery) {
    let query = JSON.parse(routeQuery)
    return { path: getNormalPath(props.basePath + '/' + routePath), query: query }
  }
  return getNormalPath(props.basePath + '/' + routePath)
}

function hasTitle(title){
  if (title.length > 5) {
    return title
  } else {
    return ""
  }
}
</script>
