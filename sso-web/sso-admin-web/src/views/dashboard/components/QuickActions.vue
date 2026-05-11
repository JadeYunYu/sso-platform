<template>
  <el-card class="quick-actions-card" shadow="hover">
    <template #header>
      <span>快捷操作</span>
    </template>
    <div class="action-buttons">
      <div class="action-item" @click="$router.push('/user')">
        <el-icon class="action-icon"><User /></el-icon>
        <span class="action-label">用户管理</span>
      </div>
      <div class="action-item" @click="$router.push('/role')">
        <el-icon class="action-icon"><Avatar /></el-icon>
        <span class="action-label">角色管理</span>
      </div>
      <div class="action-item" @click="$router.push('/app')">
        <el-icon class="action-icon"><Monitor /></el-icon>
        <span class="action-label">应用管理</span>
      </div>
      <div class="action-item" @click="$router.push('/log/auth')">
        <el-icon class="action-icon"><Document /></el-icon>
        <span class="action-label">认证日志</span>
      </div>
    </div>
  </el-card>
</template>

<script setup>
import { User, Avatar, Monitor, Document } from '@element-plus/icons-vue'
</script>

<style scoped lang="scss">
.quick-actions-card {
  height: 100%;

  :deep(.el-card__body) {
    padding: 16px;
  }
}

.action-buttons {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}

.action-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 16px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s;

  &:hover {
    background: var(--el-fill-color-light);
    transform: translateY(-2px);
  }

  .action-icon {
    font-size: 32px;
    color: var(--el-color-primary);
    margin-bottom: 8px;
  }

  .action-label {
    font-size: 14px;
    color: var(--el-text-color-primary);
  }
}
</style>