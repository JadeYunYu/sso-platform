<template>
  <!-- 条件渲染：根据visibleOn/visible决定是否显示 -->
  <template v-if="isFieldVisible">
    <el-form-item
      :prop="config.prop"
      :rules="computedRules"
      :class="{ 'is-required': isFieldRequired && !config.required }"
    >
      <!-- 使用自定义 label 插槽（支持 tip 提示） -->
      <template #label>
        <span>
          <el-tooltip v-if="config.tip" :content="config.tip" placement="top">
            <el-icon><QuestionFilled /></el-icon>
          </el-tooltip>
          {{ config.label }}
        </span>
      </template>

      <!-- 输入框 -->
      <el-input
        v-if="config.type === 'input' || !config.type"
        v-model="modelValue"
        :placeholder="config.placeholder || `请输入${config.label}`"
        :clearable="config.clearable !== false"
        :disabled="config.disabled"
        :maxlength="config.maxlength"
        :show-word-limit="config.showWordLimit"
        :style="{ width: config.width || '100%' }"
      />

      <!-- 文本域 -->
      <el-input
        v-else-if="config.type === 'textarea'"
        v-model="modelValue"
        type="textarea"
        :placeholder="config.placeholder || `请输入${config.label}`"
        :rows="config.rows || 3"
        :maxlength="config.maxlength"
        :show-word-limit="config.showWordLimit"
        :disabled="config.disabled"
        :style="{ width: config.width || '100%' }"
      />

      <!-- 数字输入 -->
      <el-input-number
        v-else-if="config.type === 'number'"
        v-model="modelValue"
        :placeholder="config.placeholder"
        :min="config.min"
        :max="config.max"
        :precision="config.precision"
        :step="config.step || 1"
        :controls-position="config.controlsPosition || 'right'"
        :disabled="config.disabled"
        :style="{ width: config.width || '100%' }"
      />

      <!-- 下拉框 -->
      <el-select
        v-else-if="config.type === 'select'"
        v-model="modelValue"
        :placeholder="config.placeholder || `请选择${config.label}`"
        :clearable="config.clearable !== false"
        :filterable="config.filterable"
        :multiple="config.multiple"
        :disabled="config.disabled"
        :style="{ width: config.width || '100%' }"
      >
        <el-option
          v-for="item in fieldOptions"
          :key="getItemValue(item)"
          :label="getItemLabel(item)"
          :value="getItemValue(item)"
          :disabled="item.disabled"
        />
      </el-select>

      <!-- 单选框 -->
      <el-radio-group
        v-else-if="config.type === 'radio'"
        v-model="modelValue"
        :disabled="config.disabled"
      >
        <el-radio
          v-for="item in fieldOptions"
          :key="getItemValue(item)"
          :value="getItemValue(item)"
        >{{ getItemLabel(item) }}</el-radio>
      </el-radio-group>

      <!-- 复选框 -->
      <el-checkbox-group
        v-else-if="config.type === 'checkbox'"
        v-model="modelValue"
        :disabled="config.disabled"
      >
        <el-checkbox
          v-for="item in fieldOptions"
          :key="getItemValue(item)"
          :label="getItemValue(item)"
        >{{ getItemLabel(item) }}</el-checkbox>
      </el-checkbox-group>

      <!-- 开关 -->
      <el-switch
        v-else-if="config.type === 'switch'"
        v-model="modelValue"
        :active-value="config.activeValue ?? true"
        :inactive-value="config.inactiveValue ?? false"
        :active-text="config.activeText"
        :inactive-text="config.inactiveText"
        :disabled="config.disabled"
      />

      <!-- 日期选择 -->
      <el-date-picker
        v-else-if="config.type === 'date'"
        v-model="modelValue"
        type="date"
        :placeholder="config.placeholder || `请选择${config.label}`"
        :value-format="config.valueFormat || 'YYYY-MM-DD'"
        :disabled="config.disabled"
        :style="{ width: config.width || '100%' }"
      />

      <!-- 日期时间选择 -->
      <el-date-picker
        v-else-if="config.type === 'datetime'"
        v-model="modelValue"
        type="datetime"
        :placeholder="config.placeholder || `请选择${config.label}`"
        :value-format="config.valueFormat || 'YYYY-MM-DD HH:mm:ss'"
        :disabled="config.disabled"
        :style="{ width: config.width || '100%' }"
      />

      <!-- 日期范围选择 -->
      <el-date-picker
        v-else-if="config.type === 'daterange'"
        v-model="modelValue"
        type="daterange"
        range-separator="-"
        :start-placeholder="config.startPlaceholder || '开始日期'"
        :end-placeholder="config.endPlaceholder || '结束日期'"
        :value-format="config.valueFormat || 'YYYY-MM-DD'"
        :disabled="config.disabled"
        :style="{ width: config.width || '100%' }"
      />

      <!-- 时间选择 -->
      <el-time-picker
        v-else-if="config.type === 'time'"
        v-model="modelValue"
        :placeholder="config.placeholder || `请选择${config.label}`"
        :value-format="config.valueFormat || 'HH:mm:ss'"
        :disabled="config.disabled"
        :style="{ width: config.width || '100%' }"
      />

      <!-- 树选择 -->
      <el-tree-select
        v-else-if="config.type === 'tree-select'"
        v-model="modelValue"
        :data="fieldOptions"
        :props="config.treeProps || { value: 'value', label: 'label', children: 'children' }"
        :placeholder="config.placeholder || `请选择${config.label}`"
        :clearable="config.clearable !== false"
        :multiple="config.multiple"
        :check-strictly="config.checkStrictly"
        :disabled="config.disabled"
        :style="{ width: config.width || '100%' }"
      />

      <!-- 级联选择 -->
      <el-cascader
        v-else-if="config.type === 'cascader'"
        v-model="modelValue"
        :options="fieldOptions"
        :props="config.cascaderProps"
        :placeholder="config.placeholder || `请选择${config.label}`"
        :clearable="config.clearable !== false"
        :disabled="config.disabled"
        :style="{ width: config.width || '100%' }"
      />

      <!-- 滑块 -->
      <el-slider
        v-else-if="config.type === 'slider'"
        v-model="modelValue"
        :min="config.min || 0"
        :max="config.max || 100"
        :step="config.step || 1"
        :disabled="config.disabled"
        :style="{ width: config.width || '100%' }"
      />

      <!-- 评分 -->
      <el-rate
        v-else-if="config.type === 'rate'"
        v-model="modelValue"
        :max="config.max || 5"
        :allow-half="config.allowHalf"
        :disabled="config.disabled"
      />

      <!-- 颜色选择 -->
      <el-color-picker
        v-else-if="config.type === 'color'"
        v-model="modelValue"
        :disabled="config.disabled"
      />

      <!-- 图片上传 -->
      <ImageUpload
        v-else-if="config.type === 'image-upload'"
        v-model="modelValue"
        v-model:ossIds="ossIds"
        :limit="config.limit || 5"
        :file-size="config.fileSize || 5"
        :file-type="config.fileType || ['png', 'jpg', 'jpeg']"
        :disabled="config.disabled"
      />

      <!-- 文件上传 -->
      <FileUpload
        v-else-if="config.type === 'file-upload'"
        v-model="modelValue"
        v-model:ossIds="ossIds"
        :limit="config.limit || 5"
        :file-size="config.fileSize || 10"
        :file-type="config.fileType"
        :disabled="config.disabled"
      />

      <!-- 富文本编辑器 -->
      <Editor
        v-else-if="config.type === 'editor'"
        v-model="modelValue"
        :min-height="config.minHeight || 200"
        :disabled="config.disabled"
      />

      <!-- 自定义插槽 -->
      <slot
        v-else-if="config.type === 'slot'"
        :name="config.slotName || config.prop"
        :modelValue="modelValue"
        :config="config"
        :form="form"
        :onChange="handleSlotChange"
      />

      <!-- 默认：输入框 -->
      <el-input
        v-else
        v-model="modelValue"
        :placeholder="config.placeholder || `请输入${config.label}`"
        :clearable="config.clearable !== false"
        :disabled="config.disabled"
        :style="{ width: config.width || '100%' }"
      />
    </el-form-item>
  </template>
