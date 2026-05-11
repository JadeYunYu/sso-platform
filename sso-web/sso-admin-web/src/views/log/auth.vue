<template>
  <div class="app-container">
    <CrudPage
      ref="crudRef"
      :searchConfig="searchConfig"
      :tableColumns="tableColumns"
      :api="logApi"
      :buttons="buttons"
      :showSelection="false"
      :operation_props="{ width: 100 }"
      primaryKey="id"
    >
      <!-- 认证类型列 -->
      <template #column-authType="{ row }">
        <el-tag :type="getAuthTypeTag(row.authType)">{{ getAuthTypeLabel(row.authType) }}</el-tag>
      </template>

      <!-- 协议类型列 -->
      <template #column-protocol="{ row }">
        <el-tag :type="row.protocol === 'cas' ? 'primary' : 'success'">{{ row.protocol?.toUpperCase() }}</el-tag>
      </template>

      <!-- 状态列 -->
      <template #column-status="{ row }">
        <el-tag :type="row.status === '0' ? 'success' : 'danger'">
          {{ row.status === '0' ? '成功' : '失败' }}
        </el-tag>
      </template>

      <!-- 设备信息列 -->
      <template #column-deviceInfo="{ row }">
        <span>{{ row.browser }}/{{ row.os }}</span>
      </template>

      <!-- 错误信息列 -->
      <template #column-errorMsg="{ row }">
        <span v-if="row.status === '1' && row.errorMsg" class="error-text">{{ row.errorMsg }}</span>
        <span v-else>-</span>
      </template>

      <!-- 操作列 -->
      <template #operation="{ row }">
        <el-button link type="primary" icon="View" @click="handleDetail(row)">详情</el-button>
      </template>
    </CrudPage>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="认证日志详情" width="1000px">
      <el-descriptions :column="2" border v-if="detailData">
        <el-descriptions-item label="日志ID">{{ detailData.id }}</el-descriptions-item>
        <el-descriptions-item label="用户名">{{ detailData.username }}</el-descriptions-item>
        <el-descriptions-item label="真实姓名">{{ detailData.realName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="部门">{{ detailData.deptName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="应用名称">{{ detailData.appName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="应用编码">{{ detailData.appCode || '-' }}</el-descriptions-item>
        <el-descriptions-item label="认证类型">
          <el-tag :type="getAuthTypeTag(detailData.authType)">{{ getAuthTypeLabel(detailData.authType) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="协议">
          <el-tag :type="detailData.protocol === 'cas' ? 'primary' : 'success'">{{ detailData.protocol?.toUpperCase() }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="detailData.status === '0' ? 'success' : 'danger'">
            {{ detailData.status === '0' ? '成功' : '失败' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="IP地址">{{ detailData.ipaddr }}</el-descriptions-item>
        <el-descriptions-item label="登录地点">{{ detailData.loginLocation || '-' }}</el-descriptions-item>
        <el-descriptions-item label="浏览器">{{ detailData.browser }}</el-descriptions-item>
        <el-descriptions-item label="操作系统">{{ detailData.os }}</el-descriptions-item>
        <el-descriptions-item label="设备类型">{{ detailData.deviceType || '-' }}</el-descriptions-item>
        <el-descriptions-item label="耗时">{{ detailData.durationMs }}ms</el-descriptions-item>
        <el-descriptions-item label="认证时间">{{ detailData.authTime }}</el-descriptions-item>
        <el-descriptions-item label="TGT ID">{{ detailData.tgtId || '-' }}</el-descriptions-item>
        <el-descriptions-item label="Ticket ID">{{ detailData.ticketId || '-' }}</el-descriptions-item>
        <el-descriptions-item label="错误码">{{ detailData.errorCode || '-' }}</el-descriptions-item>
        <el-descriptions-item label="错误信息">
          <span v-if="detailData.status === '1' && detailData.errorMsg" class="error-text">{{ detailData.errorMsg }}</span>
          <span v-else>-</span>
        </el-descriptions-item>
        <!-- CAS/OAuth2 统一使用 serviceUrl -->
        <el-descriptions-item label="服务URL" :span="2">{{ detailData.serviceUrl || '-' }}</el-descriptions-item>
        <!-- OAuth2 授权范围 -->
        <el-descriptions-item label="授权范围" v-if="detailData.protocol === 'oauth2'">{{ detailData.scope || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup name="AuthLog">
import { ref } from 'vue'
import CrudPage from '@/components/Basic/CrudPage/index.vue'
import { listAuthLog, getAuthLog } from '@/api/sso/authLog'

const crudRef = ref(null)

// 详情弹窗
const detailVisible = ref(false)
const detailData = ref(null)

// API配置
const logApi = {
  list: listAuthLog
}

// 搜索配置
const searchConfig = [
  { prop: 'username', label: '用户名', type: 'input', width: '150px' },
  { prop: 'appName', label: '应用名称', type: 'input', width: '150px' },
  { prop: 'authType', label: '认证类型', type: 'select', options: [
    { label: '登录', value: 'login' },
    { label: '验证', value: 'validate' },
    { label: '登出', value: 'logout' },
    { label: '授权', value: 'consent' }
  ], width: '120px' },
  { prop: 'protocol', label: '协议', type: 'select', options: [
    { label: 'CAS', value: 'cas' },
    { label: 'OAuth2', value: 'oauth2' }
  ], width: '120px' },
  { prop: 'status', label: '状态', type: 'select', options: [
    { label: '成功', value: '0' },
    { label: '失败', value: '1' }
  ], width: '100px' },
  { prop: 'timeRange', label: '时间范围', type: 'daterange', width: '240px' }
]

// 表格列配置
const tableColumns = [
  { prop: 'username', label: '用户名', width: 100 },
  { prop: 'realName', label: '姓名', width: 100 },
  { prop: 'appName', label: '应用', width: 120 },
  { prop: 'authType', label: '认证类型', width: 80, slot: 'authType' },
  { prop: 'protocol', label: '协议', width: 70, slot: 'protocol' },
  { prop: 'status', label: '状态', width: 70, slot: 'status' },
  { prop: 'ipaddr', label: 'IP地址', width: 130 },
  { prop: 'loginLocation', label: '地点', width: 100, showOverflowTooltip: true },
  { prop: 'deviceInfo', label: '设备', width: 150, slot: 'deviceInfo', showOverflowTooltip: true },
  { prop: 'errorMsg', label: '错误信息', minWidth: 150, slot: 'errorMsg', showOverflowTooltip: true },
  { prop: 'authTime', label: '认证时间', width: 160, formatter: 'datetime' }
]

// 按钮配置
const buttons = {
  add: { show: false },
  edit: { show: false },
  delete: { show: false },
  export: { show: false }
}

// 认证类型映射
function getAuthTypeTag(type) {
  const tags = { login: 'success', validate: 'primary', logout: 'warning', consent: 'info' }
  return tags[type] || 'info'
}

function getAuthTypeLabel(type) {
  const labels = { login: '登录', validate: '验证', logout: '登出', consent: '授权' }
  return labels[type] || type
}

// 查看详情
async function handleDetail(row) {
  try {
    const res = await getAuthLog(row.id)
    if (res.code === 200) {
      detailData.value = res.data
      detailVisible.value = true
    }
  } catch (e) {
    console.error('获取详情失败:', e)
  }
}
</script>

<style scoped lang="scss">
.error-text {
  color: var(--el-color-danger);
}
</style>