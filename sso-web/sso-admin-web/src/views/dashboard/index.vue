<template>
  <div class="dashboard-container" v-loading="loading">
    <!-- 一、统计卡片 -->
    <StatCards :stats="statsData" />

    <!-- 二+三、快捷操作 + 登录趋势 -->
    <el-row :gutter="20" class="section-row">
      <el-col :span="8">
        <QuickActions />
      </el-col>
      <el-col :span="16">
        <LoginTrendChart
          :data="statsData.loginTrendData"
          :todaySuccess="statsData.todayLoginSuccess"
          :todayFail="statsData.todayLoginFail"
        />
      </el-col>
    </el-row>

    <!-- 四+五、应用登录排行 + 最近认证日志 -->
    <el-row :gutter="20" class="section-row">
      <el-col :span="12">
        <AppRankTable :data="appRankData" @periodChange="handlePeriodChange" />
      </el-col>
      <el-col :span="12">
        <RecentAuthLogs :logs="recentLogs" />
      </el-col>
    </el-row>

    <!-- 六、Webhook同步状态 -->
    <el-row :gutter="20" class="section-row">
      <el-col :span="24">
        <WebhookStats :stats="statsData.webhookStats" />
      </el-col>
    </el-row>
  </div>
</template>

<script setup name="Dashboard">
import { ref, reactive, onMounted } from 'vue'
import { getDashboardStats, getAppLoginRank, getRecentAuthLogs } from '@/api/sso/dashboard'
import StatCards from './components/StatCards.vue'
import QuickActions from './components/QuickActions.vue'
import LoginTrendChart from './components/LoginTrendChart.vue'
import AppRankTable from './components/AppRankTable.vue'
import RecentAuthLogs from './components/RecentAuthLogs.vue'
import WebhookStats from './components/WebhookStats.vue'

const loading = ref(false)

const statsData = reactive({
  userCount: 0,
  appCount: 0,
  activeSessionCount: 0,
  todayLoginCount: 0,
  todayLoginSuccess: 0,
  todayLoginFail: 0,
  loginTrendData: [],
  webhookStats: {
    todayPush: 0,
    successCount: 0,
    failCount: 0,
    successRate: 100,
    recentFailLogs: []
  }
})

const appRankData = ref([])
const recentLogs = ref([])
const currentPeriod = ref('today')

// 获取统计数据
const fetchStats = async () => {
  try {
    const res = await getDashboardStats()
    if (res.code === 200) {
      Object.assign(statsData, res.data)
    }
  } catch (error) {
    console.error('获取统计数据失败:', error)
  }
}

// 获取应用排行
const fetchAppRank = async (period = 'today') => {
  try {
    const res = await getAppLoginRank(period, 5)
    if (res.code === 200) {
      appRankData.value = res.data
    }
  } catch (error) {
    console.error('获取应用排行失败:', error)
  }
}

// 获取最近日志
const fetchRecentLogs = async () => {
  try {
    const res = await getRecentAuthLogs(10)
    if (res.code === 200) {
      recentLogs.value = res.data
    }
  } catch (error) {
    console.error('获取最近日志失败:', error)
  }
}

// 刷新所有数据
const refreshStats = async () => {
  loading.value = true
  try {
    await Promise.all([
      fetchStats(),
      fetchAppRank(currentPeriod.value),
      fetchRecentLogs()
    ])
  } finally {
    loading.value = false
  }
}

// 处理时间范围切换
const handlePeriodChange = async (period) => {
  currentPeriod.value = period
  await fetchAppRank(period)
}

onMounted(() => {
  refreshStats()
})
</script>

<style scoped lang="scss">
.dashboard-container {
  padding: 0;
}

.section-row {
  margin-bottom: 20px;
}
</style>