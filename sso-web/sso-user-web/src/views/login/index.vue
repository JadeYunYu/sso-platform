<template>
  <div class="login-container">
    <!-- 左侧装饰区 -->
    <div class="login-left">
      <div class="login-left-content">
        <!-- SSO图标 -->
        <div class="sso-icon">
          <svg viewBox="0 0 120 120" class="icon-svg">
            <defs>
              <linearGradient id="grad1" x1="0%" y1="0%" x2="100%" y2="100%">
                <stop offset="0%" style="stop-color:rgba(255,255,255,0.9)" />
                <stop offset="100%" style="stop-color:rgba(255,255,255,0.6)" />
              </linearGradient>
            </defs>
            <!-- 外圆 -->
            <circle cx="60" cy="60" r="50" fill="none" stroke="url(#grad1)" stroke-width="4" />
            <!-- 内圆 -->
            <circle cx="60" cy="60" r="30" fill="none" stroke="url(#grad1)" stroke-width="3" />
            <!-- 连接线 -->
            <line x1="60" y1="10" x2="60" y2="30" stroke="url(#grad1)" stroke-width="3" />
            <line x1="60" y1="90" x2="60" y2="110" stroke="url(#grad1)" stroke-width="3" />
            <line x1="10" y1="60" x2="30" y2="60" stroke="url(#grad1)" stroke-width="3" />
            <line x1="90" y1="60" x2="110" y2="60" stroke="url(#grad1)" stroke-width="3" />
            <!-- 中心钥匙图标 -->
            <circle cx="60" cy="60" r="12" fill="url(#grad1)" />
            <rect x="60" y="72" width="4" height="20" rx="2" fill="url(#grad1)" />
            <rect x="64" y="84" width="8" height="4" rx="1" fill="url(#grad1)" />
            <rect x="64" y="90" width="6" height="4" rx="1" fill="url(#grad1)" />
          </svg>
        </div>
        <!-- 标题 -->
        <h2 class="sso-title">SSO统一登录平台</h2>
        <!-- 特性文案 -->
        <div class="sso-features">
          <div class="feature-item">
            <span class="feature-icon">✓</span>
            <span class="feature-text">单点登录</span>
          </div>
          <div class="feature-item">
            <span class="feature-icon">✓</span>
            <span class="feature-text">一次登录 多处通行</span>
          </div>
          <div class="feature-item">
            <span class="feature-icon">✓</span>
            <span class="feature-text">安全认证 统一管理</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 右侧登录表单区 -->
    <div class="login-right">
      <div class="login-card">
        <!-- 卡片头部 -->
        <div class="login-header">
          <h1>{{ loginTitle }}</h1>
          <p class="login-subtitle">{{ loginSubtitle }}</p>
        </div>

        <!-- 加载状态 -->
        <div v-if="checkingStatus" class="login-loading">
          <el-icon class="is-loading" :size="32">
            <Loading />
          </el-icon>
          <p>正在检查登录状态...</p>
        </div>

        <!-- 登录表单 -->
        <el-form v-else ref="formRef" :model="form" :rules="rules" class="login-form">
          <el-form-item prop="username">
            <el-input
              v-model="form.username"
              placeholder="请输入用户名"
              size="large"
              prefix-icon="User"
              clearable
            />
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              size="large"
              prefix-icon="Lock"
              show-password
              @keyup.enter="handleLogin"
            />
          </el-form-item>

          <el-form-item prop="code">
            <div class="captcha-row">
              <el-input
                v-model="form.code"
                placeholder="请输入验证码"
                size="large"
                prefix-icon="Key"
                clearable
                maxlength="4"
                @keyup.enter="handleLogin"
              />
              <div class="captcha-img" @click="refreshCaptcha">
                <img v-if="captchaImg" :src="captchaImg" alt="验证码" />
                <el-icon v-else class="is-loading" :size="24"><Loading /></el-icon>
              </div>
            </div>
          </el-form-item>

          <el-form-item class="login-options">
            <el-checkbox v-model="form.rememberMe">记住登录</el-checkbox>
          </el-form-item>

          <el-form-item>
            <el-button
              type="primary"
              size="large"
              class="login-btn"
              :loading="loading"
              @click="handleLogin"
            >
              登 录
            </el-button>
          </el-form-item>
        </el-form>

        <!-- 错误提示 -->
        <el-alert
          v-if="errorMsg"
          type="error"
          :title="errorMsg"
          :closable="true"
          show-icon
          class="login-error"
          @close="errorMsg = ''"
        />

        <!-- 来源应用提示 -->
        <div v-if="sourceTip" class="login-source">
          <el-icon :size="16"><Link /></el-icon>
          <span>{{ sourceTip }}</span>
        </div>
      </div>

      <!-- OAuth2授权确认弹窗 -->
      <el-dialog
        v-model="showConsentDialog"
        title="授权确认"
        width="400px"
        :close-on-click-modal="false"
      >
        <div class="consent-content">
          <p>应用 <strong>{{ consentClientName }}</strong> 请求获取以下权限：</p>
          <ul class="scope-list">
            <li v-for="item in consentScopeList" :key="item">{{ item }}</li>
          </ul>
        </div>
        <template #footer>
          <div class="consent-footer">
            <el-button @click="denyConsent">拒绝</el-button>
            <el-button type="primary" @click="approveConsent">同意授权</el-button>
          </div>
        </template>
      </el-dialog>
    </div>
  </div>
