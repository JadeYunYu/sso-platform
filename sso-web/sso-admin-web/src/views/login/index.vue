<template>
  <div class="login-container">
    <div class="login-card">
      <div class="login-logo">
        <h1>SSO管理后台</h1>
      </div>
      <!-- 加载状态 -->
      <div v-if="loading" class="loading-state">
        <el-icon class="is-loading" :size="32"><Loading /></el-icon>
        <p>{{ loadingText }}</p>
      </div>
      <!-- 错误提示 -->
      <el-alert
        v-else-if="errorMsg"
        type="error"
        :title="errorMsg"
        :closable="true"
        show-icon
        @close="errorMsg = ''"
      />
      <!-- 正常状态：等待跳转 -->
      <div v-else class="login-waiting">
        <el-alert type="info" :closable="false" show-icon>
          正在跳转到SSO登录页面...
        </el-alert>
      </div>
    </div>
  </div>
</template>

<script setup name="AdminLogin">
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Loading } from '@element-plus/icons-vue'
import { casLogin } from 'sso-shared/api/sso'
import { setToken, setTgt, getToken, getTgt, removeToken, removeTgt } from 'sso-shared/utils/auth'

const router = useRouter()
const route = useRoute()

const loading = ref(false)
const loadingText = ref('正在处理登录...')
const errorMsg = ref('')

/**
 * SSO管理后台登录页
 *
 * 核心思想：
 * - 前端不配置 SSO 登录地址，所有跳转逻辑由后端接口决定
 * - 调用后端 /sso/cas/login 接口
 * - 后端返回 redirect → 跳转到 SSO 登录页
 * - 后端返回 token → 验证成功，存储并跳转目标页面
 *
 * 流程：
 * 1. 有 ticket 回调 → 调用接口验证 → 存储 token → 跳转目标页面
 * 2. 已有凭证 → 直接跳转目标页面
 * 3. 无凭证 → 调用接口获取 SSO 登录地址 → 跳转
 */
onMounted(async () => {
  debugger
  const ticket = route.query.ticket
  const redirectUri = route.query.redirect_uri || route.query.redirect || '/dashboard'

  // ===== 场景1: 有 ticket 回调 → 验证 ticket =====
  if (ticket) {
    loading.value = true
    loadingText.value = '正在验证登录信息...'
    await handleCasLogin(ticket, redirectUri)
    return
  }

  // ===== 场景2: 已有凭证 → 直接跳转 =====
  const hasToken = getToken()
  const hasTgt = getTgt()

  if (hasToken && hasTgt) {
    // 已登录，直接跳转到目标页面
    router.push(redirectUri)
    return
  }

  // ===== 场景3: 无凭证 → 调用接口获取 SSO 登录地址 =====
  loading.value = true
  loadingText.value = '正在跳转到SSO登录页...'
  await handleCasLogin(null, redirectUri)
})

/**
 * 处理 CAS 登录
 * 调用后端 /sso/cas/login 接口
 */
async function handleCasLogin(ticket, redirectUri) {
  try {
    // 构建 service URL（当前应用的回调地址）
    const serviceUrl = window.location.origin + '/login'

    console.log('[AdminLogin] 调用CAS登录接口:', { ticket, serviceUrl, redirectUri })

    const res = await casLogin({
      ticket: ticket,
      service: serviceUrl,
      redirectUri: redirectUri
    })

    console.log('[AdminLogin] CAS登录接口响应:', res)

    if (res.code === 200 && res.data) {
      const { redirect, token, tgtId, msg } = res.data

      // ===== 有 token → 验证成功 =====
      if (token) {
        setToken(token)
        if (tgtId) {
          setTgt(tgtId)
        }

        console.log('[AdminLogin] Ticket验证成功，准备跳转:', redirect)

        ElMessage.success('登录成功')
        router.push(redirect || redirectUri)
        return
      }

      // ===== 有 msg（错误信息） =====
      if (msg) {
        errorMsg.value = msg
        loading.value = false
        return
      }

      // ===== 有 redirect → 跳转到 SSO 登录页 =====
      if (redirect) {
        console.log('[AdminLogin] 跳转到SSO登录页:', redirect)
        window.location.href = redirect
        return
      }

      // 兜底：无 redirect 也无 token
      errorMsg.value = '登录异常，请重试'
      loading.value = false
    } else {
      errorMsg.value = res.msg || '登录请求失败'
      loading.value = false
    }
  } catch (err) {
    console.error('[AdminLogin] CAS登录异常:', err)
    removeToken()
    removeTgt()
    errorMsg.value = err.message || '登录请求失败，请重试'
    loading.value = false
  }
}
</script>

<style scoped lang="scss">
.login-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1e3c72 0%, #2a5298 100%);
}

.login-card {
  width: 400px;
  padding: 40px;
  background: var(--card-bg, #fff);
  border-radius: 12px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.3);
}

.login-logo {
  text-align: center;
  margin-bottom: 30px;

  h1 {
    font-size: 24px;
    color: var(--el-color-primary, #409eff);
    margin: 0;
  }
}

.loading-state {
  text-align: center;
  padding: 20px 0;

  p {
    margin-top: 16px;
    color: #666;
  }
}

.login-waiting {
  text-align: center;
}
</style>