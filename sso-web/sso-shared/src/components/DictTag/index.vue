<template>
  <el-tag
    :type="tagType"
    :class="['dict-tag', className]"
    :effect="effect"
    :size="size"
  >
    {{ label }}
  </el-tag>
</template>

<script setup>
const props = defineProps({
  // 字典项数据
  dictItem: {
    type: Object,
    default: null
  },
  // 直接传入值和类型
  value: {
    type: [String, Number],
    default: ''
  },
  type: {
    type: String,
    default: ''
  },
  label: {
    type: String,
    default: ''
  },
  className: {
    type: String,
    default: ''
  },
  effect: {
    type: String,
    default: 'light'
  },
  size: {
    type: String,
    default: 'default'
  }
})

// 计算tag类型
const tagType = computed(() => {
  if (props.dictItem) {
    return props.dictItem.type || 'info'
  }
  return props.type || 'info'
})

// 计算显示文本
const label = computed(() => {
  if (props.dictItem) {
    return props.dictItem.label
  }
  return props.label
})
</script>

<style scoped>
.dict-tag {
  margin: 2px;
}
</style>