</template>

<script setup name="Login">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Loading, Link } from '@element-plus/icons-vue'
import { getCaptcha, checkLoginStatus, ssoLogin, ssoConsent } from 'sso-shared/api/sso'
import { setToken, setTgt, getToken, getTgt } from 'sso-shared/utils/auth'

const route = useRoute()
const router = useRouter()

// ========== 状态 ==========
const checkingStatus = ref(true)
const loading = ref(false)
const errorMsg = ref('')
const formRef = ref(null)

// 验证码
const captchaImg = ref('')
const captchaUuid = ref('')

// 登录模式参数（从URL解析）
const loginParams = reactive({
  service: '',           // CAS模式：服务URL
  oauthClientId: '',     // OAuth2模式：客户端ID
  redirectUri: '',
  scope: '',
  state: '',
  continue: ''           // OAuth2模式：登录成功后继续授权流程的地址
})

// OAuth2授权弹窗
const showConsentDialog = ref(false)
const consentClientName = ref('')
const consentScopeList = ref([])

// 表单数据
const form = reactive({
  username: '',
  password: '',
  code: '',
  rememberMe: false
})

// 表单验证规则
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 4, message: '密码长度至少4位', trigger: 'blur' }
  ],
  code: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
}

// ========== 计算属性 ==========

// 登录模式
const loginMode = computed(() => {
  if (loginParams.service) return 'cas'
  if (loginParams.oauthClientId) return 'oauth2'
  return 'direct'
})

// 登录标题
const loginTitle = computed(() => {
  if (loginMode.value === 'cas') return '应用登录认证'
  if (loginMode.value === 'oauth2') return 'OAuth2授权登录'
  return '统一身份认证平台'
})

// 登录副标题
const loginSubtitle = computed(() => {
  if (loginMode.value === 'cas') return '登录后将自动跳转到目标应用'
  if (loginMode.value === 'oauth2') return '登录后将进行授权确认'
  return '请输入您的账号信息'
})

// 来源提示
const sourceTip = computed(() => {
  if (loginMode.value === 'cas') {
    return '登录后将跳转到目标应用'
  }
  if (loginMode.value === 'oauth2' && consentClientName.value) {
    return `登录后将授权：${consentClientName.value}`
  }
  return ''
})

// ========== 方法 ==========

// 获取验证码
async function refreshCaptcha() {
  captchaImg.value = ''
  try {
    const res = await getCaptcha()
    if (res.code === 200) {
      captchaImg.value = 'data:image/png;base64,' + res.data.img
      captchaUuid.value = res.data.uuid
    }
  } catch (err) {
    console.error('获取验证码失败:', err)
  }
}

// 解析scope列表
function parseScopeList(scope) {
  if (!scope) return ['基本用户信息']
  return scope.split(' ').map(s => {
    const scopeMap = {
      'openid': 'OpenID标识',
      'profile': '个人基本信息',
      'email': '邮箱信息',
      'phone': '手机号码'
    }
    return scopeMap[s] || s
  })
}

// 页面加载
onMounted(async () => {
  // 解析URL参数
  loginParams.service = route.query.service || ''
  loginParams.oauthClientId = route.query.oauth_client_id || route.query.client_id || ''
  loginParams.redirectUri = route.query.redirect_uri || ''
  loginParams.scope = route.query.scope || 'openid profile'
  loginParams.state = route.query.state || ''
  loginParams.continue = route.query.continue || ''  // OAuth2标准流程：登录后继续授权

  // 检查登录状态
  await checkStatus()
})

