<template>
  <div class="header-right-toolbar">

    <!-- 通知铃铛 -->
    <notify-bell
      class="toolbar-item"
      @notice-click="handleNoticeClick"
      @message-click="handleMessageClick"
      @go-more="handleGoMore"
    />

    <!-- 搜索 -->
    <header-search class="toolbar-item" />

    <!-- 全屏 -->
    <screenfull class="toolbar-item" />

    <!-- 公告详情弹窗 -->
    <notice-view-dialog
      v-model="noticeDialogVisible"
      v-model:notice-id="currentNoticeId"
      v-model:is-read="currentNoticeIsRead"
    />

    <!-- 站内信详情弹窗 -->
    <site-message-dialog
      v-model="messageDialogVisible"
      v-model:message-id="currentMessageId"
    />
  </div>
</template>

<script setup>
import { NotifyBell, Screenfull } from 'sso-shared/components'
import HeaderSearch from '@/components/NavHeader/HeaderSearch'
import NoticeViewDialog from '@/views/system/notice/components/NoticeViewDialog.vue'
import SiteMessageDialog from '@/components/NavHeader/NotifyBell/SiteMessageDialog.vue'
import { useRouter } from 'vue-router'

const router = useRouter()

// 公告弹窗状态
const noticeDialogVisible = ref(false)
const currentNoticeId = ref(null)
const currentNoticeIsRead = ref(false)

// 站内信弹窗状态
const messageDialogVisible = ref(false)
const currentMessageId = ref(null)

// 点击通知公告
function handleNoticeClick({ item, noticeId }) {
  currentNoticeId.value = noticeId
  currentNoticeIsRead.value = item.isRead
  noticeDialogVisible.value = true
}

// 点击站内信
function handleMessageClick({ msg, messageId }) {
  currentMessageId.value = messageId
  messageDialogVisible.value = true
}

// 查看更多
function handleGoMore(tab) {
  if (tab === 'notice') {
    router.push('/user/profile?tab=notice')
  } else {
    router.push('/user/profile?tab=message')
  }
}
</script>

<style lang="scss" scoped>
.header-right-toolbar {
  display: flex;
  align-items: center;
  margin-left: auto;

  .dashboard-btn {
    margin-right: 8px;
  }

  .toolbar-item {
    display: flex;
    align-items: center;
    padding: 0 10px;
    height: 100%;
    cursor: pointer;
    transition: background 0.3s;

    &:hover {
      background: rgba(0, 0, 0, 0.025);
    }
  }
}
</style>