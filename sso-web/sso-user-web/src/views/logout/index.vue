<template>
  <div class="logout-container">
    <div class="logout-card">
      <el-icon class="is-loading" :size="48" color="#409eff">
        <Loading />
      </el-icon>
      <p class="logout-text">正在退出登录...</p>
    </div>
  </div>
</template>

<script setup>
import { Loading } from '@element-plus/icons-vue'
import { onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { removeToken, removeTgt, getTgt } from 'sso-shared/utils/auth'
import { ssoLogout } from 'sso-shared/api/sso'

const router = useRouter()
const route = useRoute()

onMounted(async () => {
  const tgt = getTgt()
  const redirectUri = route.query.redirect_uri

  if (tgt) {
    try {
      // 调用 SSO 统一退出接口（包含Sa-Token会话销毁和退出通知）
      await ssoLogout({ tgtId: tgt,service: redirectUri})
    } catch (e) {
      console.warn('调用退出接口失败:', e)
    }
  }

  // 清除本地存储的凭证
  removeToken()
  removeTgt()

  // 直接跳转到登录页
  if (redirectUri) {
    router.replace(`/login?service=${encodeURIComponent(redirectUri)}`)
  } else {
    router.replace('/login')
  }
})
</script>

<style lang="scss" scoped>
.logout-container {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.logout-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 40px 60px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
}

.logout-text {
  margin-top: 20px;
  font-size: 16px;
  color: #606266;
}
</style>