// 检查登录状态
async function checkStatus() {
  checkingStatus.value = true

  // 检查是否已有token（直接登录模式）
  const existingToken = getToken()
  if (existingToken && loginMode.value === 'direct') {
    router.push('/home')
    return
  }

  try {
    // 获取 tgtId，传递给后端验证
    const tgtId = getTgt()
    const res = await checkLoginStatus({
      service: loginParams.service,
      oauthClientId: loginParams.oauthClientId,
      redirectUri: loginParams.redirectUri,
      scope: loginParams.scope,
      state: loginParams.state,
      tgtId: tgtId  // 传递 tgtId 给后端验证
    })

    if (res.code === 200) {
      if (res.data.needLogin === false) {
        // 已登录
        if (res.data.redirectUrl) {
          // 有重定向URL，直接跳转
          window.location.href = res.data.redirectUrl
          return
        }
        if (res.data.needConsent) {
          // OAuth2模式需要授权确认
          showConsentDialog.value = true
          consentClientName.value = res.data.clientName || loginParams.oauthClientId
          consentScopeList.value = parseScopeList(res.data.scope)
          checkingStatus.value = false
          refreshCaptcha()
          return
        }
        // 直接登录模式已登录
        router.push('/home')
        return
      }

      // 需要登录，显示表单
      checkingStatus.value = false
      refreshCaptcha()

      // OAuth2模式，记录客户端名称用于显示
      if (loginMode.value === 'oauth2' && res.data.clientName) {
        consentClientName.value = res.data.clientName
      }
    } else {
      checkingStatus.value = false
      errorMsg.value = res.msg || '检查登录状态失败'
      refreshCaptcha()
    }
  } catch (err) {
    checkingStatus.value = false
    console.error('检查登录状态失败:', err)
    refreshCaptcha()
  }
}

// 统一登录提交
async function handleLogin() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  loading.value = true
  errorMsg.value = ''

  try {
    // 构建统一登录请求参数
    const loginData = {
      // 通用参数
      username: form.username,
      password: form.password,
      clientId: import.meta.env.VITE_APP_CLIENT_ID,              // Sa-Token 客户端
      grantType: 'password',       // 授权类型
      code: form.code,
      uuid: captchaUuid.value,
      // 模式参数
      service: loginParams.service,
      oauthClientId: loginParams.oauthClientId,
      redirectUri: loginParams.redirectUri,
      scope: loginParams.scope,
      state: loginParams.state
    }

    const res = await ssoLogin(loginData)

    if (res.code === 200) {
      ElMessage.success('登录成功')

      // 保存 Token 和 TGT
      if (res.data.access_token) {
        setToken(res.data.access_token)
      }
      if (res.data.tgtId) {
        setTgt(res.data.tgtId)
      }

      // 根据响应处理后续逻辑
      if (loginParams.continue) {
        // OAuth2 标准流程：有 continue 参数，跳转回授权端点继续流程
        // 此时浏览器已携带 Sso-TGT Cookie，授权端点会检测到已登录
        window.location.href = loginParams.continue
      } else if (res.data.redirectUrl) {
        // CAS/OAuth2模式：有重定向URL，直接跳转
        window.location.href = res.data.redirectUrl
      } else if (res.data.needConsent) {
        // OAuth2模式：需要授权确认
        showConsentDialog.value = true
        consentClientName.value = res.data.clientName || loginParams.oauthClientId
        consentScopeList.value = parseScopeList(res.data.scope)
      } else {
        // 直接登录模式：跳转首页
        router.push('/home')
      }
    } else {
      errorMsg.value = res.msg || '登录失败'
      refreshCaptcha()
    }
  } catch (err) {
    errorMsg.value = err.message || '登录请求失败'
    refreshCaptcha()
  } finally {
    loading.value = false
  }
}

// OAuth2授权确认 - 同意
async function approveConsent() {
  showConsentDialog.value = false
  loading.value = true

  try {
    const res = await ssoConsent({
      oauthClientId: loginParams.oauthClientId,
      redirectUri: loginParams.redirectUri,
      scope: loginParams.scope,
      state: loginParams.state,
      approved: true
    })

    if (res.code === 200) {
      window.location.href = res.data.redirectUrl
    } else {
      ElMessage.error(res.msg || '授权失败')
    }
  } catch (err) {
    ElMessage.error('授权请求失败')
  } finally {
    loading.value = false
  }
}

// OAuth2授权确认 - 拒绝
async function denyConsent() {
  showConsentDialog.value = false

  try {
    const res = await ssoConsent({
      oauthClientId: loginParams.oauthClientId,
      redirectUri: loginParams.redirectUri,
      scope: loginParams.scope,
      state: loginParams.state,
      approved: false
    })

    // 拒绝后跳转到错误URL
    window.location.href = res.data.redirectUrl
  } catch (err) {
    // 直接构建错误URL跳转
    const errorUrl = `${loginParams.redirectUri}?error=access_denied&state=${loginParams.state}`
    window.location.href = errorUrl
  }
}
</script>

<style scoped lang="scss">
.login-container {
  min-height: 100vh;
  display: flex;
  background: #f5f7fa;
}

