<template>
  <div ref="containerRef" id="tags-view-container" class="tags-view-container">
    <scroll-pane ref="scrollPaneRef" class="tags-view-wrapper" @scroll="handleScroll">
      <template v-for="(tag, index) in visitedViews" :key="tag.path">
        <router-link
          :data-path="tag.path"
          :class="{ 'active': isActive(tag), 'is-locked': isLocked(tag) }"
          :to="{ path: tag.path, query: tag.query, fullPath: tag.fullPath }"
          class="tags-view-item"
          @click.middle="!isAffix(tag) && !isLocked(tag) ? closeSelectedTag(tag) : ''"
          @contextmenu.prevent="openMenu(tag, $event)"
        >
          <svg-icon v-if="tag.meta && tag.meta.icon && tag.meta.icon !== '#'" :icon-class="tag.meta.icon" />
          {{ tag.title }}
          <!-- 锁定图标 -->
          <lock v-if="isLocked(tag)" class="el-icon-lock" style="width: 1em; height: 1em; vertical-align: middle;" />
          <!-- 关闭按钮 -->
          <span v-if="!isAffix(tag) && !isLocked(tag)" @click.prevent.stop="closeSelectedTag(tag)">
            <close class="el-icon-close" style="width: 1em; height: 1em;vertical-align: middle;" />
          </span>
        </router-link>
        <span
          v-if="shouldShowDivider(index)"
          class="tags-view-divider"
        ></span>
      </template>
    </scroll-pane>
    <!-- 右侧操作按钮 -->
    <div class="tags-view-actions">
      <el-tooltip content="刷新当前页面" placement="bottom">
        <span class="action-btn" @click="refreshCurrentTag">
          <refresh style="width: 16px; height: 16px;" />
        </span>
      </el-tooltip>
      <el-tooltip :content="contentMaximized ? '退出全屏' : '全屏当前页面'" placement="bottom">
        <span class="action-btn" @click="toggleContentMaximized">
          <full-screen v-if="!contentMaximized" style="width: 16px; height: 16px;" />
          <aim v-else style="width: 16px; height: 16px;" />
        </span>
      </el-tooltip>
    </div>
    <ContextMenu ref="contextMenuRef" :items="menuItems" />
  </div>
</template>

<script setup>
import { Close, RefreshRight, CircleClose, Back, Right, Refresh, FullScreen, Aim, Lock, Unlock } from '@element-plus/icons-vue'
import ScrollPane from './ScrollPane'
import { ContextMenu } from 'sso-shared/components'
import { getNormalPath } from 'sso-shared/utils/common'
import { useTagsViewStore } from '@/store/modules'
import { useSettingsStore } from '@/store/modules'
import usePermissionStore from '@/store/modules/permission'

const contextMenuRef = ref(null)
const selectedTag = ref({})
const affixTags = ref([])
const scrollPaneRef = ref(null)
const containerRef = ref(null)

import { useTab } from '@/composables'

const tab = useTab()
const route = useRoute()
const router = useRouter()

const settingsStore = useSettingsStore()
const visitedViews = computed(() => useTagsViewStore().visitedViews)
const routes = computed(() => usePermissionStore().routes)
const theme = computed(() => settingsStore.theme)
const contentMaximized = computed(() => settingsStore.contentMaximized)

// 右键菜单项配置
const menuItems = computed(() => {
  const tag = selectedTag.value
  const locked = isLocked(tag)
  return [
    {
      icon: RefreshRight,
      label: '刷新页面',
      handler: () => refreshSelectedTag(tag)
    },
    {
      divided: true
    },
    {
      icon: Lock,
      label: '锁定',
      visible: !locked,
      handler: () => toggleTagLock(tag, true)
    },
    {
      icon: Unlock,
      label: '解锁',
      visible: locked,
      handler: () => toggleTagLock(tag, false)
    },
    {
      divided: true
    },
    {
      icon: Close,
      label: '关闭当前',
      visible: !isAffix(tag) && !locked,
      handler: () => closeSelectedTag(tag)
    },
    {
      icon: CircleClose,
      label: '关闭其他',
      handler: () => closeOthersTags()
    },
    {
      icon: Back,
      label: '关闭左侧',
      visible: !isFirstView(),
      handler: () => closeLeftTags()
    },
    {
      icon: Right,
      label: '关闭右侧',
      visible: !isLastView(),
      handler: () => closeRightTags()
    },
    {
      divided: true
    },
    {
      icon: CircleClose,
      label: '全部关闭',
      handler: () => closeAllTags(tag)
    }
  ]
})

