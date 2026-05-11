<template>
  <el-card class="webhook-stats-card" shadow="hover">
    <template #header>
      <span>Webhook同步状态</span>
    </template>
    <div class="stats-content">
      <div class="stats-summary">
        <div class="stat-item">
          <span class="label">今日推送:</span>
          <span class="value">{{ stats.todayPush || 0 }}</span>
        </div>
        <div class="stat-item">
          <span class="label success">成功:</span>
          <span class="value success">{{ stats.successCount || 0 }} ({{ formatRate(stats.successRate) }})</span>
        </div>
        <div class="stat-item">
          <span class="label fail">失败:</span>
          <span class="value fail">{{ stats.failCount || 0 }}</span>
        </div>
      </div>
      <el-progress
        :percentage="stats.successRate || 100"
        :stroke-width="12"
        :color="getProgressColor(stats.successRate)"
        class="progress-bar"
      />
      <div v-if="stats.recentFailLogs && stats.recentFailLogs.length > 0" class="fail-logs">
        <div class="fail-title">最近失败:</div>
        <div v-for="log in stats.recentFailLogs" :key="log.pushTime" class="fail-item">
          <span class="app-name">{{ log.appName }}</span>
          <span class="fail-time">{{ formatTime(log.pushTime) }}</span>
          <span class="fail-msg">{{ log.errorMsg }}</span>
        </div>
      </div>
    </div>
  </el-card>
</template>

<script setup>
import dayjs from 'dayjs'

const props = defineProps({
  stats: {
    type: Object,
    default: () => ({
      todayPush: 0,
      successCount: 0,
      failCount: 0,
      successRate: 100,
      recentFailLogs: []
    })
  }
})

const formatRate = (rate) => {
  if (!rate) return '100%'
  return `${rate.toFixed(1)}%`
}

const formatTime = (time) => {
  if (!time) return ''
  return dayjs(time).format('MM-DD HH:mm')
}

const getProgressColor = (rate) => {
  if (rate >= 95) return '#67c23a'
  if (rate >= 80) return '#e6a23c'
  return '#f56c6c'
}
</script>

<style scoped lang="scss">
.webhook-stats-card {
  :deep(.el-card__header) {
    padding: 12px 16px;
  }
}

.stats-content {
  .stats-summary {
    display: flex;
    justify-content: space-between;
    margin-bottom: 16px;

    .stat-item {
      .label {
        color: var(--el-text-color-secondary);
        font-size: 14px;

        &.success {
          color: #67c23a;
        }
        &.fail {
          color: #f56c6c;
        }
      }

      .value {
        font-size: 16px;
        font-weight: 600;
        margin-left: 8px;

        &.success {
          color: #67c23a;
        }
        &.fail {
          color: #f56c6c;
        }
      }
    }
  }

  .progress-bar {
    margin-bottom: 16px;
  }

  .fail-logs {
    .fail-title {
      color: var(--el-text-color-secondary);
      font-size: 12px;
      margin-bottom: 8px;
    }

    .fail-item {
      font-size: 12px;
      color: #f56c6c;
      margin-bottom: 4px;

      .app-name {
        font-weight: 500;
      }

      .fail-time {
        margin-left: 8px;
        color: var(--el-text-color-secondary);
      }

      .fail-msg {
        margin-left: 8px;
      }
    }
  }
}
</style>