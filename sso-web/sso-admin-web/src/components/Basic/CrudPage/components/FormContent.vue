<template>
  <div class="form-content" v-loading="loading">
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      :label-width="formConfig.labelWidth || '100px'"
      :label-position="formConfig.labelPosition || 'right'"
    >
      <!-- 默认布局：栅格布局 -->
      <el-row :gutter="formConfig.gutter || 20" v-if="formConfig.layout !== 'table'">
        <template v-for="field in visibleFields" :key="field.prop">
          <el-col :span="field.span || formConfig.span || 24">
            <FormFieldItem
              v-model="formData[field.prop]"
              :config="field"
              :form="formData"
              :mode="mode"
            >
              <!-- 传递自定义插槽 -->
              <template v-if="field.type === 'slot'" #[getSlotName(field)]="slotProps">
                <slot :name="getSlotName(field)" v-bind="slotProps" />
              </template>
            </FormFieldItem>
          </el-col>
        </template>
      </el-row>

      <!-- 表格布局 -->
      <div v-else class="form-table">
        <template v-for="(row, rowIndex) in tableRows" :key="rowIndex">
          <div class="form-row">
            <template v-for="field in row" :key="field.prop">
              <div class="form-cell label" :class="{ required: isFieldRequired(field) }">
                {{ field.label }}
              </div>
              <div class="form-cell value" :class="{ 'colspan-3': field.colspan === 3 }">
                <el-form-item :prop="field.prop">
                  <FormFieldItem
                    v-model="formData[field.prop]"
                    :config="field"
                    :form="formData"
                    :mode="mode"
                  >
                    <!-- 传递自定义插槽 -->
                    <template v-if="field.type === 'slot'" #[getSlotName(field)]="slotProps">
                      <slot :name="getSlotName(field)" v-bind="slotProps" />
                    </template>
                  </FormFieldItem>
                </el-form-item>
              </div>
            </template>
          </div>
        </template>
      </div>

      <!-- 表单底部插槽 -->
      <slot name="form-footer" :form="formData" />
    </el-form>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import FormFieldItem from './FormFieldItem.vue'

const props = defineProps({
  formConfig: {
    type: Object,
    required: true
  },
  form: {
    type: Object,
    default: () => ({})
  },
  mode: {
    type: String,
    default: 'add'
  },
  loading: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:form'])

// ========== 表单引用 ==========
const formRef = ref(null)

// ========== 表单数据（使用 reactive 确保深层响应式） ==========
const formData = reactive({})

// 监听传入的 form 变化，同步到 reactive formData
watch(
  () => props.form,
  (val) => {
    // 清空旧数据，添加新数据
    Object.keys(formData).forEach(key => {
      delete formData[key]
    })
    if (val) {
      Object.assign(formData, val)
    }
  },
  { immediate: true, deep: true }
)

// ========== 可见字段过滤 ==========
const visibleFields = computed(() => {
  return props.formConfig.fields?.filter(field => {
    // 如果有 visibleOn 表达式
    if (field.visibleOn) {
      return evaluateExpression(field.visibleOn, formData)
    }
    // 如果有 visible 函数
    if (typeof field.visible === 'function') {
      return field.visible(formData, props.mode)
    }
    return field.visible !== false
  }) || []
})

// ========== 表格布局处理 ==========
const tableRows = computed(() => {
  if (props.formConfig.layout !== 'table') return []

  const rows = []
  let currentRow = []

  visibleFields.value.forEach(field => {
    const colspan = field.colspan || 1
    const cellsNeeded = colspan * 2 // 每个字段需要 label + value 两个单元格

    // 如果当前行放不下，开始新行
    if (currentRow.length > 0 && currentRow.length + cellsNeeded > 4) {
      rows.push(currentRow)
      currentRow = []
    }

    currentRow.push(field)

    // 如果设置了 colspan=3（占整行），开始新行
    if (colspan === 3) {
      rows.push(currentRow)
      currentRow = []
    }
  })

  if (currentRow.length > 0) {
    rows.push(currentRow)
  }

  return rows
})

// ========== 验证规则 ==========
const formRules = computed(() => {
  const rules = {}
  props.formConfig.fields?.forEach(field => {
    const fieldRules = []

    // 必填规则
    if (field.required) {
      fieldRules.push({
        required: true,
        message: field.requiredMessage || getRequiredMessage(field),
        trigger: getTriggerByType(field.type)
      })
    }

    // 自定义规则
    if (field.rules) {
      fieldRules.push(...field.rules)
    }

    if (fieldRules.length > 0) {
      rules[field.prop] = fieldRules
    }
  })
  return rules
})

// ========== 辅助函数 ==========

// 获取插槽名称
function getSlotName(field) {
  return field.slotName || field.prop
}

// 执行字符串表达式
function evaluateExpression(expression, context) {
  try {
    const fn = new Function('form', 'mode', `return ${expression}`)
    return fn(context, props.mode)
  } catch (e) {
    console.warn(`[FormContent] 表达式执行失败: ${expression}`, e)
    return true
  }
}

// 判断字段是否必填（用于表格布局的样式）
function isFieldRequired(field) {
  if (field.required) return true
  if (field.requiredOn) {
    return evaluateExpression(field.requiredOn, formData)
  }
  return false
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

// ========== 暴露方法 ==========

// 验证表单
function validate() {
  return formRef.value?.validate()
}

// 重置表单
function resetForm() {
  formRef.value?.resetFields()
}

// 获取表单数据（可扩展处理逻辑）
function getFormData() {
  return { ...formData }
}

// 设置表单数据
function setFormData(data) {
  Object.keys(formData).forEach(key => {
    delete formData[key]
  })
  if (data) {
    Object.assign(formData, data)
  }
}

defineExpose({
  validate,
  resetForm,
  getFormData,
  setFormData
})
</script>

<style scoped lang="scss">
.form-content {
  padding: 0 10px;
}

/* 表格布局样式 */
.form-table {
  border: 1px solid #ebeef5;
  border-radius: 4px;
  overflow: hidden;
}

.form-row {
  display: flex;
  border-bottom: 1px solid #ebeef5;

  &:last-child {
    border-bottom: none;
  }
}

.form-cell {
  padding: 12px 15px;
  border-right: 1px solid #ebeef5;
  display: flex;
  align-items: center;

  &:last-child {
    border-right: none;
  }

  &.label {
    background-color: #fafafa;
    font-weight: 500;
    color: #606266;
    width: 120px;
    flex-shrink: 0;

    &.required::before {
      content: '*';
      color: #f56c6c;
      margin-right: 4px;
    }
  }

  &.value {
    flex: 1;
    min-width: 200px;

    &.colspan-3 {
      flex: 3;
    }

    :deep(.el-form-item) {
      margin-bottom: 0;
    }

    :deep(.el-form-item__content) {
      width: 100%;
    }
  }
}
</style>