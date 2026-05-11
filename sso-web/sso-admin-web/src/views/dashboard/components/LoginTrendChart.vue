<template>
  <el-card class="login-trend-card" shadow="hover">
    <template #header>
      <div class="card-header">
        <span>登录趋势（近7天）</span>
        <div class="header-stats">
          <span class="success-text">今日成功: {{ todaySuccess }}</span>
          <span class="fail-text">今日失败: {{ todayFail }}</span>
        </div>
      </div>
    </template>
    <div ref="chartRef" class="chart-container"></div>
  </el-card>
</template>

<script setup>
import { ref, onMounted, watch, onUnmounted } from 'vue'
import * as echarts from 'echarts'

const props = defineProps({
  data: {
    type: Array,
    default: () => []
  },
  todaySuccess: {
    type: Number,
    default: 0
  },
  todayFail: {
    type: Number,
    default: 0
  }
})

const chartRef = ref(null)
let chartInstance = null

const initChart = () => {
  if (!chartRef.value) return

  chartInstance = echarts.init(chartRef.value)

  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      }
    },
    legend: {
      data: ['成功', '失败'],
      top: 0
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      top: '40px',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: props.data.map(item => item.date)
    },
    yAxis: [
      {
        type: 'value',
        name: '成功',
        position: 'left',
        axisLine: {
          show: true,
          lineStyle: {
            color: '#67c23a'
          }
        }
      },
      {
        type: 'value',
        name: '失败',
        position: 'right',
        max: 20,
        axisLine: {
          show: true,
          lineStyle: {
            color: '#f56c6c'
          }
        }
      }
    ],
    series: [
      {
        name: '成功',
        type: 'bar',
        data: props.data.map(item => item.success),
        itemStyle: {
          color: '#67c23a'
        },
        barWidth: '40%'
      },
      {
        name: '失败',
        type: 'line',
        yAxisIndex: 1,
        data: props.data.map(item => item.fail),
        itemStyle: {
          color: '#f56c6c'
        },
        lineStyle: {
          width: 2
        },
        symbol: 'circle',
        symbolSize: 8
      }
    ]
  }

  chartInstance.setOption(option)
}

const handleResize = () => {
  if (chartInstance) {
    chartInstance.resize()
  }
}

onMounted(() => {
  initChart()
  window.addEventListener('resize', handleResize)
})

watch(() => props.data, () => {
  if (chartInstance) {
    chartInstance.setOption({
      xAxis: {
        data: props.data.map(item => item.date)
      },
      series: [
        {
          data: props.data.map(item => item.success)
        },
        {
          data: props.data.map(item => item.fail)
        }
      ]
    })
  }
}, { deep: true })

onUnmounted(() => {
  if (chartInstance) {
    chartInstance.dispose()
  }
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped lang="scss">
.login-trend-card {
  height: 100%;

  :deep(.el-card__header) {
    padding: 12px 16px;
  }
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;

  .header-stats {
    font-size: 12px;

    .success-text {
      color: #67c23a;
      margin-right: 12px;
    }

    .fail-text {
      color: #f56c6c;
    }
  }
}

.chart-container {
  height: 220px;
  width: 100%;
}
</style>