<template>
  <el-popover
    placement="bottom"
    :width="360"
    trigger="hover"
    @show="handleShow"
  >
    <template #reference>
      <div class="notify-bell" :class="{ 'has-unread': totalUnreadCount > 0 }">
        <el-badge :value="totalUnreadCount" :hidden="totalUnreadCount === 0" :max="99">
          <el-icon :size="22" :class="{ 'bell-shake': totalUnreadCount > 0 }">
            <Bell />
          </el-icon>
        </el-badge>
      </div>
    </template>

    <!-- 消息面板 -->
    <div class="notify-panel">
      <div class="notify-header">
        <span class="notify-title">通知消息</span>
      </div>

      <el-tabs v-model="activeTab" class="notify-tabs" @tab-change="handleTabChange">
        <el-tab-pane name="notice">
          <template #label>
            <span>通知公告<el-badge v-if="noticeUnreadCount > 0" :value="noticeUnreadCount" class="tab-badge" /></span>
          </template>
        </el-tab-pane>
        <el-tab-pane name="message">
          <template #label>
            <span>站内信<el-badge v-if="messageUnreadCount > 0" :value="messageUnreadCount" class="tab-badge" /></span>
          </template>
        </el-tab-pane>
      </el-tabs>

      <div v-loading="loading" class="notify-list">
        <!-- 通知公告列表 -->
        <template v-if="activeTab === 'notice'">
          <template v-if="noticeList.length > 0">
            <div
              v-for="item in noticeList"
              :key="item.noticeId"
              class="notify-item"
              :class="{ unread: !item.isRead }"
              @click="handleNoticeClick(item)"
            >
              <div class="notify-icon">
                <el-icon :size="20" class="NOTICE">
                  <Document />
                </el-icon>
              </div>
              <div class="notify-content">
                <div class="notify-item-title">
                  <el-icon v-if="item.isTop === 1" class="top-icon"><Top /></el-icon>
                  {{ item.noticeTitle }}
                  <el-tag :type="item.isRead ? 'success' : 'danger'" size="small" class="read-tag">
                    {{ item.isRead ? '已读' : '未读' }}
                  </el-tag>
                </div>
                <div class="notify-desc">{{ item.summary || '暂无摘要' }}</div>
                <div class="notify-time">{{ formatTime(item.publishTime) }}</div>
              </div>
            </div>
          </template>
          <el-empty v-else description="暂无通知公告" :image-size="60" />
        </template>

        <!-- 站内信列表 -->
        <template v-else>
          <template v-if="messageList.length > 0">
            <div
              v-for="msg in messageList"
              :key="msg.messageId"
              class="notify-item"
              :class="{ unread: msg.isRead === '0' }"
              @click="handleMessageClick(msg)"
            >
              <div class="notify-icon">
                <el-icon :size="20" :class="msg.messageType">
                  <Warning v-if="msg.messageType === 'ALARM'" />
                  <Bell v-else-if="msg.messageType === 'NOTICE'" />
                  <Document v-else-if="msg.messageType === 'TASK'" />
                  <CircleCheck v-else />
                </el-icon>
              </div>
              <div class="notify-content">
                <div class="notify-item-title">
                  {{ msg.title }}
                  <el-tag :type="msg.isRead === '1' ? 'success' : 'danger'" size="small" class="read-tag">
                    {{ msg.isRead === '1' ? '已读' : '未读' }}
                  </el-tag>
                </div>
                <div class="notify-desc">{{ msg.content }}</div>
                <div class="notify-time">{{ formatTime(msg.createTime) }}</div>
              </div>
            </div>
          </template>
          <el-empty v-else description="暂无站内信" :image-size="60" />
        </template>
      </div>

      <div class="notify-footer">
        <el-button type="primary" link @click="handleGoMore">
          查看更多
        </el-button>
      </div>
    </div>
  </el-popover>
</template>

<script setup>
/**
 * NotifyBell 通知铃铛组件
 *
 * @description 通用的消息通知铃铛组件，显示通知公告和站内信
 * 点击消息时通过事件通知父组件，由父组件控制弹窗显示
 *
 * @example
 * <NotifyBell
 *   @notice-click="handleNoticeClick"
 *   @message-click="handleMessageClick"
 *   @go-more="handleGoMore"
 * />
 *
 * // 父组件处理
 * const noticeDialogVisible = ref(false)
 * const currentNoticeId = ref(null)
 * function handleNoticeClick({ item, noticeId }) {
 *   currentNoticeId.value = noticeId
 *   noticeDialogVisible.value = true
 * }
 */
import { Bell, Warning, Document, CircleCheck, Top } from '@element-plus/icons-vue'
import { getUnreadCount, getRecentMessages } from 'sso-shared/api/siteMessage'
import { listMyNotice, getNoticeUnreadCount } from 'sso-shared/api/notice'
import emitter, { EVENT_TYPES } from 'sso-shared/utils/eventBus'
import { formatTime } from 'sso-shared/utils/dateUtils'

const emits = defineEmits(['notice-click', 'message-click', 'go-more'])

const loading = ref(false)
const activeTab = ref('notice')

// 通知公告
const noticeList = ref([])
const noticeUnreadCount = ref(0)

// 站内信
const messageList = ref([])
const messageUnreadCount = ref(0)

// 总未读数
const totalUnreadCount = computed(() => {
  return noticeUnreadCount.value + messageUnreadCount.value
})

let pollingTimer = null