// ESC键退出全屏
onMounted(() => {
  document.addEventListener('keydown', handleKeyDown)
})

onUnmounted(() => {
  document.removeEventListener('keydown', handleKeyDown)
})

function handleKeyDown(e) {
  if (e.key === 'Escape' && contentMaximized.value) {
    settingsStore.setContentMaximized(false)
  }
}

watch(route, () => {
  addTags()
  moveToCurrentTag()
})

// 监听 routes 加载完成后初始化 tags
watch(routes, (newRoutes) => {
  if (newRoutes && newRoutes.length > 0) {
    initTags()
  }
}, { immediate: true })

onMounted(() => {
  addTags()
})

function isActive(r) {
  return r.path === route.path
}

function isAffix(tag) {
  return tag.meta && tag.meta.affix
}

function isLocked(tag) {
  return tag.meta?.locked === true
}

// 切换标签锁定状态
function toggleTagLock(tag, locked) {
  useTagsViewStore().setTagLocked(tag, locked)
}

function shouldShowDivider(index) {
  if (index >= visitedViews.value.length - 1) return false
  if (isActive(visitedViews.value[index])) return false
  if (isActive(visitedViews.value[index + 1])) return false
  return true
}

function isFirstView() {
  try {
    return selectedTag.value.fullPath === '/index' || selectedTag.value.fullPath === visitedViews.value[1].fullPath
  } catch (err) {
    return false
  }
}

function isLastView() {
  try {
    return selectedTag.value.fullPath === visitedViews.value[visitedViews.value.length - 1].fullPath
  } catch (err) {
    return false
  }
}

function filterAffixTags(routes, basePath = '') {
  let tags = []
  if (!routes || !Array.isArray(routes)) {
    return tags
  }
  routes.forEach(route => {
    if (route.meta && route.meta.affix) {
      const tagPath = getNormalPath(basePath + '/' + route.path)
      tags.push({
        fullPath: tagPath,
        path: tagPath,
        name: route.name,
        meta: { ...route.meta }
      })
    }
    if (route.children) {
      const tempTags = filterAffixTags(route.children, route.path)
      if (tempTags.length >= 1) {
        tags = [...tags, ...tempTags]
      }
    }
  })
  return tags
}

function initTags() {
  // 确保 routes 已加载
  if (!routes.value || routes.value.length === 0) {
    return
  }
  const res = filterAffixTags(routes.value)
  affixTags.value = res
  for (const tag of res) {
    if (tag.name) {
      useTagsViewStore().addVisitedView(tag)
    }
  }
}

function addTags() {
  const { name } = route
  if (name) {
    useTagsViewStore().addView(route)
  }
}

function moveToCurrentTag() {
  nextTick(() => {
    for (const r of visitedViews.value) {
      if (r.path === route.path) {
        scrollPaneRef.value.moveToTarget(r)
        if (r.fullPath !== route.fullPath) {
          useTagsViewStore().updateVisitedView(route)
        }
      }
    }
  })
}

function refreshSelectedTag(view) {
  tab.refreshPage(view)
  if (route.meta.link) {
    useTagsViewStore().delIframeView(route)
  }
}

function closeSelectedTag(view) {
  tab.closePage(view).then(({ visitedViews }) => {
    if (isActive(view)) {
      toLastView(visitedViews, view)
    }
  })
}

function closeRightTags() {
  tab.closeRightPage(selectedTag.value).then(visitedViews => {
    if (!visitedViews.find(i => i.fullPath === route.fullPath)) {
      toLastView(visitedViews)
    }
  })
}

function closeLeftTags() {
  tab.closeLeftPage(selectedTag.value).then(visitedViews => {
    if (!visitedViews.find(i => i.fullPath === route.fullPath)) {
      toLastView(visitedViews)
    }
  })
}

function closeOthersTags() {
  router.push(selectedTag.value).catch(() => { })
  tab.closeOtherPage(selectedTag.value).then(() => {
    moveToCurrentTag()
  })
}

function closeAllTags(view) {
  tab.closeAllPage().then(({ visitedViews }) => {
    if (affixTags.value.some(tag => tag.path === route.path)) {
      return
    }
    toLastView(visitedViews, view)
  })
}

function toLastView(visitedViews, view) {
  const latestView = visitedViews.slice(-1)[0]
  if (latestView) {
    router.push(latestView.fullPath)
  } else {
    if (view.name === 'Dashboard') {
      router.replace({ path: '/redirect' + view.fullPath })
    } else {
      router.push('/')
    }
  }
}

