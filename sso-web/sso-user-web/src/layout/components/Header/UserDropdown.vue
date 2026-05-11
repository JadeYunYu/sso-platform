<template>
  <el-popover
    placement="bottom-end"
    :width="200"
    trigger="hover"
    popper-class="user-popover"
  >
    <!-- 触发元素：头像 + 昵称 -->
    <template #reference>
      <div class="user-wrapper">
        <img :src="userStore.userInfo.avatar" class="user-avatar" />
        <span class="user-nickname">{{ userStore.userInfo.nickName }}</span>
      </div>
    </template>

    <!-- Popover 内容 -->
    <div class="user-panel">
      <!-- 用户信息区 -->
      <div class="user-info">
        <img :src="userStore.userInfo.avatar" class="panel-avatar" />
        <div class="user-meta">
          <span class="name">{{ userStore.userInfo.nickName }}</span>
          <span class="account">{{ userStore.userInfo.userName }}</span>
        </div>
      </div>

      <el-divider />

      <!-- 操作按钮区 -->
      <div class="panel-actions">
        <router-link to="/profile" class="action-item">
          <el-icon><User /></el-icon>
          <span>个人信息</span>
        </router-link>
        <div class="action-item logout" @click="logout">
          <el-icon><SwitchButton /></el-icon>
          <span>退出登录</span>
        </div>
      </div>
    </div>
  </el-popover>
</template>

<script setup>
import { ElMessageBox } from 'element-plus'
import { User, SwitchButton } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import useUserStore from '@/store/modules/user'

const userStore = useUserStore()
const router = useRouter()

async function logout() {
  ElMessageBox.confirm('确定注销并退出系统吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    await userStore.logoutAction()
    // 使用 router.resolve 获取完整路径，支持二级部署
    window.location.href = router.resolve('/login').href
  }).catch(() => {})
}
</script>

<style lang="scss" scoped>
.user-wrapper {
  display: flex;
  align-items: center;
  cursor: pointer;
  padding: 0 10px;
  height: 100%;
  transition: background 0.3s;

  &:hover {
    background: rgba(0, 0, 0, 0.025);
  }

  .user-avatar {
    width: 30px;
    height: 30px;
    border-radius: 50%;
    margin-right: 8px;
  }

  .user-nickname {
    font-size: 14px;
    font-weight: bold;
    color: var(--navbar-text);
  }
}

.user-panel {
  .user-info {
    display: flex;
    align-items: center;
    padding: 8px 0;

    .panel-avatar {
      width: 48px;
      height: 48px;
      border-radius: 50%;
      margin-right: 12px;
    }

    .user-meta {
      display: flex;
      flex-direction: column;

      .name {
        font-size: 16px;
        font-weight: 600;
        color: var(--el-text-color-primary);
        margin-bottom: 4px;
      }

      .account {
        font-size: 13px;
        color: var(--el-text-color-secondary);
      }
    }
  }

  .panel-actions {
    .action-item {
      display: flex;
      align-items: center;
      padding: 10px 12px;
      margin: 4px 0;
      border-radius: 6px;
      cursor: pointer;
      transition: background 0.2s;
      color: var(--el-text-color-regular);
      font-size: 14px;

      &:hover {
        background: var(--el-fill-color-light);
        color: var(--el-color-primary);
      }

      .el-icon {
        margin-right: 10px;
        font-size: 16px;
      }

      &.logout {
        &:hover {
          color: var(--el-color-danger);
        }
      }
    }
  }
}
</style>

<style lang="scss">
// Popover 全局样式（不在 scoped 中）
.user-popover {
  padding: 12px !important;
  max-height: none !important;
  overflow: hidden !important;
}
</style>