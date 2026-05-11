<template>
  <div class="error-container">
    <div class="error-content">
      <div class="error-code">404</div>
      <div class="error-message">页面不存在</div>
      <div class="error-desc">您访问的页面可能已被移除或暂时不可用</div>
      <el-button type="primary" @click="goHome">
        返回首页
      </el-button>
    </div>
  </div>
</template>

<script setup name="NotFound">
import { useRouter } from 'vue-router'

const router = useRouter()

function goHome() {
  router.push('/')
}
</script>

<style scoped lang="scss">
.error-container {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--main-bg);
}

.error-content {
  text-align: center;
}

.error-code {
  font-size: 120px;
  font-weight: 600;
  color: var(--el-color-primary);
  line-height: 1;
}

.error-message {
  font-size: 24px;
  color: var(--el-text-color-primary);
  margin-top: 20px;
}

.error-desc {
  font-size: 14px;
  color: var(--el-text-color-secondary);
  margin-top: 10px;
  margin-bottom: 30px;
}
</style>