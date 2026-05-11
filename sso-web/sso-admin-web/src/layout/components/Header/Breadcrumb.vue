<template>
  <el-breadcrumb class="page-breadcrumb" :separator-icon="ArrowRight">
    <transition-group name="breadcrumb">
      <el-breadcrumb-item v-for="(item, index) in levelList" :key="item.path">
        <span
          class="breadcrumb-text"
          :class="{ 'no-redirect': item.redirect === 'noRedirect' || index == levelList.length - 1 }"
          @click="handleLink(item)"
        >
          <el-icon v-if="index === 0" :size="14" class="home-icon"><HomeFilled /></el-icon>
          {{ item.meta.title }}
        </span>
      </el-breadcrumb-item>
    </transition-group>
  </el-breadcrumb>
</template>

<script setup>
import { HomeFilled, ArrowRight } from '@element-plus/icons-vue'
import usePermissionStore from '@/store/modules/permission'

const route = useRoute()
const router = useRouter()
const permissionStore = usePermissionStore()
const levelList = ref([])

function getBreadcrumb() {
  let matched = []
  const pathNum = findPathNum(route.path)
  if (pathNum > 2) {
    const reg = /\/\w+/gi
    const pathList = route.path.match(reg).map((item, index) => {
      if (index !== 0) item = item.slice(1)
      return item
    })
    // 确保 defaultRoutes 有值
    if (permissionStore.defaultRoutes && permissionStore.defaultRoutes.length > 0) {
      getMatched(pathList, permissionStore.defaultRoutes, matched)
    } else {
      matched = route.matched.filter((item) => item.meta && item.meta.title)
    }
  } else {
    matched = route.matched.filter((item) => item.meta && item.meta.title)
  }
  if (!isDashboard(matched[0])) {
    matched = [{ path: "/index", meta: { title: "首页" } }].concat(matched)
  }
  levelList.value = matched.filter(item => item.meta && item.meta.title && item.meta.breadcrumb !== false)
}

function findPathNum(str, char = "/") {
  let index = str.indexOf(char)
  let num = 0
  while (index !== -1) {
    num++
    index = str.indexOf(char, index + 1)
  }
  return num
}

function getMatched(pathList, routeList, matched) {
  if (!routeList || !Array.isArray(routeList) || !pathList || pathList.length === 0) {
    return
  }
  let data = routeList.find(item => item.path == pathList[0] || (item.name += '').toLowerCase() == pathList[0])
  if (data) {
    matched.push(data)
    if (data.children && pathList.length) {
      pathList.shift()
      getMatched(pathList, data.children, matched)
    }
  }
}

function isDashboard(route) {
  const name = route && route.name
  if (!name) return false
  return name.trim() === 'Index'
}

function handleLink(item) {
  if (item.redirect === 'noRedirect') return
  const { redirect, path } = item
  if (redirect) {
    router.push(redirect)
    return
  }
  router.push(path)
}

watchEffect(() => {
  if (route.path.startsWith('/redirect/')) return
  getBreadcrumb()
})
getBreadcrumb()
</script>

<style lang="scss" scoped>
@use '@/assets/styles/variables.module.scss' as vars;

.page-breadcrumb.el-breadcrumb {
  display: inline-flex;
  align-items: center;
  font-size: 14px;
  line-height: vars.$base-header-height;

  :deep(.el-breadcrumb__item) {
    display: inline-flex;
    align-items: center;

    .el-breadcrumb__separator {
      color: var(--el-text-color-placeholder);
      margin: 0 2px;
    }
  }

  .breadcrumb-text {
    display: inline-flex;
    align-items: center;
    gap: 2px;
    padding: 2px 4px;
    border-radius: 4px;
    transition: all 0.2s ease;

    .home-icon {
      color: var(--el-color-primary);
    }
  }

  a {
    color: var(--el-text-color-regular);
    cursor: pointer;

    &:hover {
      color: var(--el-color-primary);
    }
  }

  .no-redirect {
    color: var(--el-text-color-primary);
    font-weight: 500;
    cursor: default;
  }
}
</style>