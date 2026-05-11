<template>
  <el-dialog
    v-model="visible"
    title="消息详情"
    width="700px"
    append-to-body
    draggable
    :fullscreen="fullscreen"
    @close="handleClose"
  >
    <template #header="{ close, titleId, titleClass }">
      <div class="dialog-header">
        <span :id="titleId" :class="titleClass">消息详情</span>
        <el-button type="primary" link @click="toggleFullscreen">
          <el-icon><FullScreen /></el-icon>
        </el-button>
      </div>
    </template>
    <div v-loading="loading">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="消息类型">
          <dict-tag :options="message_type" :value="detail.messageType" />
        </el-descriptions-item>
        <el-descriptions-item label="消息时间">
          {{ parseTime(detail.createTime) }}
        </el-descriptions-item>
        <el-descriptions-item label="消息标题" :span="2">
          {{ detail.title }}
        </el-descriptions-item>
        <el-descriptions-item label="消息内容" :span="2">
          <div class="message-content">{{ detail.content }}</div>
        </el-descriptions-item>
      </el-descriptions>
    </div>
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="visible = false">关闭</el-button>
        <el-button v-if="detail.bizUrl" type="primary" @click="handleGoProcess">
          去处理
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup name="SiteMessageDialog">
import { useRouter } from 'vue-router'
import { FullScreen } from '@element-plus/icons-vue'
import { getSiteMessage, markAsRead } from '@/api/system/siteMessage'
import emitter, { EVENT_TYPES } from 'sso-shared/utils/eventBus'
import { useDict } from '@/composables'
import { parseTime } from 'sso-shared/utils/dateUtils'
import { DictTag } from 'sso-shared/components'

const { message_type } = useDict('message_type')

const router = useRouter()

const visible = defineModel({ type: Boolean, default: false })
const messageId = defineModel('messageId', { type: Number, default: null })

const loading = ref(false)
const detail = ref({})
const fullscreen = ref(false)

// 切换全屏
function toggleFullscreen() {
  fullscreen.value = !fullscreen.value
}

// 获取详情并自动标记已读
async function getDetail() {
  if (!messageId.value) return
  loading.value = true
  try {
    const res = await getSiteMessage(messageId.value)
    detail.value = res.data || {}
    // 获取详情后自动标记已读
    if (detail.value.isRead === '0') {
      await markAsRead(messageId.value)
      detail.value.isRead = '1'
      // 触发事件刷新未读数
      emitter.emit(EVENT_TYPES.REFRESH_UNREAD)
    }
  } catch (error) {
    console.error('获取消息详情失败', error)
  } finally {
    loading.value = false
  }
}

// 去处理
function handleGoProcess() {
  visible.value = false
  if (detail.value.bizUrl) {
    router.push(detail.value.bizUrl)
  }
}

function handleClose() {
  detail.value = {}
  fullscreen.value = false
}

// 监听显示状态
watch(visible, (newVal) => {
  if (newVal && messageId.value) {
    getDetail()
  }
})

defineExpose({
  refresh: getDetail
})
</script>

<style lang="scss" scoped>
.dialog-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
}

.message-content {
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>