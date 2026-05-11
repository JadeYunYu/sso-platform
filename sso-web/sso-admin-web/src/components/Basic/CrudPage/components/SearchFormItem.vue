<template>
  <el-form-item
    v-if="visible"
    :label="config.label"
    :prop="config.prop"
  >
    <!-- 输入框 -->
    <el-input
      v-if="config.type === 'input' || !config.type"
      v-model="modelValue"
      :placeholder="config.placeholder || `请输入${config.label}`"
      :clearable="config.clearable !== false"
      :style="{ width: config.width || '200px' }"
      @keyup.enter="handleEnter"
      @clear="handleChange"
    />

    <!-- 文本域 -->
    <el-input
      v-else-if="config.type === 'textarea'"
      v-model="modelValue"
      type="textarea"
      :placeholder="config.placeholder || `请输入${config.label}`"
      :style="{ width: config.width || '200px' }"
    />

    <!-- 数字输入 -->
    <el-input-number
      v-else-if="config.type === 'number'"
      v-model="modelValue"
      :placeholder="config.placeholder"
      :min="config.min"
      :max="config.max"
      :precision="config.precision"
      :style="{ width: config.width || '200px' }"
      @change="handleChange"
    />

    <!-- 下拉框 -->
    <el-select
      v-else-if="config.type === 'select'"
      v-model="modelValue"
      :placeholder="config.placeholder || `请选择${config.label}`"
      :clearable="config.clearable !== false"
      :style="{ width: config.width || '200px' }"
      @change="handleChange"
    >
      <el-option
        v-for="item in options"
        :key="item[config.valueKey || 'value']"
        :label="item[config.labelKey || 'label']"
        :value="item[config.valueKey || 'value']"
      />
    </el-select>

    <!-- 日期选择 -->
    <el-date-picker
      v-else-if="config.type === 'date'"
      v-model="modelValue"
      type="date"
      :placeholder="config.placeholder || `请选择${config.label}`"
      :value-format="config.valueFormat || 'YYYY-MM-DD'"
      :style="{ width: config.width || '200px' }"
      @change="handleChange"
    />

    <!-- 日期时间选择 -->
    <el-date-picker
      v-else-if="config.type === 'datetime'"
      v-model="modelValue"
      type="datetime"
      :placeholder="config.placeholder || `请选择${config.label}`"
      :value-format="config.valueFormat || 'YYYY-MM-DD HH:mm:ss'"
      :style="{ width: config.width || '200px' }"
      @change="handleChange"
    />

    <!-- 日期范围 -->
    <el-date-picker
      v-else-if="config.type === 'daterange'"
      v-model="modelValue"
      type="daterange"
      range-separator="-"
      start-placeholder="开始日期"
      end-placeholder="结束日期"
      :value-format="config.valueFormat || 'YYYY-MM-DD'"
      :style="{ width: config.width || '240px' }"
      @change="handleChange"
    />

    <!-- 树选择 -->
    <el-tree-select
      v-else-if="config.type === 'tree-select'"
      v-model="modelValue"
      :data="options"
      :placeholder="config.placeholder || `请选择${config.label}`"
      :clearable="config.clearable !== false"
      :style="{ width: config.width || '200px' }"
      @change="handleChange"
    />

    <!-- 自定义插槽 - 使用默认插槽 -->
    <slot
      v-else-if="config.slot"
      :modelValue="modelValue"
      :config="config"
      :onChange="handleSlotChange"
    />

    <!-- 默认输入框 -->
    <el-input
      v-else
      v-model="modelValue"
      :placeholder="config.placeholder || `请输入${config.label}`"
      :clearable="config.clearable !== false"
      :style="{ width: config.width || '200px' }"
      @keyup.enter="handleEnter"
      @clear="handleChange"
    />
  </el-form-item>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  config: {
    type: Object,
    required: true
  },
  modelValue: {
    type: [String, Number, Boolean, Array, Date],
    default: undefined
  },
  options: {
    type: Array,
    default: () => []
  },
  visible: {
    type: Boolean,
    default: true
  }
})

const emit = defineEmits(['update:modelValue', 'enter', 'change'])

const modelValue = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const handleEnter = () => {
  emit('enter')
}

const handleChange = () => {
  emit('change')
}

const handleSlotChange = (val) => {
  modelValue.value = val
  handleChange()
}
</script>