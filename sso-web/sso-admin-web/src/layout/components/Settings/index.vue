<template>
  <el-drawer v-model="showSettings" title="偏好设置" direction="rtl" size="350px">
    <h3 class="drawer-title">布局选择</h3>
    <!-- 布局模式选择 -->
    <div class="nav-wrap">
      <div class="layout-item" @click="handleLayoutType('sidebar')" :class="{ activeItem: layoutType === 'sidebar' }">
        <div class="item sidebar">
          <b></b><b></b>
        </div>
        <span class="layout-name">侧边菜单</span>
      </div>

      <div class="layout-item" @click="handleLayoutType('mixed')" :class="{ activeItem: layoutType === 'mixed' }">
        <div class="item mixed">
          <b></b><b></b>
        </div>
        <span class="layout-name">混合菜单</span>
      </div>

      <div class="layout-item" @click="handleLayoutType('topnav')" :class="{ activeItem: layoutType === 'topnav' }">
        <div class="item topnav">
          <b></b><b></b>
        </div>
        <span class="layout-name">顶部菜单</span>
      </div>

      <div class="layout-item" @click="handleLayoutType('topSidebar')" :class="{ activeItem: layoutType === 'topSidebar' }">
        <div class="item topSidebar">
          <b></b><b></b>
        </div>
        <span class="layout-name">顶侧组合</span>
      </div>

      <div class="layout-item" @click="handleLayoutType('dualSidebar')" :class="{ activeItem: layoutType === 'dualSidebar' }">
        <div class="item dualSidebar">
          <b></b><b></b><b></b>
        </div>
        <span class="layout-name">双栏侧边</span>
      </div>
    </div>

    <el-divider />

    <h3 class="drawer-title">主题配置</h3>

    <div class="drawer-item">
      <span>主题颜色</span>
      <span class="comp-style">
        <el-color-picker v-model="settingsStore.theme" :predefine="predefineColors" @change="themeChange" />
      </span>
    </div>

    <div class="drawer-item">
      <span>暗黑模式</span>
      <span class="comp-style">
        <el-switch :model-value="settingsStore.isDark" @change="settingsStore.toggleTheme" class="drawer-switch" />
      </span>
    </div>

    <el-divider />

    <h3 class="drawer-title">系统配置</h3>

    <div class="drawer-item">
      <span>开启 Tags-Views</span>
      <span class="comp-style">
        <el-switch v-model="settingsStore.tagsView" class="drawer-switch" />
      </span>
    </div>

    <div class="drawer-item">
      <span>显示 Logo</span>
      <span class="comp-style">
        <el-switch v-model="settingsStore.sidebarLogo" class="drawer-switch" />
      </span>
    </div>

    <div class="drawer-item">
      <span>动态标题</span>
      <span class="comp-style">
        <el-switch v-model="settingsStore.dynamicTitle" @change="dynamicTitleChange" class="drawer-switch" />
      </span>
    </div>

    <div class="drawer-item">
      <span>底部版权</span>
      <span class="comp-style">
        <el-switch v-model="settingsStore.footerVisible" class="drawer-switch" />
      </span>
    </div>

    <div class="drawer-item">
      <span>顶部菜单最大数量</span>
      <span class="comp-style">
        <el-input-number v-model="settingsStore.topMenuMaxItems" :min="4" :max="15" size="small" style="width: 100px" />
      </span>
    </div>

    <el-divider />

    <el-button type="primary" plain icon="DocumentAdd" @click="saveSetting">保存配置</el-button>
    <el-button plain icon="Refresh" @click="resetSetting">重置配置</el-button>
  </el-drawer>
</template>

<script setup>
import { useAppStore, useSettingsStore, usePermissionStore } from '@/store/modules'
import { handleThemeStyle } from '@/utils/theme'
import { useMessage } from '@/composables'
import cache from 'sso-shared/utils/cache'

const message = useMessage()
const appStore = useAppStore()
const settingsStore = useSettingsStore()
const permissionStore = usePermissionStore()

const showSettings = ref(false)
const layoutType = computed(() => settingsStore.layoutType)

// 预定义主题颜色
const predefineColors = ref([
  '#409EFF',
  '#1890ff',
  '#304156',
  '#11a0f8',
  '#13c2c2',
  '#6957c7',
  '#f5222d',
  '#faad14',
  '#52c41a'
])

function themeChange(color) {
  settingsStore.theme = color
  handleThemeStyle(color)
}

function dynamicTitleChange() {
  settingsStore.setTitle(settingsStore.title)
}

function handleLayoutType(type) {
  settingsStore.layoutType = type

  // 根据布局类型调整侧边栏状态
  if (type === 'topnav') {
    appStore.sidebar.opened = false
    appStore.toggleSideBarHide(true)
    permissionStore.setSidebarRouters(permissionStore.defaultRoutes)
  } else {
    appStore.sidebar.opened = true
    appStore.toggleSideBarHide(false)
    if (type === 'sidebar' || type === 'topSidebar') {
      permissionStore.setSidebarRouters(permissionStore.defaultRoutes)
    }
  }
}