</template>

<script setup>
import { computed, ref, watch, inject, unref } from 'vue'
import { useDict } from '@/composables'
import { QuestionFilled } from '@element-plus/icons-vue'
import ImageUpload from '@/components/FileImage/ImageUpload/index.vue'
import FileUpload from '@/components/FileImage/FileUpload/index.vue'
import Editor from '@/components/Editor/index.vue'

const props = defineProps({
  config: {
    type: Object,
    required: true
  },
  modelValue: {
    type: [String, Number, Boolean, Array, Date, Object],
    default: undefined
  },
  form: {
    type: Object,
    default: () => ({})
  },
  mode: {
    type: String,
    default: 'add' // 'add' | 'edit'
  }
})

const emit = defineEmits(['update:modelValue', 'update:ossIds'])

// 双向绑定
const modelValue = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

// ossIds 双向绑定（用于 image-upload）
const ossIds = computed({
  get: () => props.form?.ossIds || [],
  set: (val) => {
    if (props.form) {
      props.form.ossIds = val
    }
    emit('update:ossIds', val)
  }
})

// 字典缓存
const dictCache = inject('dictCache', {})

// 获取字段选项
const fieldOptions = computed(() => {
  // 优先使用 options 函数或数组
  if (props.config.options) {
    const opts = typeof props.config.options === 'function'
      ? props.config.options(props.form, props.mode)
      : props.config.options
    // 处理 ref 对象
    return unref(opts) || []
  }

  // 使用字典
  if (props.config.dict) {
    // 尝试从注入的字典缓存获取
    if (dictCache[props.config.dict]) {
      return unref(dictCache[props.config.dict]) || []
    }
    // 否则通过 useDict 获取
    const dicts = useDict(props.config.dict)
    const dictData = dicts[props.config.dict]
    // 处理 ref 对象
    return unref(dictData) || []
  }

  return []
})

