<template>
  <el-dialog
    v-model="visible"
    :title="detail.noticeTitle"
    width="1000px"
    append-to-body
    draggable
    :fullscreen="fullscreen"
    @close="handleClose"
  >
    <template #header="{ close, titleId, titleClass }">
      <div class="dialog-header">
        <span :id="titleId" :class="titleClass">{{ detail.noticeTitle }}</span>
        <el-button type="primary" link @click="toggleFullscreen">
          <el-icon><FullScreen /></el-icon>
        </el-button>
      </div>
    </template>
    <div v-loading="loading">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="公告类型">
          <dict-tag :options="sys_notice_type" :value="detail.noticeType" />
        </el-descriptions-item>
        <el-descriptions-item label="发布来源">
          <span v-if="detail.source">{{ detail.source }}</span>
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item label="发布人">{{ detail.createByName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="发布时间">
          {{ detail.publishTime ? detail.publishTime : '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="标签" :span="2" v-if="detail.tagList && detail.tagList.length > 0">
          <el-tag v-for="tag in detail.tagList" :key="tag" class="tag-item">{{ tag }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="附件" :span="2" v-if="detail.attachments && detail.attachments.length > 0">
          <div class="attachment-list">
            <div v-for="file in detail.attachments" :key="file.ossId" class="attachment-item">
              <el-icon><Document /></el-icon>
              <el-link type="primary" :href="file.url" target="_blank">{{ file.originalName }}</el-link>
            </div>
          </div>
        </el-descriptions-item>
        <el-descriptions-item label="公告内容" :span="2">
          <div class="notice-content" v-html="detail.noticeContent"></div>
        </el-descriptions-item>
      </el-descriptions>
    </div>
  </el-dialog>
</template>

<script setup name="NoticeViewDialog">
import { viewNotice } from '@/api/system/notice'
import { Document, FullScreen } from '@element-plus/icons-vue'
import emitter, { EVENT_TYPES } from 'sso-shared/utils/eventBus'
import { useDict } from '@/composables'
import { DictTag } from 'sso-shared/components'

const { sys_notice_type } = useDict('sys_notice_type')

const visible = defineModel({ type: Boolean, default: false })
const noticeId = defineModel('noticeId', { type: Number, default: null })
// 是否已读状态（由父组件传入）
const isRead = defineModel('isRead', { type: Boolean, default: false })

const loading = ref(false)
const detail = ref({})
const fullscreen = ref(false)

// 监听显示状态变化
watch(visible, (newVal) => {
  if (newVal && noticeId.value) {
    getDetail()
  }
})

// 获取公告详情（会增加阅读量和标记已读）
function getDetail() {
  loading.value = true
  // 记录打开前的已读状态
  const wasUnread = !isRead.value
  viewNotice(noticeId.value).then(res => {
    detail.value = res.data || {}
    loading.value = false
    // 如果之前是未读状态，触发事件刷新未读数
    if (wasUnread) {
      emitter.emit(EVENT_TYPES.REFRESH_UNREAD)
    }
    // 更新本地已读状态
    isRead.value = true
  }).catch(() => {
    loading.value = false
  })
}

// 切换全屏
function toggleFullscreen() {
  fullscreen.value = !fullscreen.value
}

function handleClose() {
  detail.value = {}
  fullscreen.value = false
}

defineExpose({
  // 暴露刷新方法，供父组件调用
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

.tag-item {
  margin-right: 8px;
}

.attachment-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.attachment-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.notice-content {
  max-height: 400px;
  overflow-y: auto;
  padding: 10px 0;
  line-height: 1.8;

  :deep(img) {
    max-width: 100%;
  }
}
</style>