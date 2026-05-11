<template>
  <el-card class="recent-logs-card" shadow="hover">
    <template #header>
      <div class="card-header">
        <span>最近认证日志</span>
        <el-button type="primary" link size="small" @click="$router.push('/log/auth')">
          查看更多 →
        </el-button>
      </div>
    </template>
    <el-table :data="logs" size="small" :show-header="true">
      <el-table-column prop="username" label="用户" width="80" />
      <el-table-column prop="appName" label="应用" width="100" />
      <el-table-column prop="ipaddr" label="IP" width="120" />
      <el-table-column label="时间" width="100">
        <template #default="{ row }">
          {{ formatTime(row.authTime) }}
        </template>
      </el-table-column>
      <el-table-column label="结果" width="60" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === '0' ? 'success' : 'danger'" size="small">
            {{ row.status === '0' ? '成功' : '失败' }}
          </el-tag>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup>
import dayjs from 'dayjs'

const props = defineProps({
  logs: {
    type: Array,
    default: () => []
  }
})

const formatTime = (time) => {
  if (!time) return ''
  return dayjs(time).format('HH:mm:ss')
}
</script>

<style scoped lang="scss">
.recent-logs-card {
  height: 100%;

  :deep(.el-card__header) {
    padding: 12px 16px;
  }
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>