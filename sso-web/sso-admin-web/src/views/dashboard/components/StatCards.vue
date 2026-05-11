<template>
  <el-row :gutter="20" class="stat-cards">
    <el-col :span="6">
      <el-card class="stat-card" shadow="hover">
        <div class="stat-left">
          <div class="stat-label">用户总数</div>
          <div class="stat-value">{{ stats.userCount || 0 }}</div>
        </div>
        <div class="stat-icon user-icon">
          <el-icon><User /></el-icon>
        </div>
      </el-card>
    </el-col>
    <el-col :span="6">
      <el-card class="stat-card" shadow="hover">
        <div class="stat-left">
          <div class="stat-label">应用总数</div>
          <div class="stat-value">{{ stats.appCount || 0 }}</div>
        </div>
        <div class="stat-icon app-icon">
          <el-icon><Monitor /></el-icon>
        </div>
      </el-card>
    </el-col>
    <el-col :span="6">
      <el-card class="stat-card" shadow="hover">
        <div class="stat-left">
          <div class="stat-label">活跃会话</div>
          <div class="stat-value">{{ stats.activeSessionCount || 0 }}</div>
        </div>
        <div class="stat-icon session-icon">
          <el-icon><Connection /></el-icon>
        </div>
      </el-card>
    </el-col>
    <el-col :span="6">
      <el-card class="stat-card" shadow="hover">
        <div class="stat-left">
          <div class="stat-label">今日登录</div>
          <div class="stat-value">{{ stats.todayLoginCount || 0 }}</div>
        </div>
        <div class="stat-icon login-icon">
          <el-icon><Calendar /></el-icon>
        </div>
      </el-card>
    </el-col>
  </el-row>
</template>

<script setup>
import { User, Monitor, Connection, Calendar } from '@element-plus/icons-vue'

const props = defineProps({
  stats: {
    type: Object,
    default: () => ({
      userCount: 0,
      appCount: 0,
      activeSessionCount: 0,
      todayLoginCount: 0
    })
  }
})
</script>

<style scoped lang="scss">
.stat-cards {
  margin-bottom: 20px;
}

.stat-card {
  :deep(.el-card__body) {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 20px;
  }

  .stat-left {
    flex: 1;

    .stat-label {
      font-size: 14px;
      color: var(--el-text-color-secondary);
      margin-bottom: 8px;
    }

    .stat-value {
      font-size: 28px;
      font-weight: 600;
      color: var(--el-text-color-primary);
    }
  }

  .stat-icon {
    width: 60px;
    height: 60px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 28px;
    flex-shrink: 0;

    &.user-icon {
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
      color: #fff;
    }
    &.app-icon {
      background: linear-gradient(135deg, #11998e 0%, #38ef7d 100%);
      color: #fff;
    }
    &.session-icon {
      background: linear-gradient(135deg, #ee9ca7 0%, #ffdde1 100%);
      color: #fff;
    }
    &.login-icon {
      background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
      color: #fff;
    }
  }
}
</style>