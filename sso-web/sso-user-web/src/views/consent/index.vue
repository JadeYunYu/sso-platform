<template>
  <div class="consent-container">
    <el-card class="consent-card">
      <template #header>
        <div class="consent-header">
          <h2>授权确认</h2>
          <p class="consent-subtitle">请确认是否授权应用访问您的信息</p>
        </div>
      </template>

      <!-- 加载状态 -->
      <div v-if="loading" class="consent-loading">
        <el-icon class="is-loading" :size="32"><Loading /></el-icon>
        <p>正在加载...</p>
      </div>

      <!-- 授权内容 -->
      <div v-else class="consent-content">
        <div class="app-info">
          <el-icon :size="24" color="#409eff"><Application /></el-icon>
          <span class="app-name">{{ clientName || clientId }}</span>
        </div>

        <el-divider />

        <p class="consent-text">该应用请求获取以下权限：</p>
        <ul class="scope-list">
          <li v-for="item in scopeList" :key="item">
            <el-icon :size="16" color="#67c23a"><Check /></el-icon>
            <span>{{ item }}</span>
          </li>
        </ul>

        <el-alert
          type="info"
          :closable="false"
          show-icon
          class="consent-tip"
        >
          <template #title>
            授权后，该应用可以访问您的基本信息，但不会获取您的密码等敏感信息。
          </template>
        </el-alert>
      </div>

      <template #footer>
        <div class="consent-footer">
          <el-button size="large" @click="denyConsent">拒绝</el-button>
          <el-button type="primary" size="large" :loading="submitting" @click="approveConsent">
            同意授权
          </el-button>
        </div>
      </template>
    </el-card>
  </div>
</template>

<script setup name="Consent">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Loading, Application, Check } from '@element-plus/icons-vue'
import { ssoConsent } from 'sso-shared/api/sso'
import { getTgt } from 'sso-shared/utils/auth'

const route = useRoute()
const router = useRouter()

// ========== 状态 ==========
const loading = ref(true)
const submitting = ref(false)
const clientName = ref('')
const clientId = ref('')
const redirectUri = ref('')
const scope = ref('')
const state = ref('')
const tgtId = ref('')

// ========== 计算属性 ==========
const scopeList = computed(() => {
  if (!scope.value) return ['基本用户信息']
  return scope.value.split(/[,\s]+/).map(s => {
    const scopeMap = {
      'openid': 'OpenID 标识',
      'profile': '个人基本信息',
      'email': '邮箱地址',
      'phone': '手机号码'
    }
    return scopeMap[s] || s
  })
})

// ========== 生命周期 ==========
onMounted(async () => {
  // 解析 URL 参数
  clientId.value = route.query.oauth_client_id || route.query.client_id || ''
  redirectUri.value = route.query.redirect_uri || ''
  scope.value = route.query.scope || 'openid profile'
  state.value = route.query.state || ''

  // 从 Cookie 获取 TGT（改造后 TGT 存储在 Cookie）
  tgtId.value = getTgt() || ''

  // 获取客户端名称（如果前端没有传入）
  if (!clientName.value && clientId.value) {
    // 可以调用 API 获取客户端名称，这里简化处理
    clientName.value = clientId.value
  }

  // 验证必要参数
  if (!clientId.value || !redirectUri.value) {
    ElMessage.error('缺少必要的授权参数')
    setTimeout(() => {
      router.push('/login')
    }, 2000)
    return
  }

  // 检查是否已登录（有 TGT）
  if (!tgtId.value) {
    ElMessage.warning('请先登录')
    // 跳转登录页，带上参数
    const loginUrl = `/login?oauth_client_id=${clientId.value}&redirect_uri=${encodeURIComponent(redirectUri.value)}&scope=${encodeURIComponent(scope.value)}&state=${state.value}`
    router.push(loginUrl)
    return
  }

  loading.value = false
})

// ========== 方法 ==========

/**
 * 同意授权
 */
async function approveConsent() {
  submitting.value = true

  try {
    const res = await ssoConsent({
      oauthClientId: clientId.value,
      redirectUri: redirectUri.value,
      scope: scope.value,
      state: state.value,
      approved: true
    })

    if (res.code === 200 && res.data?.redirectUrl) {
      // 直接跳转回客户端（带授权码）
      window.location.href = res.data.redirectUrl
    } else {
      ElMessage.error(res.msg || '授权失败')
    }
  } catch (err) {
    ElMessage.error('授权请求失败')
    console.error('授权失败:', err)
  } finally {
    submitting.value = false
  }
}

/**
 * 拒绝授权
 */
async function denyConsent() {
  submitting.value = true

  try {
    // 尝试调用后端拒绝接口
    await ssoConsent({
      oauthClientId: clientId.value,
      redirectUri: redirectUri.value,
      scope: scope.value,
      state: state.value,
      approved: false
    })
  } catch (err) {
    console.error('拒绝授权请求失败:', err)
  }

  // 直接跳转回客户端（带错误参数）
  const errorUrl = `${redirectUri.value}?error=access_denied&error_description=${encodeURIComponent('用户拒绝授权')}&state=${state.value}`
  window.location.href = errorUrl
}
</script>

<style scoped lang="scss">
.consent-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #f5f7fa 0%, #e4e7ed 100%);
  padding: 20px;
}

.consent-card {
  width: 450px;
  max-width: 100%;
  border-radius: 12px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.1);
}

.consent-header {
  text-align: center;

  h2 {
    font-size: 20px;
    color: #303133;
    margin: 0 0 8px 0;
  }

  .consent-subtitle {
    font-size: 14px;
    color: #909399;
    margin: 0;
  }
}

.consent-loading {
  text-align: center;
  padding: 40px 0;

  p {
    margin-top: 16px;
    color: #666;
  }
}

.consent-content {
  padding: 10px 0;
}

.app-info {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 10px 0;
}

.app-name {
  font-size: 18px;
  font-weight: 600;
  color: #409eff;
}

.consent-text {
  margin: 15px 0 10px;
  color: #606266;
  font-size: 14px;
}

.scope-list {
  list-style: none;
  padding: 0;
  margin: 0 0 20px 0;

  li {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px 15px;
    background: #f5f7fa;
    border-radius: 6px;
    margin-bottom: 8px;
    color: #606266;
    font-size: 14px;

    &:last-child {
      margin-bottom: 0;
    }
  }
}

.consent-tip {
  margin-top: 15px;
}

.consent-footer {
  display: flex;
  justify-content: center;
  gap: 20px;
  padding-top: 10px;

  .el-button {
    min-width: 120px;
  }
}
</style>