<template>
  <div class="app-container user-center-container">
    <div class="home-header">
      <h2>我的应用</h2>
      <el-input
        v-model="searchKeyword"
        placeholder="搜索应用"
        prefix-icon="Search"
        clearable
        style="width: 240px"
      />
    </div>

    <div class="app-grid" v-loading="loading">
      <AppCard
        v-for="app in filteredApps"
        :key="app.id"
        :app="app"
        @click="handleAppClick"
      />
    </div>

    <div v-if="!loading && filteredApps.length === 0" class="empty-state">
      <el-empty description="暂无可访问的应用">
        <template #image>
          <el-icon :size="64" color="#c0c4cc"><Monitor /></el-icon>
        </template>
      </el-empty>
    </div>
  </div>
</template>

<script setup name="Home">
import { ref, computed, onMounted } from 'vue'
import { Monitor } from '@element-plus/icons-vue'
import { AppCard } from 'sso-shared/components'
import { getAuthorizedApps } from 'sso-shared/api/app'
import { useMessage } from 'sso-shared/composables'

const message = useMessage()

const loading = ref(false)
const apps = ref([])
const searchKeyword = ref('')

const filteredApps = computed(() => {
  if (!searchKeyword.value) {
    return apps.value
  }
  const keyword = searchKeyword.value.toLowerCase()
  return apps.value.filter(app =>
    app.appName?.toLowerCase().includes(keyword) ||
    app.appCode?.toLowerCase().includes(keyword)
  )
})

onMounted(() => {
  loadApps()
})

async function loadApps() {
  loading.value = true
  try {
    const res = await getAuthorizedApps()
    if (res.code === 200) {
      apps.value = res.data || []
    }
  } catch (error) {
    console.error('加载应用列表失败:', error)
    message.error('加载应用列表失败')
  } finally {
    loading.value = false
  }
}

function handleAppClick(app) {
  if (app.homeUrl) {
    // 直接跳转到应用首页，应用会自动处理SSO认证
    window.open(app.homeUrl, '_blank')
  } else {
    message.warning('该应用未配置访问地址')
  }
}
</script>

<style scoped lang="scss">
.app-container {
  padding: 20px 20px;
  min-height: calc(100vh - 120px);
  background: linear-gradient(180deg, #f8fafc 0%, #fff 100%);
}

.home-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding: 24px 32px;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(10px);
  border-radius: 16px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);

  h2 {
    font-size: 28px;
    color: var(--el-text-color-primary);
    margin: 0;
    font-weight: 700;
    letter-spacing: 0.5px;
    display: flex;
    align-items: center;
    gap: 12px;

    &::before {
      content: '';
      width: 6px;
      height: 28px;
      background: linear-gradient(180deg, var(--el-color-primary), var(--el-color-primary-light-3));
      border-radius: 3px;
    }
  }

  .el-input {
    :deep(.el-input__wrapper) {
      background: rgba(64, 158, 255, 0.05);
      border-radius: 12px;
      box-shadow: none;
      border: 1px solid rgba(64, 158, 255, 0.15);
      transition: all 0.3s ease;

      &:hover {
        border-color: rgba(64, 158, 255, 0.3);
        background: rgba(64, 158, 255, 0.08);
      }

      &.is-focus {
        border-color: var(--el-color-primary);
        background: #fff;
        box-shadow: 0 0 0 3px rgba(64, 158, 255, 0.1);
      }
    }

    :deep(.el-input__inner) {
      font-size: 14px;
    }
  }
}

.app-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 24px;
}

.empty-state {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 400px;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(10px);
  border-radius: 20px;
  margin-top: 24px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}
</style>