// 选项的 key 配置
const valueKey = computed(() => props.config.valueKey || 'value')
const labelKey = computed(() => props.config.labelKey || 'label')

// ========== 条件逻辑 ==========

// 使用 ref + watch 确保响应式追踪（解决 new Function 无法追踪的问题）
const isFieldVisible = ref(true)
const isFieldRequired = ref(false)

// 计算可见性和必填状态的函数
function updateFieldState() {
  const formValue = props.form

  // 计算可见性
  if (props.config.visibleOn) {
    isFieldVisible.value = evaluateExpression(props.config.visibleOn, formValue)
  } else if (typeof props.config.visible === 'function') {
    isFieldVisible.value = props.config.visible(formValue, props.mode)
  } else {
    isFieldVisible.value = props.config.visible !== false
  }

  // 计算是否必填
  if (props.config.requiredOn) {
    isFieldRequired.value = evaluateExpression(props.config.requiredOn, formValue)
  } else if (typeof props.config.required === 'function') {
    isFieldRequired.value = props.config.required(formValue, props.mode)
  } else {
    isFieldRequired.value = props.config.required === true
  }
}

// 使用 deep watch 监听 form 变化
watch(
  () => props.form,
  () => updateFieldState(),
  { immediate: true, deep: true }
)

// 同时监听 config 变化
watch(
  () => props.config,
  () => updateFieldState(),
  { immediate: true }
)

// 计算验证规则
const computedRules = computed(() => {
  const rules = [...(props.config.rules || [])]

  // 如果条件必填或配置了必填，添加必填规则
  if (isFieldRequired.value || props.config.required) {
    // 检查是否已存在必填规则
    const hasRequiredRule = rules.some(r => r.required)
    if (!hasRequiredRule) {
      const trigger = getTriggerByType(props.config.type)
      rules.unshift({
        required: true,
        message: props.config.requiredMessage || getRequiredMessage(props.config),
        trigger
      })
    }
  }

  return rules
})

// ========== 辅助函数 ==========

// 获取选项值
function getItemValue(item) {
  const key = props.config.valueKey || 'value'
  return item[key]
}

// 获取选项标签
function getItemLabel(item) {
  const key = props.config.labelKey || 'label'
  return item[key]
}

// 执行字符串表达式
function evaluateExpression(expression, context) {
  try {
    // 创建安全的执行环境
    const fn = new Function('form', 'mode', `return ${expression}`)
    return fn(context, props.mode)
  } catch (e) {
    console.warn(`[FormFieldItem] 表达式执行失败: ${expression}`, e)
    return true
  }
}

// 根据类型获取默认触发方式
function getTriggerByType(type) {
  const changeTypes = ['select', 'radio', 'checkbox', 'switch', 'date', 'datetime', 'time', 'tree-select', 'cascader']
  return changeTypes.includes(type) ? 'change' : 'blur'
}

// 获取默认必填提示
function getRequiredMessage(config) {
  const typeMessages = {
    'select': '请选择',
    'radio': '请选择',
    'checkbox': '请选择',
    'tree-select': '请选择',
    'cascader': '请选择',
    'date': '请选择',
    'datetime': '请选择',
    'time': '请选择',
    'image-upload': '请上传',
    'file-upload': '请上传',
    'editor': '请输入'
  }
  const prefix = typeMessages[config.type] || '请输入'
  return `${prefix}${config.label}`
}

// 插槽值变化处理
function handleSlotChange(val) {
  modelValue.value = val
}
</script>

<style scoped>
/* 条件必填样式（没有 required 属性但动态必填时显示红星） */
:deep(.is-required > .el-form-item__label::before) {
  content: '*';
  color: var(--el-color-danger);
  margin-right: 4px;
}

/* tip 图标样式 */
.el-icon {
  margin-right: 4px;
  cursor: pointer;
  color: var(--el-color-info);
}
</style>