function openMenu(tag, e) {
  const rect = containerRef.value.getBoundingClientRect()
  selectedTag.value = tag
  contextMenuRef.value?.show(e, rect)
}

function handleScroll() {
  contextMenuRef.value?.close()
}

// 刷新当前激活的标签页
function refreshCurrentTag() {
  const currentTag = visitedViews.value.find(tag => isActive(tag))
  if (currentTag) {
    refreshSelectedTag(currentTag)
  }
}

// 切换内容最大化
function toggleContentMaximized() {
  settingsStore.toggleContentMaximized()
}
</script>

<style lang="scss" scoped>
.tags-view-container {
  height: 40px;
  width: 100%;
  background: var(--tags-bg, #fff);
  display: flex;
  align-items: flex-end;
  padding: 0 12px 0 8px;
  user-select: none;
  position: relative;
  border-bottom: 1px solid var(--border-color);
  box-shadow: 0 1px 4px var(--border-shadow);

  .tags-view-wrapper {
    display: flex;
    align-items: flex-end;
    height: 100%;

    .tags-view-item {
      position: relative;
      cursor: pointer;
      height: 40px;
      line-height: 40px;
      color: var(--tags-item-text);
      background: transparent;
      padding: 0 14px;
      font-size: 13px;
      margin-right: -2px;
      display: inline-flex;
      align-items: center;
      gap: 8px;
      border-radius: 8px 8px 0 0;
      border: 1px solid transparent;
      border-bottom: none;
      transition: all 0.2s ease;
      min-width: fit-content;
      max-width: 200px;

      &::before, &::after {
        content: '';
        position: absolute;
        width: 10px;
        height: 10px;
        bottom: 0;
      }

      &::before {
        left: -10px;
      }

      &::after {
        right: -10px;
      }

      .el-icon-close {
        opacity: 0.7;
        margin-left: 4px;
      }

      .el-icon-lock {
        opacity: 0.6;
        margin-left: 4px;
        color: var(--el-color-warning);
      }

      &.is-locked {
        .el-icon-lock {
          opacity: 0.8;
        }
      }

      &:hover .el-icon-close {
        opacity: 1;
      }

      &:first-of-type {
        margin-left: 4px;
      }

      &:last-of-type {
        margin-right: 8px;
      }

      &:not(.active) {
        &:hover {
          background: var(--tags-item-hover);
          color: var(--el-text-color-primary);
        }
      }

      &.active {
        background: var(--tags-item-bg);
        color: var(--el-color-primary);
        border-color: var(--tags-item-bg);
        border-bottom-color: var(--tags-item-bg);
        box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
        z-index: 10;
        height: 40px;
        line-height: 40px;
        padding: 0 16px;
        border-radius: 8px 8px 0 0;

        &::before {
          background: radial-gradient(
            circle at 0 0 ,
            transparent 10px,
            var(--tags-item-bg) 10px
          );
        }

        &::after {
          background: radial-gradient(
            circle at 100% 0 ,
            transparent 10px,
            var(--tags-item-bg) 10px
          );
        }

        .el-icon-close {
          opacity: 1;
          color: var(--el-color-primary);
        }

        .el-icon-close:hover {
          background: var(--tags-close-hover);
        }
      }
    }
  }

  .tags-view-divider {
    width: 1px;
    height: 14px;
    margin: 0 4px;
    align-self: center;
    flex-shrink: 0;
    transition: background-color 0.2s ease;
    background-color:  var(--tags-divider-bg);
  }

  .tags-view-actions {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-left: auto;
    padding-left: 12px;
    height: 100%;

    .action-btn {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 28px;
      height: 28px;
      border-radius: 4px;
      cursor: pointer;
      color: var(--tags-item-text);
      transition: all 0.2s ease;

      &:hover {
        background: var(--tags-item-hover);
        color: var(--el-text-color-primary);
      }
    }
  }

  .tags-view-item.active.has-icon::before {
    content: none !important;
  }
}
</style>

<style lang="scss">
// Chrome style close button
.tags-view-wrapper {
  .tags-view-item {
    .el-icon-close {
      width: 18px;
      height: 18px;
      border-radius: 50%;
      text-align: center;
      transition: all 0.15s ease;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      padding: 1px;

      &:before {
        font-size: 12px;
      }

      &:hover {
        background: var(--tags-close-hover);
        color: var(--el-text-color-primary);
      }
    }
  }
}
</style>