function saveSetting() {
  message.loading("正在保存到本地，请稍候...")
  const layoutSetting = {
    layoutType: settingsStore.layoutType,
    tagsView: settingsStore.tagsView,
    sidebarLogo: settingsStore.sidebarLogo,
    dynamicTitle: settingsStore.dynamicTitle,
    footerVisible: settingsStore.footerVisible,
    topMenuMaxItems: settingsStore.topMenuMaxItems,
    sideTheme: settingsStore.sideTheme,
    theme: settingsStore.theme,
    isDark: settingsStore.isDark
  }
  cache.local.setJSON('layout-setting', layoutSetting)
  setTimeout(() => {
    message.closeLoading()
    showSettings.value = false
  }, 500)
}

function resetSetting() {
  message.loading("正在清除设置缓存并刷新，请稍候...")
  cache.local.remove('layout-setting')
  setTimeout(() => window.location.reload(), 1000)
}

function openSetting() {
  showSettings.value = true
}

defineExpose({
  openSetting
})
</script>

<style lang='scss' scoped>
.drawer-title {
  color: var(--el-text-color-primary);
  font-size: 14px;
  font-weight: 600;
  margin: 0 0 8px 0;
}

.drawer-item {
  color: var(--el-text-color-regular);
  padding: 12px 0;
  font-size: 14px;

  .comp-style {
    float: right;
    margin: -3px 8px 0px 0px;
  }
}

.nav-wrap {
  display: flex;
  justify-content: flex-start;
  align-items: flex-start;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 4px;
  margin-bottom: 20px;

  .layout-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    cursor: pointer;
    transition: all 0.2s;

    &:hover .item {
      box-shadow: 0 2px 12px rgba(64, 158, 255, 0.2);
    }

    &.activeItem .item {
      border: 2px solid var(--el-color-primary) !important;
      box-shadow: 0 4px 12px rgba(64, 158, 255, 0.35);
    }

    .layout-name {
      font-size: 12px;
      color: var(--el-text-color-regular);
      margin-top: 8px;
    }

    &.activeItem .layout-name {
      color: var(--el-color-primary);
      font-weight: 500;
    }
  }

  .item {
    position: relative;
    width: 88px;
    height: 56px;
    border-radius: 6px;
    background: var(--menu-hover-bg);
    border: 2px solid transparent;
    transition: all 0.2s;
  }

  // 侧边菜单布局
  .sidebar {
    b:first-child {
      display: block;
      height: 28%;
      background: #fff;
      border-radius: 6px 6px 0 0;
    }
    b:last-child {
      width: 28%;
      background: #91caff;
      position: absolute;
      height: 100%;
      top: 0;
      border-radius: 6px 0 0 6px;
    }
  }

  // 混合布局
  .mixed {
    b:first-child {
      display: block;
      height: 28%;
      background: #91caff;
      border-radius: 6px 6px 0 0;
    }
    b:last-child {
      width: 28%;
      background: #91caff;
      position: absolute;
      height: 72%;
      top: 28%;
      border-radius: 0 0 0 6px;
    }
  }

  // 顶部菜单布局
  .topnav {
    b:first-child {
      display: block;
      height: 28%;
      background: #91caff;
      border-radius: 6px 6px 0 0;
    }
  }

  // 顶侧组合布局
  .topSidebar {
    b:first-child {
      display: block;
      height: 28%;
      background: #91caff;
      border-radius: 6px 6px 0 0;
    }
    b:last-child {
      width: 28%;
      background: #91caff;
      position: absolute;
      height: 72%;
      top: 28%;
      border-radius: 0 0 0 6px;
    }
  }

  // 双栏侧边布局
  .dualSidebar {
    b:first-child {
      width: 18%;
      background: #91caff;
      position: absolute;
      height: 100%;
      top: 0;
      left: 0;
      border-radius: 6px 0 0 6px;
    }
    b:nth-child(2) {
      width: 22%;
      background: #fff;
      position: absolute;
      height: 100%;
      top: 0;
      left: 18%;
    }
    b:last-child {
      width: 60%;
      position: absolute;
      height: 100%;
      top: 0;
      right: 0;
      background: #f5f9ff;
      border-radius: 0 6px 6px 0;
    }
  }

  // 选中状态下，深色区域使用主题色
  .activeItem {
    .sidebar b:last-child,
    .mixed b:first-child,
    .mixed b:last-child,
    .topnav b:first-child,
    .topSidebar b:first-child,
    .topSidebar b:last-child,
    .dualSidebar b:first-child {
      background: var(--el-color-primary) !important;
    }
  }
}
</style>