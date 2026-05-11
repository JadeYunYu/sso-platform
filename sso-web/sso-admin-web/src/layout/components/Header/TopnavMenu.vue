<template>
  <el-menu class="topnav-menu" :ellipsis="false" :default-active="computedActiveMenu" :active-text-color="theme" mode="horizontal">
    <sidebar-item
      v-for="(route, index) in topMenus"
      :key="route.path + index"
      :item="route"
      :base-path="route.path"
      :flat="flat"
      @flat-click="handleFlatClick"
    />

    <!-- 更多菜单 -->
    <el-sub-menu index="more" v-if="moreRoutes.length > 0">
      <template #title>
        <el-icon><Memo /></el-icon>
        <span>更多菜单</span>
      </template>
      <sidebar-item
        v-for="(route, index) in moreRoutes"
        :key="route.path + index"
        :item="route"
        :base-path="route.path"
        :flat="flat"
        @flat-click="handleFlatClick"
      />
    </el-sub-menu>
  </el-menu>
</template>

<script setup>
import SidebarItem from '../Sidebar/SidebarItem.vue'
import { useTopMenu } from '../../composables'
import { useSettingsStore } from '@/store/modules'

const props = defineProps({
  // flat 模式：只显示一级菜单标题，不展开子菜单下拉，点击触发事件
  flat: {
    type: Boolean,
    default: false
  },
  // 当前激活的一级菜单（flat 模式下使用）
  activeRoute: {
    type: Object,
    default: null
  },
  // 每个菜单项宽度（用于计算可见数量）
  itemWidth: {
    type: Number,
    default: 100
  }
})

const emit = defineEmits(['select'])

const route = useRoute()
const settingsStore = useSettingsStore()

// 使用顶部菜单 composable
const { allRouters, topMenus, moreRoutes } = useTopMenu({
  itemWidth: props.itemWidth
})

const theme = computed(() => settingsStore.theme)

// 激活菜单计算
const computedActiveMenu = computed(() => {
  // flat 模式：使用外部传入的 activeRoute
  if (props.flat && props.activeRoute) {
    return props.activeRoute.path
  }
  // 默认模式：基于当前路由
  if (props.flat) {
    // flat 模式下也需要基于路由计算激活的一级菜单
    const path = route.path
    for (const r of allRouters.value) {
      const parentPath = r.path
      if (path === parentPath ||
          (parentPath === '' && path.startsWith('/')) ||
          path.startsWith(parentPath + '/')) {
        return r.path
      }
    }
    return path
  }
  // 普通 topnav 模式
  const { meta, path } = route
  return meta.activeMenu || path
})

// flat 模式点击事件
function handleFlatClick(routeItem) {
  emit('select', routeItem)
}
</script>

<style lang="scss">
.topnav-menu.el-menu--horizontal {
  border-bottom: none;

  .el-menu-item {
    padding: 0 10px !important;
  }

  .el-sub-menu {

    .el-sub-menu__title {
      display: flex;
      align-items: center;
      line-height: normal !important;
      min-width: 60px;
      padding: 0 25px 0 10px !important;


      .el-sub-menu__icon-arrow {
        position: absolute;
        right: 10px;
        margin-left: 0;
      }
    }
  }
}
</style>