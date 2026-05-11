<template>
  <!-- Dialog 模式 -->
  <el-dialog
    v-if="formConfig.dialogType !== 'drawer'"
    v-model="visible"
    :title="dialogTitle"
    :width="formConfig.width || '600px'"
    :close-on-click-modal="false"
    :destroy-on-close="true"
    :draggable="formConfig.draggable !== false"
    append-to-body
    @close="handleClose"
  >
    <FormContent
      ref="formContentRef"
      :formConfig="formConfig"
      :form="form"
      :mode="mode"
      :loading="loading"
    >
      <!-- 传递自定义插槽到表单 -->
      <template v-for="(_, slotName) in $slots" #[slotName]="slotProps" :key="slotName">
        <slot :name="slotName" v-bind="slotProps" />
      </template>
    </FormContent>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取 消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确 定</el-button>
      </div>
    </template>
  </el-dialog>

  <!-- Drawer 模式 -->
  <el-drawer
    v-else
    v-model="visible"
    :title="dialogTitle"
    :size="formConfig.width || '600px'"
    :close-on-click-modal="false"
    :destroy-on-close="true"
    append-to-body
    @close="handleClose"
  >
    <FormContent
      ref="formContentRef"
      :formConfig="formConfig"
      :form="form"
      :mode="mode"
      :loading="loading"
    >
      <!-- 传递自定义插槽到表单 -->
      <template v-for="(_, slotName) in $slots" #[slotName]="slotProps" :key="slotName">
        <slot :name="slotName" v-bind="slotProps" />
      </template>
    </FormContent>

    <template #footer>
      <div class="drawer-footer">
        <el-button @click="handleClose">取 消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确 定</el-button>
      </div>
    </template>
  </el-drawer>
</template>

<script setup>
import { ref, computed, watch, provide } from 'vue'
import { useMessage } from '@/composables'
import FormContent from './FormContent.vue'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  formConfig: {
    type: Object,
    required: true
  },
  mode: {
    type: String,
    default: 'add' // 'add' | 'edit'
  },
  id: {
    type: [Number, String],
    default: null
  },
  // 详情获取函数
  getApi: {
    type: Function,
    default: null
  },
  // 新增函数
  addApi: {
    type: Function,
    default: null
  },
  // 更新函数
  updateApi: {
    type: Function,
    default: null
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const message = useMessage()

// ========== 响应式状态 ==========
const formContentRef = ref(null)
const form = ref({})
const loading = ref(false)
const submitting = ref(false)

// 双向绑定 visible
const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

// 弹窗标题
const dialogTitle = computed(() => {
  const customTitle = props.formConfig.title
  if (customTitle) return customTitle
  return props.mode === 'edit' ? '编辑' : '新增'
})

// ========== 字典缓存（提供给子组件） ==========
const dictCache = {}
provide('dictCache', dictCache)

// ========== 初始化逻辑 ==========

// 获取字段默认值
function getDefaultValues() {
  const defaults = {}
  props.formConfig.fields?.forEach(field => {
    if (field.defaultValue !== undefined) {
      defaults[field.prop] = field.defaultValue
    } else if (field.type === 'checkbox') {
      defaults[field.prop] = []
    } else if (field.type === 'switch') {
      defaults[field.prop] = field.inactiveValue ?? false
    } else {
      defaults[field.prop] = undefined
    }
  })
  return defaults
}

// 重置表单
function resetForm() {
  form.value = getDefaultValues()
  formContentRef.value?.resetForm()
}

// 加载详情
async function loadDetail() {
  if (props.mode === 'edit' && props.id && props.getApi) {
    loading.value = true
    try {
      const res = await props.getApi(props.id)
      form.value = { ...getDefaultValues(), ...res.data }
    } catch (e) {
      console.error('加载详情失败:', e)
    } finally {
      loading.value = false
    }
  }
}

// ========== 监听器 ==========

watch(
  () => props.modelValue,
  (val) => {
    if (val) {
      resetForm()
      loadDetail()
    }
  }
)

// ========== 事件处理 ==========

// 关闭弹窗
function handleClose() {
  visible.value = false
}

// 提交表单
async function handleSubmit() {
  const valid = await formContentRef.value?.validate().catch(() => false)
  if (!valid) return

  // 获取处理后的表单数据
  const formData = formContentRef.value?.getFormData() || form.value

  submitting.value = true
  try {
    if (props.mode === 'edit' && props.updateApi) {
      await props.updateApi(formData)
      message.success('修改成功')
    } else if (props.mode === 'add' && props.addApi) {
      await props.addApi(formData)
      message.success('新增成功')
    }
    emit('success', { data: formData, mode: props.mode })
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
  validate: () => formContentRef.value?.validate(),
  getFormData: () => formContentRef.value?.getFormData()
})
</script>

<style scoped>
.dialog-footer,
.drawer-footer {
  text-align: right;
}

.drawer-footer {
  padding: 0 20px 20px;
}
</style>