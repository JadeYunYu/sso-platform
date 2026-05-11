<template>
  <div class="app-container">
    <div class="profile-header">
      <div class="profile-avatar">
        <AvatarUpload
          v-model="avatarUrl"
          @success="handleAvatarSuccess"
        />
      </div>
      <div class="profile-info">
        <div class="profile-name">{{ userStore.userInfo.nickName }}</div>
        <div class="profile-dept">{{ userStore.userInfo.deptName || '未设置部门' }}</div>
      </div>
    </div>

    <el-card class="profile-card">
      <el-tabs v-model="activeTab" class="profile-tabs">
        <!-- 基本信息 -->
        <el-tab-pane label="基本信息" name="profile">
          <template #label>
            <span class="tab-label">
              <el-icon><User /></el-icon>
              基本信息
            </span>
          </template>

          <el-form
            ref="profileFormRef"
            :model="profileData"
            :rules="profileRules"
            label-width="80px"
            class="profile-form"
          >
            <el-form-item label="用户名">
              <el-input v-model="userStore.userInfo.userName" disabled />
            </el-form-item>

            <el-form-item label="真实姓名" prop="nickName">
              <el-input v-model="profileData.nickName" placeholder="请输入真实姓名" />
            </el-form-item>

            <el-form-item label="手机号" prop="phonenumber">
              <el-input v-model="profileData.phonenumber" placeholder="请输入手机号" />
            </el-form-item>

            <el-form-item label="邮箱" prop="email">
              <el-input v-model="profileData.email" placeholder="请输入邮箱" />
            </el-form-item>

            <el-form-item>
              <el-button type="primary" @click="handleProfileSubmit" :loading="profileLoading">
                保存修改
              </el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- 修改密码 -->
        <el-tab-pane label="修改密码" name="password">
          <template #label>
            <span class="tab-label">
              <el-icon><Lock /></el-icon>
              修改密码
            </span>
          </template>

          <el-form
            ref="pwdFormRef"
            :model="pwdData"
            :rules="pwdRules"
            label-width="100px"
            class="profile-form"
          >
            <el-form-item label="当前密码" prop="oldPassword">
              <el-input
                v-model="pwdData.oldPassword"
                type="password"
                show-password
                placeholder="请输入当前密码"
              />
            </el-form-item>

            <el-form-item label="新密码" prop="newPassword">
              <div class="password-input-wrapper">
                <el-input
                  v-model="pwdData.newPassword"
                  type="password"
                  show-password
                  placeholder="请输入新密码"
                  @input="handlePasswordInput"
                />
                <PasswordStrengthBar :password="pwdData.newPassword" :username="username" />
              </div>
            </el-form-item>

            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input
                v-model="pwdData.confirmPassword"
                type="password"
                show-password
                placeholder="请再次输入新密码"
              />
            </el-form-item>

            <el-form-item>
              <el-button type="primary" @click="handlePwdSubmit" :loading="pwdLoading">
                确认修改
              </el-button>
              <el-button @click="resetPwdForm">重置</el-button>
            </el-form-item>

            <el-form-item>
              <PasswordRuleTip ref="ruleTipRef" :password="pwdData.newPassword" :username="username" />
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup name="Profile">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { User, Lock } from '@element-plus/icons-vue'
import { AvatarUpload, PasswordStrengthBar, PasswordRuleTip } from 'sso-shared/components'
import { updateUserInfo, changePassword } from 'sso-shared/api/user'
import { validatePhone, validateEmail } from 'sso-shared/utils/validate'
import useUserStore from '@/store/modules/user'
import { useMessage } from 'sso-shared/composables'

const message = useMessage()
const router = useRouter()
const userStore = useUserStore()

const activeTab = ref('profile')
const profileFormRef = ref(null)
const pwdFormRef = ref(null)
const ruleTipRef = ref(null)
const profileLoading = ref(false)
const pwdLoading = ref(false)
const avatarUrl = ref('')

// 用户名（用于密码检测）
const username = computed(() => userStore.userInfo.userName)

// 基本信息（使用后端字段名）
const profileData = reactive({
  nickName: '',
  phonenumber: '',
  email: ''
})

const profileRules = {
  nickName: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' }
  ],
  phonenumber: [
    { validator: validatePhone, trigger: 'blur' }
  ],
  email: [
    { validator: validateEmail, trigger: 'blur' }
  ]
}

