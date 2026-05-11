<template>
  <div class="app-container">
    <CrudPage
      ref="crudRef"
      :searchConfig="searchConfig"
      :tableColumns="tableColumns"
      :api="logApi"
      :buttons="buttons"
      :showSelection="false"
      :operation_props="{ width: 120 }"
      primaryKey="id"
      @add="handleClear"
    >
      <!-- 事件类型列 -->
      <template #column-eventType="{ row }">
        <el-tag :type="getEventTypeTag(row.eventType)">{{ getEventTypeLabel(row.eventType) }}</el-tag>
      </template>

      <!-- 资源类型列 -->
      <template #column-resourceType="{ row }">
        <el-tag :type="getResourceTypeTag(row.resourceType)">{{ getResourceTypeLabel(row.resourceType) }}</el-tag>
      </template>

      <!-- 状态列 -->
      <template #column-success="{ row }">
        <el-tag :type="row.success === 1 ? 'success' : 'danger'">
          {{ row.success === 1 ? '成功' : '失败' }}
        </el-tag>
      </template>

      <!-- 错误信息列 -->
      <template #column-errorMsg="{ row }">
        <span v-if="row.errorMsg" class="error-text">{{ row.errorMsg }}</span>
        <span v-else>-</span>
      </template>

      <!-- 操作列 -->
      <template #operation="{ row }">
        <el-button link type="primary" icon="View" @click="handleDetail(row)">详情</el-button>
        <el-button link type="danger" icon="Delete" @click="crudRef.handleDelete(row)" v-hasPermi="['sso:webhookLog:remove']">删除</el-button>
      </template>
    </CrudPage>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="推送日志详情" width="700px">
      <el-descriptions :column="2" border v-if="detailData">
        <el-descriptions-item label="日志ID">{{ detailData.id }}</el-descriptions-item>
        <el-descriptions-item label="应用名称">{{ detailData.appName }}</el-descriptions-item>
        <el-descriptions-item label="事件类型">
          <el-tag :type="getEventTypeTag(detailData.eventType)">{{ getEventTypeLabel(detailData.eventType) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="资源类型">
          <el-tag :type="getResourceTypeTag(detailData.resourceType)">{{ getResourceTypeLabel(detailData.resourceType) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="资源ID">{{ detailData.resourceId }}</el-descriptions-item>
        <el-descriptions-item label="资源名称">{{ detailData.resourceName }}</el-descriptions-item>
        <el-descriptions-item label="Webhook地址">{{ detailData.webhookUrl }}</el-descriptions-item>
        <el-descriptions-item label="耗时">{{ detailData.durationMs }}ms</el-descriptions-item>
        <el-descriptions-item label="响应码">{{ detailData.responseCode || '-' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="detailData.success === 1 ? 'success' : 'danger'">
            {{ detailData.success === 1 ? '成功' : '失败' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ detailData.createTime }}</el-descriptions-item>
        <el-descriptions-item label="错误信息" :span="2">
          <span v-if="detailData.errorMsg" class="error-text">{{ detailData.errorMsg }}</span>
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item label="请求体" :span="2">
          <el-input type="textarea" :rows="4" :model-value="formatJson(detailData.requestBody)" readonly />
        </el-descriptions-item>
        <el-descriptions-item label="响应体" :span="2">
          <el-input type="textarea" :rows="3" :model-value="formatJson(detailData.responseBody)" readonly />
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup name="SyncLog">
import { ref } from 'vue'
import { useMessage } from '@/composables'
import CrudPage from '@/components/Basic/CrudPage/index.vue'
import { listWebhookLog, getWebhookLog, delWebhookLog, clearWebhookLog } from '@/api/sso/webhookLog'

const message = useMessage()
const crudRef = ref(null)

// 详情弹窗
const detailVisible = ref(false)
const detailData = ref(null)

// API配置
const logApi = {
  list: listWebhookLog,
  del: delWebhookLog
}

// 搜索配置
const searchConfig = [
  { prop: 'appName', label: '应用名称', type: 'input', width: '150px' },
  { prop: 'eventType', label: '事件类型', type: 'select', options: [
    { label: '创建', value: 'create' },
    { label: '更新', value: 'update' },
    { label: '删除', value: 'delete' }
  ], width: '120px' },
  { prop: 'resourceType', label: '资源类型', type: 'select', options: [
    { label: '用户', value: 'user' },
    { label: '部门', value: 'dept' }
  ], width: '120px' },
  { prop: 'success', label: '状态', type: 'select', options: [
    { label: '成功', value: 1 },
    { label: '失败', value: 0 }
  ], width: '100px' },
  { prop: 'timeRange', label: '时间范围', type: 'daterange', width: '240px' }
]

// 表格列配置
const tableColumns = [
  { prop: 'id', label: '日志ID', width: 80 },
  { prop: 'appName', label: '应用名称', width: 120 },
  { prop: 'eventType', label: '事件类型', width: 80, slot: 'eventType' },
  { prop: 'resourceType', label: '资源类型', width: 80, slot: 'resourceType' },
  { prop: 'resourceName', label: '资源名称', minWidth: 120, showOverflowTooltip: true },
  { prop: 'success', label: '状态', width: 80, slot: 'success' },
  { prop: 'durationMs', label: '耗时(ms)', width: 80 },
  { prop: 'responseCode', label: '响应码', width: 80 },
  { prop: 'errorMsg', label: '错误信息', minWidth: 150, slot: 'errorMsg', showOverflowTooltip: true },
  { prop: 'createTime', label: '创建时间', width: 160, formatter: 'datetime' }
]

// 按钮配置
const buttons = {
  add: { show: true, type: 'danger', icon: 'Delete', text: '清空日志', permission: 'sso:webhookLog:clear' },
  edit: { show: false },
  delete: { show: false },
  export: { show: false }
}

// 事件类型映射
function getEventTypeTag(type) {
  const tags = { create: 'success', update: 'warning', delete: 'danger' }
  return tags[type] || 'info'
}

function getEventTypeLabel(type) {
  const labels = { create: '创建', update: '更新', delete: '删除' }
  return labels[type] || type
}

// 资源类型映射
function getResourceTypeTag(type) {
  const tags = { user: 'primary', dept: 'success' }
  return tags[type] || 'info'
}

function getResourceTypeLabel(type) {
  const labels = { user: '用户', dept: '部门' }
  return labels[type] || type
}

// 格式化JSON
function formatJson(str) {
  if (!str) return '-'
  try {
    return JSON.stringify(JSON.parse(str), null, 2)
  } catch {
    return str
  }
}

// 查看详情
async function handleDetail(row) {
  try {
    const res = await getWebhookLog(row.id)
    if (res.code === 200) {
      detailData.value = res.data
      detailVisible.value = true
    }
  } catch (e) {
    console.error('获取详情失败:', e)
  }
}

// 清空日志
function handleClear() {
  message.confirm('确定要清空所有推送日志吗？此操作不可恢复。', '警告', { type: 'warning' })
    .then(async () => {
      const res = await clearWebhookLog()
      if (res.code === 200) {
        message.success('清空成功')
        crudRef.refresh()
      }
    })
    .catch(() => {})
}
</script>

<style scoped lang="scss">
.error-text {
  color: var(--el-color-danger);
}
</style>