<template>
  <el-dialog
    v-model="visible"
    :title="dialogTitle"
    width="1000px"
    :close-on-click-modal="false"
    :destroy-on-close="true"
    append-to-body
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-width="150px"
      v-loading="loading"
    >
      <el-tabs v-model="activeTab">
        <!-- 基本信息 -->
        <el-tab-pane label="基本信息" name="basic">
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="应用编码" prop="appCode">
                <el-input v-model="formData.appCode" :disabled="isEdit" placeholder="请输入应用编码" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="应用名称" prop="appName">
                <el-input v-model="formData.appName" placeholder="请输入应用名称" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="应用类型" prop="appType">
                <el-select v-model="formData.appType" placeholder="请选择应用类型">
                  <el-option label="Web应用" value="web" />
                  <el-option label="移动应用" value="mobile" />
                  <el-option label="桌面应用" value="desktop" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="认证协议" prop="protocol">
                <el-radio-group v-model="formData.protocol">
                  <el-radio value="cas">CAS</el-radio>
                  <el-radio value="oauth2">OAuth2/OIDC</el-radio>
                </el-radio-group>
              </el-form-item>
            </el-col>
            <!-- 回调地址（CAS为服务地址，OAuth2为回调地址） -->
            <el-col :span="24">
              <el-form-item :label="formData.protocol === 'cas' ? '服务地址' : '回调地址'" prop="serviceUrls">
                <el-input
                  v-model="formData.serviceUrls"
                  type="textarea"
                  :rows="2"
                  placeholder="多个地址用换行分隔"
                />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="单点登出">
                <el-switch v-model="formData.enableSingleLogout" />
                <span class="ml10 text-muted">启用后，用户登出时会通知所有已登录的应用</span>
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="退出回调" prop="logoutUrl">
                <el-input v-model="formData.logoutUrl" placeholder="SSO退出时通知此地址" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="首页地址" prop="homeUrl">
                <el-input v-model="formData.homeUrl" placeholder="应用首页URL" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="应用Logo" prop="logo">
                <ImageUpload v-model="formData.logo" :limit="1" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="应用描述" prop="description">
                <el-input v-model="formData.description" type="textarea" :rows="2" placeholder="请输入应用描述" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="状态" prop="status">
                <el-radio-group v-model="formData.status">
                  <el-radio value="0">正常</el-radio>
                  <el-radio value="1">停用</el-radio>
                </el-radio-group>
              </el-form-item>
            </el-col>
          </el-row>
        </el-tab-pane>

        <!-- OAuth2配置 -->
        <el-tab-pane label="OAuth2配置" name="oauth2" v-if="formData.protocol === 'oauth2'">
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="Access Token有效期">
                <el-input-number v-model="formData.accessTokenExpire" :min="300" :max="86400" />
                <span class="ml10">秒</span>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="Refresh Token有效期">
                <el-input-number v-model="formData.refreshTokenExpire" :min="3600" :max="2592000" />
                <span class="ml10">秒</span>
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="支持授权方式">
                <el-checkbox-group v-model="formData.grantTypes">
                  <el-checkbox label="authorization_code">授权码</el-checkbox>
                  <el-checkbox label="refresh_token">刷新令牌</el-checkbox>
                  <el-checkbox label="client_credentials">客户端凭证</el-checkbox>
                </el-checkbox-group>
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="授权范围">
                <el-select v-model="formData.scopes" multiple placeholder="请选择授权范围" style="width: 100%">
                  <el-option label="openid" value="openid">
                    <span>openid</span>
                    <span style="color: #909399; font-size: 12px; margin-left: 8px">OIDC必需，获取ID Token</span>
                  </el-option>
                  <el-option label="profile" value="profile">
                    <span>profile</span>
                    <span style="color: #909399; font-size: 12px; margin-left: 8px">用户基本信息</span>
                  </el-option>
                  <el-option label="email" value="email">
                    <span>email</span>
                    <span style="color: #909399; font-size: 12px; margin-left: 8px">用户邮箱</span>
                  </el-option>
                  <el-option label="phone" value="phone">
                    <span>phone</span>
                    <span style="color: #909399; font-size: 12px; margin-left: 8px">用户电话</span>
                  </el-option>
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
        </el-tab-pane>

        <!-- 同步配置 -->
        <el-tab-pane label="同步配置" name="sync">
          <el-row :gutter="20">
            <el-col :span="24">
              <el-form-item label="启用同步">
                <el-switch v-model="formData.syncEnabled" :active-value="1" :inactive-value="0" @change="handleSyncEnabledChange" />
                <span class="ml10 text-muted">启用后，用户变更会通过Webhook通知此应用</span>
              </el-form-item>
            </el-col>
            <el-col :span="24" v-if="formData.syncEnabled === 1">
              <el-form-item label="同步资源" prop="syncResources">
                <el-checkbox-group v-model="formData.syncResources">
                  <el-checkbox v-for="item in sso_sync_resource" :key="item.value" :value="item.value">{{ item.label }}</el-checkbox>
                </el-checkbox-group>
                <span class="ml10 text-muted">选择需要同步的资源类型</span>
              </el-form-item>
            </el-col>
            <el-col :span="24" v-if="formData.syncEnabled === 1">
              <el-form-item label="同步地址" prop="syncBaseUrl">
                <el-input v-model="formData.syncBaseUrl" placeholder="Webhook统一接口地址" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-alert v-if="formData.syncEnabled === 1" type="info" :closable="false" show-icon style="margin-top: 10px">
            <template #title>
              Webhook调用说明
            </template>
            <div style="padding: 8px 0">
              <p>请求方式：POST {syncBaseUrl}</p>
              <p>请求头：X-Sso-Event-Type,X-Sso-Resource-Type, X-Sso-Signature, X-Sso-App-Id</p>
              <p>请求体：{ event_type, resource_type, resource_id, data, timestamp }</p>
            </div>
          </el-alert>
        </el-tab-pane>
      </el-tabs>
    </el-form>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch, reactive } from 'vue'
