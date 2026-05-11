<template>
  <div class="session-container user-center-container">
    <el-card>
      <template #header>
        <div class="session-header">
          <span>登录历史</span>
          <el-button type="primary" size="small" @click="loadData">
            刷新
          </el-button>
        </div>
      </template>

      <el-table :data="sessionList" v-loading="loading" stripe>
        <el-table-column prop="authTime" label="认证时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.authTime) }}
          </template>
        </el-table-column>

        <el-table-column prop="ipaddr" label="IP地址" width="140" />

        <el-table-column prop="loginLocation" label="登录地点" width="150" />

        <el-table-column label="设备信息" min-width="200">
          <template #default="{ row }">
            <span>{{ row.browser || '-' }} / {{ row.os || '-' }}</span>
            <el-tag v-if="row.deviceType" size="small" type="info" class="ml-2">
              {{ row.deviceType }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="appName" label="登录应用" width="120">
          <template #default="{ row }">
            {{ row.appName || '-' }}
          </template>
        </el-table-column>

        <el-table-column prop="protocol" label="协议" width="80">
          <template #default="{ row }">
            <el-tag :type="row.protocol === 'cas' ? 'primary' : 'success'" size="small">
              {{ row.protocol === 'cas' ? 'CAS' : 'OAuth2' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="authType" label="认证类型" width="100">
          <template #default="{ row }">
            <el-tag size="small">{{ getAuthTypeLabel(row.authType) }}</el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag
              :type="row.status === '0' ? 'success' : 'danger'"
              size="small"
            >
              {{ row.status === '0' ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>

      <Pagination
        :total="total"
        :page="queryParams.pageNum"
        :limit="queryParams.pageSize"
        @pagination="handlePagination"
      />
    </el-card>
  </div>
</template>

<script setup name="LoginHistory">
import { ref, reactive, onMounted } from 'vue'
import { Pagination } from 'sso-shared/components'
import { getLoginHistory } from 'sso-shared/api/sso'
import { formatDate } from 'sso-shared/utils/common'

const loading = ref(false)
const sessionList = ref([])
const total = ref(0)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10
})

// 认证类型映射
const authTypeMap = {
  'password': '密码登录',
  'sms': '短信登录',
  'validate': '票据验证',
  'logout': '登出',
  'consent': '授权确认'
}

function getAuthTypeLabel(authType) {
  return authTypeMap[authType] || authType || '-'
}

onMounted(() => {
  loadData()
})

async function loadData() {
  loading.value = true
  try {
    const res = await getLoginHistory(queryParams)
    if (res.code === 200) {
      sessionList.value = res.rows || []
      total.value = res.total || 0
    }
  } catch (error) {
    console.error('加载登录历史失败:', error)
  } finally {
    loading.value = false
  }
}

function handlePagination({ page, limit }) {
  queryParams.pageNum = page
  queryParams.pageSize = limit
  loadData()
}
</script>

<style scoped lang="scss">
.session-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.ml-2 {
  margin-left: 8px;
}
</style>