// 获取通知公告列表和未读数
async function fetchNoticeData() {
  try {
    const [listRes, unreadCountRes] = await Promise.all([
      listMyNotice({ pageNum: 1, pageSize: 5 }),
      getNoticeUnreadCount()
    ])
    noticeList.value = listRes.rows || []
    noticeUnreadCount.value = unreadCountRes.data
  } catch (error) {
    console.error('获取通知公告失败', error)
  }
}

// 获取站内信未读数
async function fetchMessageUnreadCount() {
  try {
    const res = await getUnreadCount()
    messageUnreadCount.value = res.data?.total || 0
  } catch (error) {
    console.error('获取站内信未读数失败', error)
  }
}

// 获取站内信列表
async function fetchMessageList() {
  try {
    const res = await getRecentMessages(5)
    messageList.value = res.data || []
  } catch (error) {
    console.error('获取站内信失败', error)
  }
}

// 面板显示时刷新数据
function handleShow() {
  if (activeTab.value === 'notice') {
    fetchNoticeData()
  } else {
    fetchMessageList()
  }
}

// Tab切换
function handleTabChange(tab) {
  loading.value = true
  if (tab === 'notice') {
    fetchNoticeData().finally(() => loading.value = false)
  } else {
    fetchMessageList().finally(() => loading.value = false)
  }
}

// 点击通知公告 - 通知父组件处理弹窗
function handleNoticeClick(item) {
  // 更新本地消息状态（未读数由事件统一处理）
  item.isRead = true
  emits('notice-click', { item, noticeId: item.noticeId })
}

// 点击站内信 - 通知父组件处理弹窗
function handleMessageClick(msg) {
  // 更新本地消息状态
  msg.isRead = '1'
  emits('message-click', { msg, messageId: msg.messageId })
}

// 查看更多（由各项目处理路由跳转）
function handleGoMore() {
  emits('go-more', activeTab.value)
}

// 刷新所有数据
function refreshAll() {
  fetchNoticeData()
  fetchMessageUnreadCount()
}

// 监听未读数刷新事件
function setupEventListeners() {
  emitter.on(EVENT_TYPES.REFRESH_UNREAD, refreshAll)
}

// 移除事件监听
function removeEventListeners() {
  emitter.off(EVENT_TYPES.REFRESH_UNREAD, refreshAll)
}

// 暴露刷新方法供外部调用
defineExpose({
  refresh: refreshAll
})

onMounted(() => {
  refreshAll()
  setupEventListeners()
  // 30秒轮询
  pollingTimer = setInterval(refreshAll, 30000)
})

onUnmounted(() => {
  if (pollingTimer) {
    clearInterval(pollingTimer)
  }
  removeEventListeners()
})
</script>

<style lang="scss" scoped>
.notify-bell {
  height: 100%;
  display: flex;
  align-items: center;
  padding: 0 8px;
  cursor: pointer;

  :deep(.el-badge) {
    display: flex;
    align-items: center;
    line-height: 1;
  }

  &.has-unread {
    .el-icon {
      color: #f56c6c;
    }
  }

  .bell-shake {
    animation: shake 0.5s ease-in-out infinite;
  }
}

@keyframes shake {
  0%, 100% { transform: rotate(0); }
  25% { transform: rotate(15deg); }
  75% { transform: rotate(-15deg); }
}

.notify-panel {
  .notify-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding-bottom: 8px;
    border-bottom: 1px solid #eee;

    .notify-title {
      font-weight: 600;
      font-size: 14px;
    }
  }

  .notify-tabs {
    margin-top: 8px;

    :deep(.el-tabs__header) {
      margin-bottom: 8px;
    }

    :deep(.el-tabs__nav-wrap::after) {
      display: none;
    }

    :deep(.el-tabs__item) {
      font-size: 12px;
      padding: 0 12px;
    }

    .tab-badge {
      margin-left: 4px;

      :deep(.el-badge__content) {
        font-size: 10px;
        height: 14px;
        line-height: 14px;
        padding: 0 4px;
      }
    }
  }

  .notify-list {
    max-height: 300px;
    overflow-y: auto;
  }

  .notify-item {
    display: flex;
    padding: 12px;
    border-radius: 4px;
    cursor: pointer;
    transition: background 0.2s;

    &:hover {
      background: #f5f7fa;
    }

    &.unread {
      background: #ecf5ff;

      .notify-item-title {
        font-weight: 600;
      }

      &:hover {
        background: #d9ecff;
      }
    }

    .notify-icon {
      flex-shrink: 0;
      margin-right: 12px;
      display: flex;
      align-items: center;
      justify-content: center;

      .ALARM { color: #f56c6c; }
      .NOTICE { color: #409eff; }
      .TASK { color: #67c23a; }
      .REVIEW { color: #e6a23c; }
    }

    .notify-content {
      flex: 1;
      min-width: 0;

      .notify-item-title {
        font-size: 14px;
        color: #303133;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
        display: flex;
        align-items: center;
        gap: 4px;

        .top-icon {
          color: #e6a23c;
          font-size: 14px;
        }

        .read-tag {
          flex-shrink: 0;
          margin-left: auto;
        }
      }

      .notify-desc {
        font-size: 12px;
        color: #909399;
        margin: 4px 0;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }

      .notify-time {
        font-size: 12px;
        color: #c0c4cc;
      }
    }
  }

  .notify-footer {
    text-align: center;
    padding-top: 8px;
    border-top: 1px solid #eee;
    margin-top: 8px;
  }
}
</style>