import { useMessage, useDict } from '@/composables'
import ImageUpload from '@/components/FileImage/ImageUpload/index.vue'
import { getApp, addApp, updateApp } from '@/api/sso/app'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  mode: {
    type: String,
    default: 'add' // 'add' | 'edit'
  },
  id: {
    type: [Number, String],
    default: null
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const message = useMessage()
// 字典数据
const { sso_sync_resource } = useDict('sso_sync_resource')

// 响应式状态
const formRef = ref(null)
const loading = ref(false)
const submitting = ref(false)
const activeTab = ref('basic')

// 双向绑定 visible
const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

// 弹窗标题
const dialogTitle = computed(() => props.mode === 'edit' ? '编辑应用' : '注册应用')

const isEdit = computed(() => props.mode === 'edit')

// 表单数据
const formData = reactive({
  id: null,
  appCode: '',
  appName: '',
  appType: 'web',
  protocol: 'cas',
  serviceUrls: '',
  logoutUrl: '',
  homeUrl: '',
  logo: '',
  description: '',
  status: '0',
  // CAS配置
  enableSingleLogout: true,
  // OAuth2配置
  accessTokenExpire: 3600,
  refreshTokenExpire: 604800,
  grantTypes: ['authorization_code', 'refresh_token'],
  scopes: ['profile'],  // 授权范围（数组形式）
  // 同步配置
  syncEnabled: 0,
  syncResources: [], // 默认为空，启用同步时自动选中全部
  syncBaseUrl: ''
})

// 验证规则
const rules = {
  appCode: [{ required: true, message: '请输入应用编码', trigger: 'blur' }],
  appName: [{ required: true, message: '请输入应用名称', trigger: 'blur' }],
  protocol: [{ required: true, message: '请选择认证协议', trigger: 'change' }]
}

// 重置表单
function resetForm() {
  formData.id = null
  formData.appCode = ''
  formData.appName = ''
  formData.appType = 'web'
  formData.protocol = 'cas'
  formData.serviceUrls = ''
  formData.logoutUrl = ''
  formData.homeUrl = ''
  formData.logo = ''
  formData.description = ''
  formData.status = '0'
  formData.enableSingleLogout = true
  formData.accessTokenExpire = 3600
  formData.refreshTokenExpire = 604800
  formData.grantTypes = ['authorization_code', 'refresh_token']
  formData.scopes = ['profile']  // 数组形式
  formData.syncEnabled = 0
  formData.syncResources = [] // 默认为空
  formData.syncBaseUrl = ''
  activeTab.value = 'basic'
}

// 加载详情
async function loadDetail() {
  if (props.mode === 'edit' && props.id) {
    loading.value = true
    try {
      const res = await getApp(props.id)
      if (res.code === 200 && res.data) {
        const data = res.data
        // 基本信息
        formData.id = data.id
        formData.appCode = data.appCode
        formData.appName = data.appName
        formData.appType = data.appType || 'web'
        formData.protocol = data.protocol || 'cas'
        formData.logoutUrl = data.logoutUrl || ''
        formData.homeUrl = data.homeUrl || ''
        formData.logo = data.logo || ''
        formData.description = data.description || ''
        formData.status = data.status || '0'
        // 回调地址（数组转字符串）
        if (data.serviceUrlList && data.serviceUrlList.length > 0) {
          formData.serviceUrls = data.serviceUrlList.join('\n')
        }
        formData.scopes = data.scopes ? data.scopes.split(',') : ['profile']
        // 同步配置
        formData.syncEnabled = data.syncEnabled || 0
        // 如果有配置则使用，否则为空数组（启用同步时会自动选中全部）
        formData.syncResources = data.syncResources || []
        formData.syncBaseUrl = data.syncBaseUrl || ''
        // CAS/OAuth2 配置（如果有）
        formData.enableSingleLogout = data.enableSingleLogout !== false
        formData.accessTokenExpire = data.accessTokenExpire || 3600
        formData.refreshTokenExpire = data.refreshTokenExpire || 604800
        formData.grantTypes = data.grantTypes || ['authorization_code', 'refresh_token']
      }
    } catch (e) {
      console.error('加载详情失败:', e)
    } finally {
      loading.value = false
    }
  }
}

// 监听弹窗打开
watch(
  () => props.modelValue,
  (val) => {
    if (val) {
      resetForm()
      loadDetail()
    }
  }
)

// 关闭弹窗
function handleClose() {
  visible.value = false
}

// 启用同步时默认选中全部资源（从字典获取所有值）
function handleSyncEnabledChange(val) {
  if (val === 1) {
    // 如果当前没有选中任何资源，则从字典获取所有值作为默认值
    if (!formData.syncResources || formData.syncResources.length === 0) {
      formData.syncResources = sso_sync_resource.value.map(item => item.value)
    }
  }
}

// 提交表单
async function handleSubmit() {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }

  submitting.value = true
  try {
    // 构建提交数据
    const submitData = {
      id: formData.id,
      appCode: formData.appCode,
      appName: formData.appName,
      appType: formData.appType,
      protocol: formData.protocol,
      logoutUrl: formData.logoutUrl,
      homeUrl: formData.homeUrl,
      logo: formData.logo,
      description: formData.description,
      status: formData.status,
      scopes: formData.scopes ? formData.scopes.join(',') : null,
      syncEnabled: formData.syncEnabled,
      syncResources: formData.syncEnabled === 1 ? formData.syncResources : null, // 只有启用同步时才提交
      syncBaseUrl: formData.syncBaseUrl,
      // CAS配置
      enableSingleLogout: formData.enableSingleLogout,
      // OAuth2配置
      accessTokenExpire: formData.accessTokenExpire,
      refreshTokenExpire: formData.refreshTokenExpire,
      grantTypes: formData.grantTypes
    }

    // 处理回调地址列表（字符串转数组）
    if (formData.serviceUrls) {
      submitData.serviceUrlList = formData.serviceUrls.split('\n').filter(s => s.trim())
    }

    if (props.mode === 'edit') {
      await updateApp(submitData)
      message.success('修改成功')
    } else {
      await addApp(submitData)
      message.success('注册成功')
    }
    emit('success')
    handleClose()
  } catch (e) {
    console.error('提交失败:', e)
  } finally {
    submitting.value = false
  }
}

// 暴露方法
defineExpose({
  resetForm,
  validate: () => formRef.value?.validate()
})
</script>

<style scoped lang="scss">
.ml10 {
  margin-left: 10px;
}

.text-muted {
  color: #909399;
  font-size: 12px;
}

.dialog-footer {
  text-align: right;
}
</style>