// 修改密码
const pwdData = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const validateConfirmPassword = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请再次输入新密码'))
  } else if (value !== pwdData.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const checkPasswordRules = (rule, value, callback) => {
  if (!ruleTipRef.value?.allPassed) {
    callback(new Error('密码不符合要求，请参考下方密码规则提示'))
  } else {
    callback()
  }
}

const pwdRules = {
  oldPassword: [
    { required: true, message: '请输入当前密码', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { validator: checkPasswordRules, trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

onMounted(() => {
  // 初始化基本信息
  console.log("userStore.userInfo:",userStore.userInfo)
  profileData.nickName = userStore.userInfo.nickName
  profileData.phonenumber = userStore.userInfo.phonenumber
  profileData.email = userStore.userInfo.email
  avatarUrl.value = userStore.userInfo.avatar
})

// 保存基本信息
async function handleProfileSubmit() {
  try {
    await profileFormRef.value.validate()
    profileLoading.value = true

    // 直接提交，字段名与后端一致
    const res = await updateUserInfo(profileData)
    if (res.code === 200) {
      // 更新本地状态
      userStore.userInfo.nickName = profileData.nickName
      userStore.userInfo.phonenumber = profileData.phonenumber
      userStore.userInfo.email = profileData.email
      message.success('保存成功')
    }
  } catch (error) {
    console.error('保存失败:', error)
  } finally {
    profileLoading.value = false
  }
}

// 密码输入变化时清除验证
function handlePasswordInput() {
  pwdFormRef.value?.clearValidate('newPassword')
}

// 修改密码
async function handlePwdSubmit() {
  try {
    await pwdFormRef.value.validate()

    if (!ruleTipRef.value?.allPassed) {
      message.error('密码不符合要求，请参考下方密码规则提示')
      return
    }

    pwdLoading.value = true

    const res = await changePassword({
      oldPassword: pwdData.oldPassword,
      newPassword: pwdData.newPassword
    })

    if (res.code === 200) {
      message.success('密码修改成功，请重新登录')
      // 重新登录
      setTimeout(async () => {
        await userStore.logoutAction()
        window.location.href = router.resolve('/login').href
      }, 1500)
    }
  } catch (error) {
    console.error('修改密码失败:', error)
  } finally {
    pwdLoading.value = false
  }
}

// 重置密码表单
function resetPwdForm() {
  pwdFormRef.value?.resetFields()
}

// 头像上传成功
function handleAvatarSuccess(data) {
  userStore.userInfo.avatar = data.url
  message.success('头像更新成功')
}
</script>

<style scoped lang="scss">
.app-container {
  padding: 32px 48px;
  min-height: calc(100vh - 120px);
  background: linear-gradient(180deg, #f8fafc 0%, #fff 100%);
}

.profile-header {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 24px 32px;
  background: linear-gradient(145deg, rgba(248, 250, 252, 0.95), rgba(232, 244, 255, 0.85));
  backdrop-filter: blur(10px);
  border-radius: 16px;
  margin-bottom: 24px;
  border: 1px solid rgba(64, 158, 255, 0.12);
  box-shadow: 0 4px 24px rgba(64, 158, 255, 0.08);
}

.profile-avatar {
  flex-shrink: 0;
}

.profile-info {
  flex: 1;

  .profile-name {
    font-size: 22px;
    font-weight: 700;
    color: var(--el-text-color-primary);
    letter-spacing: 0.5px;
  }

  .profile-dept {
    font-size: 14px;
    color: var(--el-text-color-secondary);
    margin-top: 6px;
  }
}

.profile-card {
  background: linear-gradient(145deg, rgba(248, 250, 252, 0.95), rgba(232, 244, 255, 0.85));
  backdrop-filter: blur(10px);
  border: 1px solid rgba(64, 158, 255, 0.12);
  border-radius: 16px;
  box-shadow: 0 4px 24px rgba(64, 158, 255, 0.08);

  :deep(.el-card__body) {
    padding: 0;
  }
}

.profile-tabs {
  :deep(.el-tabs__header) {
    margin: 0;
    padding: 0 24px;
    background: rgba(64, 158, 255, 0.03);
    border-bottom: 1px solid rgba(64, 158, 255, 0.08);
  }

  :deep(.el-tabs__nav-wrap::after) {
    display: none;
  }

  :deep(.el-tabs__item) {
    padding: 16px 24px;
    font-size: 15px;
    font-weight: 500;
    color: var(--el-text-color-regular);

    &.is-active {
      color: var(--el-color-primary);
      font-weight: 600;
    }

    &:hover {
      color: var(--el-color-primary);
    }
  }

  :deep(.el-tabs__active-bar) {
    background: var(--el-color-primary);
    height: 3px;
    border-radius: 2px 2px 0 0;
  }

  :deep(.el-tabs__content) {
    padding: 24px;
  }
}

.tab-label {
  display: flex;
  align-items: center;
  gap: 6px;

  .el-icon {
    font-size: 16px;
  }
}

.profile-form {
  max-width: 500px;
}

.password-input-wrapper {
  width: 100%;
}
</style>