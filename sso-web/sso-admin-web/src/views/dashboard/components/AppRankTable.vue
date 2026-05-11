<template>
  <el-card class="app-rank-card" shadow="hover">
    <template #header>
      <div class="card-header">
        <span>应用登录排行</span>
        <el-radio-group v-model="activePeriod" size="small" @change="handlePeriodChange">
          <el-radio-button value="today">今日</el-radio-button>
          <el-radio-button value="week">近7天</el-radio-button>
          <el-radio-button value="month">近30天</el-radio-button>
        </el-radio-group>
      </div>
    </template>
    <el-table :data="rankData" size="small" :show-header="true">
      <el-table-column label="排名" width="60" align="center">
        <template #default="{ $index }">
          <span v-if="$index === 0" class="rank-medal gold">1</span>
          <span v-else-if="$index === 1" class="rank-medal silver">2</span>
          <span v-else-if="$index === 2" class="rank-medal bronze">3</span>
          <span v-else class="rank-normal">{{ $index + 1 }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="appName" label="应用名称" />
      <el-table-column prop="loginCount" label="登录次数" width="100" align="right" />
    </el-table>
  </el-card>
</template>

<script setup>
import { ref, watch } from 'vue'
import { getAppLoginRank } from '@/api/sso/dashboard'

const props = defineProps({
  data: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['periodChange'])

const activePeriod = ref('today')
const rankData = ref([])

const handlePeriodChange = (period) => {
  emit('periodChange', period)
}

watch(() => props.data, (newData) => {
  rankData.value = newData
}, { immediate: true })
</script>

<style scoped lang="scss">
.app-rank-card {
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

.rank-medal {
  display: inline-block;
  width: 24px;
  height: 24px;
  line-height: 24px;
  text-align: center;
  border-radius: 50%;
  font-size: 12px;
  font-weight: bold;

  &.gold {
    background: linear-gradient(135deg, #ffd700 0%, #ffaa00 100%);
    color: #fff;
  }
  &.silver {
    background: linear-gradient(135deg, #c0c0c0 0%, #a8a8a8 100%);
    color: #fff;
  }
  &.bronze {
    background: linear-gradient(135deg, #cd7f32 0%, #b8860b 100%);
    color: #fff;
  }
}

.rank-normal {
  color: var(--el-text-color-regular);
}
</style>