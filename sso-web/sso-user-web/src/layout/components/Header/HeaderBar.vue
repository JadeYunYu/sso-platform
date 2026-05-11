<template>
  <header class="layout-header" v-if="!alwaysShow || !contentMaximized">
    <!-- 左侧区域 -->
    <CollapseBtn v-if="leftType === 'collapseBtn'" :is-active="sidebarOpened" @toggle="emit('toggleSidebar')" />
    <Logo v-else-if="leftType === 'logo'" />

    <!-- 中间区域 -->
    <Breadcrumb v-if="middleType === 'breadcrumb'" />
    <!-- topMenu 模式：flat=true，只显示一级菜单 -->
    <TopnavMenu v-else-if="middleType === 'topMenu'" :flat="true" :active-route="activeRoute" :item-width="85" @select="(r) => emit('selectPrimary', r)" />
    <!-- topnavMenu 模式：完整菜单树，点击跳转 -->
    <TopnavMenu v-else-if="middleType === 'topnavMenu'" />

    <!-- Spacer -->
    <div v-if="showSpacer" class="header-spacer"></div>

    <!-- 右侧区域（固定） -->
    <RightToolbar />
    <UserDropdown />
  </header>
</template>

<script setup>
import CollapseBtn from './CollapseBtn.vue'
import Logo from './Logo.vue'
import Breadcrumb from './Breadcrumb.vue'
import TopnavMenu from './TopnavMenu.vue'
import RightToolbar from './RightToolbar.vue'
import UserDropdown from './UserDropdown.vue'
import { useAppStore } from '@/store/modules'

const props = defineProps({
  // 左侧类型：collapseBtn / logo / none
  leftType: {
    type: String,
    default: 'collapseBtn',
    validator: (v) => ['collapseBtn', 'logo', 'none'].includes(v)
  },
  // 中间类型：breadcrumb / topMenu / topnavMenu / none
  middleType: {
    type: String,
    default: 'breadcrumb',
    validator: (v) => ['breadcrumb', 'topMenu', 'topnavMenu', 'none'].includes(v)
  },
  // 是否显示 spacer
  showSpacer: {
    type: Boolean,
    default: false
  },
  // 内容最大化状态
  contentMaximized: {
    type: Boolean,
    default: false
  },
  // Header 是否始终显示（不受 contentMaximized 控制）
  alwaysShow: {
    type: Boolean,
    default: false
  },
  // 当前激活的一级菜单（TopMenu 需要）
  activeRoute: {
    type: Object,
    default: null
  }
})

const emit = defineEmits(['toggleSidebar', 'selectPrimary'])

const appStore = useAppStore()
const sidebarOpened = computed(() => appStore.sidebar.opened)
</script>