// 左侧装饰区
.login-left {
  width: 40%;
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  flex-shrink: 0;

  // 背景装饰圆
  &::before {
    content: '';
    position: absolute;
    top: 10%;
    left: 20%;
    width: 200px;
    height: 200px;
    background: rgba(255, 255, 255, 0.1);
    border-radius: 50%;
  }

  &::after {
    content: '';
    position: absolute;
    bottom: 15%;
    right: 10%;
    width: 150px;
    height: 150px;
    background: rgba(255, 255, 255, 0.08);
    border-radius: 50%;
  }
}

.login-left-content {
  text-align: center;
  color: #fff;
  z-index: 1;
}

.sso-icon {
  margin-bottom: 30px;

  .icon-svg {
    width: 100px;
    height: 100px;
    animation: pulse 3s ease-in-out infinite;
  }
}

@keyframes pulse {
  0%, 100% {
    transform: scale(1);
    opacity: 1;
  }
  50% {
    transform: scale(1.05);
    opacity: 0.9;
  }
}

.sso-title {
  font-size: 28px;
  font-weight: 600;
  margin-bottom: 40px;
  letter-spacing: 4px;
}

.sso-features {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.feature-item {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  font-size: 16px;
}

.feature-icon {
  width: 24px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.2);
  border-radius: 50%;
  font-size: 12px;
}

.feature-text {
  opacity: 0.9;
}

// 右侧登录表单区
.login-right {
  flex: 1;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
  box-sizing: border-box;
}

.login-card {
  width: 450px;
  padding: 40px 40px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.1);
  box-sizing: border-box;
}

.login-header {
  text-align: center;
  margin-bottom: 35px;

  h1 {
    font-size: 24px;
    color: #303133;
    margin: 0 0 10px 0;
    font-weight: 600;
  }

  .login-subtitle {
    font-size: 14px;
    color: #909399;
    margin: 0;
  }
}

.login-loading {
  text-align: center;
  padding: 40px 0;

  p {
    margin-top: 16px;
    color: #666;
  }
}

.login-form {
  width: 100%;

  .el-form-item {
    margin-bottom: 22px;
  }

  :deep(.el-input__wrapper) {
    border-radius: 8px;
  }

  .captcha-row {
    display: flex;
    gap: 12px;

    .el-input {
      flex: 1;
    }
  }

  .captcha-img {
    width: 120px;
    height: 40px;
    border-radius: 8px;
    background: #f5f7fa;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    overflow: hidden;
    border: 1px solid #dcdfe6;

    &:hover {
      border-color: #c0c4cc;
    }

    img {
      width: 100%;
      height: 100%;
      object-fit: contain;
    }
  }

  .login-options {
    margin-bottom: 12px;
  }

  .login-btn {
    width: 100%;
    height: 44px;
    border-radius: 8px;
    font-size: 16px;
    margin-top: 8px;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    border: none;
    letter-spacing: 4px;

    &:hover {
      background: linear-gradient(135deg, #5a6fd6 0%, #6a4190 100%);
    }
  }
}

.login-error {
  margin-top: 20px;
}

.login-source {
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px solid #ebeef5;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #909399;
  font-size: 13px;
}

// OAuth2授权确认弹窗
.consent-content {
  padding: 10px 0;

  p {
    margin-bottom: 15px;
    color: #606266;
  }

  .scope-list {
    list-style: none;
    padding: 0;
    margin: 0;

    li {
      padding: 8px 12px;
      background: #f5f7fa;
      border-radius: 4px;
      margin-bottom: 8px;
      color: #409eff;
      font-size: 14px;

      &:last-child {
        margin-bottom: 0;
      }
    }
  }
}

.consent-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

// 响应式适配
@media (max-width: 768px) {
  .login-container {
    flex-direction: column;
  }

  .login-left {
    width: 100%;
    min-height: 160px;
    padding: 20px;

    &::before,
    &::after {
      display: none;
    }
  }

  .login-left-content {
    display: flex;
    flex-direction: row;
    align-items: center;
    justify-content: center;
    gap: 20px;
  }

  .sso-icon {
    margin-bottom: 0;

    .icon-svg {
      width: 50px;
      height: 50px;
    }
  }

  .sso-title {
    font-size: 18px;
    margin-bottom: 0;
    letter-spacing: 2px;
  }

  .sso-features {
    display: none;
  }

  .login-right {
    width: 100%;
    min-height: auto;
    padding: 20px 15px;
    flex: 1;
  }

  .login-card {
    width: 100%;
    padding: 30px 25px;
    box-shadow: 0 10px 30px rgba(0, 0, 0, 0.1);
  }

  .login-header {
    margin-bottom: 25px;

    h1 {
      font-size: 20px;
    }
  }

  .login-form {
    .captcha-row {
      flex-direction: column;
      gap: 12px;

      .captcha-img {
        width: 100%;
        height: 50px;
      }
    }
  }
}
</style>