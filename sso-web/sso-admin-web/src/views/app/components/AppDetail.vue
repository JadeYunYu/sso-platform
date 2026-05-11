<template>
  <div class="app-container">
    <el-page-header @back="handleBack">
      <template #content>
        <span class="page-title">{{ appInfo.appName || '应用详情' }}</span>
      </template>
      <template #extra>
        <el-button type="warning" @click="handleResetSecret" v-hasPermi="['sso:app:resetSecret']">重置密钥</el-button>
      </template>
    </el-page-header>

    <el-tabs v-model="activeTab" class="detail-tabs" v-loading="loading">
      <!-- 基本信息 -->
      <el-tab-pane label="基本信息" name="basic">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="应用编码">{{ appInfo.appCode }}</el-descriptions-item>
          <el-descriptions-item label="应用名称">{{ appInfo.appName }}</el-descriptions-item>
          <el-descriptions-item label="应用类型">
            <span v-if="appInfo.appType === 'web'">Web应用</span>
            <span v-else-if="appInfo.appType === 'mobile'">移动应用</span>
            <span v-else-if="appInfo.appType === 'desktop'">桌面应用</span>
            <span v-else>{{ appInfo.appType }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="认证协议">
            <el-tag :type="appInfo.protocol === 'cas' ? 'primary' : 'success'">
              {{ appInfo.protocol?.toUpperCase() }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="Client ID">{{ appInfo.clientId }}</el-descriptions-item>
          <el-descriptions-item label="Client Secret">
            <el-button type="primary" size="small" text @click="showSecret = true" v-if="!showSecret">
              点击查看
            </el-button>
            <span v-else class="secret-text">{{ appInfo.clientSecret }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="appInfo.status === '0' ? 'success' : 'danger'" size="small">
              {{ appInfo.status === '0' ? '正常' : '停用' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="首页地址">{{ appInfo.homeUrl || '-' }}</el-descriptions-item>
          <el-descriptions-item label="退出回调">{{ appInfo.logoutUrl || '-' }}</el-descriptions-item>
          <el-descriptions-item label="应用Logo">
            <el-image v-if="appInfo.logo" :src="logoUrl(appInfo.logo)" style="width: 50px; height: 50px" fit="contain" />
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="应用描述">{{ appInfo.description || '-' }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ formatTime(appInfo.createTime) }}</el-descriptions-item>
        </el-descriptions>
      </el-tab-pane>

      <!-- CAS配置 -->
      <el-tab-pane label="CAS配置" name="cas" v-if="appInfo.protocol === 'cas'">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="服务地址">
            <div v-if="appInfo.serviceUrlList && appInfo.serviceUrlList.length > 0">
              <div v-for="(url, index) in appInfo.serviceUrlList" :key="index" class="url-item">{{ url }}</div>
            </div>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="单点登出">
            <el-tag :type="appInfo.enableSingleLogout ? 'success' : 'info'" size="small">
              {{ appInfo.enableSingleLogout ? '启用' : '未启用' }}
            </el-tag>
          </el-descriptions-item>
        </el-descriptions>
      </el-tab-pane>

      <!-- OAuth2配置 -->
      <el-tab-pane label="OAuth2配置" name="oauth2" v-if="appInfo.protocol === 'oauth2'">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="回调地址">
            <div v-if="appInfo.serviceUrlList && appInfo.serviceUrlList.length > 0">
              <div v-for="(url, index) in appInfo.serviceUrlList" :key="index" class="url-item">{{ url }}</div>
            </div>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="授权范围">{{ appInfo.scopes || 'profile' }}</el-descriptions-item>
          <el-descriptions-item label="Access Token有效期">{{ appInfo.accessTokenExpire || 3600 }} 秒</el-descriptions-item>
          <el-descriptions-item label="Refresh Token有效期">{{ appInfo.refreshTokenExpire || 604800 }} 秒</el-descriptions-item>
          <el-descriptions-item label="支持授权方式">
            <el-tag v-for="gt in appInfo.grantTypes" :key="gt" size="small" class="grant-tag">
              {{ formatGrantType(gt) }}
            </el-tag>
            <span v-if="!appInfo.grantTypes || appInfo.grantTypes.length === 0">-</span>
          </el-descriptions-item>
        </el-descriptions>
      </el-tab-pane>

      <!-- 同步配置 -->
      <el-tab-pane label="用户同步" name="sync">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="同步状态">
            <el-tag :type="appInfo.syncEnabled ? 'success' : 'info'" size="small">
              {{ appInfo.syncEnabled ? '启用' : '未启用' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="Webhook URL" v-if="appInfo.syncEnabled">{{ appInfo.syncBaseUrl || '-' }}</el-descriptions-item>
        </el-descriptions>
        <el-alert v-if="appInfo.syncEnabled && appInfo.syncBaseUrl" type="info" :closable="false" show-icon style="margin-top: 16px">
          <template #title>Webhook调用说明</template>
          <div style="padding: 8px 0">
            <p>请求方式：POST {{ appInfo.syncBaseUrl }}</p>
            <p>请求头：X-Sso-Event-Type, X-Sso-Signature, X-Sso-App-Id</p>
            <p>请求体：{ event_type, resource_type, resource_id, data, timestamp }</p>
          </div>
        </el-alert>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup name="AppDetail">
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { getApp, resetAppSecret } from '@/api/sso/app'
import { useMessage } from '@/composables'

const props = defineProps({
  id: {
    type: [Number, String],
    default: null
  }
})

const emit = defineEmits(['edit', 'back'])

const router = useRouter()
const route = useRoute()
const message = useMessage()

const activeTab = ref('basic')
const showSecret = ref(false)
const loading = ref(false)
const appInfo = ref({})

// 获取应用ID（优先使用props，否则使用route.params）
const appId = () => props.id || route.params.id

// 格式化时间
function formatTime(time) {
  if (!time) return '-'
  if (typeof time === 'string') return time
  const date = new Date(time)
  return date.toLocaleString('zh-CN', { hour12: false })
}

// 格式化授权方式
function formatGrantType(type) {
  const map = {
    'authorization_code': '授权码',
    'refresh_token': '刷新令牌',
    'client_credentials': '客户端凭证',
    'password': '密码模式'
  }
  return map[type] || type
}

// 处理logo URL
function logoUrl(logo) {
  if (!logo) return ''
  if (logo.startsWith('http://') || logo.startsWith('https://')) {
    return logo
  }
  return import.meta.env.VITE_APP_BASE_API + logo
}

// 加载应用详情
async function loadDetail() {
  const id = appId()
  if (!id) return

  loading.value = true
  try {
    const res = await getApp(id)
    if (res.code === 200 && res.data) {
      appInfo.value = res.data
    }
  } catch (e) {
    console.error('加载应用详情失败:', e)
    message.error('加载应用详情失败')
  } finally {
    loading.value = false
  }
}

// 返回
function handleBack() {
  emit('back')
  router.push('/app')
}


// 重置密钥
function handleResetSecret() {
  message.confirm(`确定要重置应用【${appInfo.value.appName}】的密钥吗？重置后原密钥将失效。`, '警告', { type: 'warning' })
    .then(async () => {
      const res = await resetAppSecret(appInfo.value.id)
      if (res.code === 200) {
        message.success(res.msg || '密钥已重置，请妥善保管新密钥')
        loadDetail() // 重新加载以显示新密钥
      }
    })
    .catch(() => {})
}

onMounted(() => {
  loadDetail()
})

// 暴露方法供父组件调用
defineExpose({
  loadDetail
})
</script>

<style scoped lang="scss">
.app-container {
  padding: 20px;

}

.page-title {
  font-size: 16px;
  font-weight: 500;
}

.detail-tabs {
  margin-top: 20px;
}

.secret-text {
  color: var(--el-color-danger);
  font-family: monospace;
}

.url-item {
  padding: 4px 0;
  word-break: break-all;
}

.grant-tag {
  margin-right: 8px;
}
</style>