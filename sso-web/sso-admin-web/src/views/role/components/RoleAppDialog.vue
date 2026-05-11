<template>
  <el-dialog
    v-model="visible"
    title="角色授权"
    width="500px"
    :close-on-click-modal="false"
    :destroy-on-close="true"
    append-to-body
    @close="handleClose"
  >
    <div v-loading="loading">
      <div class="role-info">
        <span class="label">角色名称：</span>
        <span class="value">{{ roleInfo.roleName }}</span>
      </div>

      <el-divider content-position="left">可访问应用</el-divider>

      <div class="app-select-wrapper">
        <div class="action-bar">
          <el-checkbox v-model="checkAll" :indeterminate="isIndeterminate" @change="handleCheckAll">
            全选
          </el-checkbox>
          <el-button type="primary" link @click="handleClear">清空</el-button>
        </div>

        <el-checkbox-group v-model="selectedAppIds" class="app-checkbox-group">
          <el-checkbox
            v-for="app in appList"
            :key="app.id"
            :label="app.id"
            class="app-checkbox-item"
          >
            <div class="app-item-content">
              <span class="app-name">{{ app.appName }}</span>
              <el-tag size="small" effect="plain" :type="app.protocol === 'cas' ? '' : 'success'">
                {{ app.protocol?.toUpperCase() }}
              </el-tag>
            </div>
          </el-checkbox>
        </el-checkbox-group>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { getRole, getRoleAppIds, authRoleApps } from '@/api/system/role'
import { listAllApp } from '@/api/sso/app'
import { useMessage } from '@/composables'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  roleId: {
    type: [Number, String],
    default: null
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const message = useMessage()

// 响应式状态
const loading = ref(false)
const submitting = ref(false)
const roleInfo = ref({})
const appList = ref([])
const selectedAppIds = ref([])

// 双向绑定 visible
const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

// 全选状态
const checkAll = computed({
  get: () => selectedAppIds.value.length === appList.value.length && appList.value.length > 0,
  set: (val) => {}
})
const isIndeterminate = computed(() => {
  const len = selectedAppIds.value.length
  return len > 0 && len < appList.value.length
})

// 全选/取消全选
function handleCheckAll(val) {
  if (val) {
    selectedAppIds.value = appList.value.map(app => app.id)
  } else {
    selectedAppIds.value = []
  }
}

// 清空
function handleClear() {
  selectedAppIds.value = []
}

// 加载角色和应用数据
async function loadData() {
  if (!props.roleId) return

  loading.value = true
  try {
    // 加载角色信息
    const roleRes = await getRole(props.roleId)
    if (roleRes.code === 200) {
      roleInfo.value = roleRes.data
    }

    // 加载所有应用
    const appRes = await listAllApp({ status: '0' })
    if (appRes.code === 200) {
      appList.value = appRes.data || []
    }

    // 加载角色已授权的应用
    const appIdsRes = await getRoleAppIds(props.roleId)
    if (appIdsRes.code === 200) {
      selectedAppIds.value = appIdsRes.data || []
    }
  } catch (e) {
    console.error('加载数据失败:', e)
  } finally {
    loading.value = false
  }
}

// 监听弹窗打开
watch(
  () => props.modelValue,
  (val) => {
    if (val) {
      loadData()
    }
  }
)

// 关闭弹窗
function handleClose() {
  visible.value = false
  selectedAppIds.value = []
  roleInfo.value = {}
}

// 提交
async function handleSubmit() {
  submitting.value = true
  try {
    const res = await authRoleApps(props.roleId, selectedAppIds.value)
    if (res.code === 200) {
      message.success('授权成功')
      emit('success')
      handleClose()
    }
  } catch (e) {
    console.error('授权失败:', e)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped lang="scss">
.role-info {
  margin-bottom: 16px;

  .label {
    color: #909399;
  }

  .value {
    font-weight: 500;
    color: #303133;
  }
}

.app-select-wrapper {
  .action-bar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 12px;
  }

  .app-checkbox-group {
    display: flex;
    flex-direction: column;
    gap: 8px;
    max-height: 300px;
    overflow-y: auto;
    padding: 8px;
    border: 1px solid #e4e7ed;
    border-radius: 4px;
  }

  .app-checkbox-item {
    width: 100%;
    margin: 0;

    .app-item-content {
      display: flex;
      justify-content: space-between;
      align-items: center;
      width: 100%;
      padding-right: 8px;

      .app-name {
        flex: 1;
      }
    }
  }
}

.dialog-footer {
  text-align: right;
}
</style>