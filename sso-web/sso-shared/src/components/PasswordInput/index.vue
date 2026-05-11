<template>
  <div class="password-input">
    <el-input
      v-model="modelValue"
      type="password"
      :placeholder="placeholder"
      :show-password="showPassword"
      :disabled="disabled"
      :maxlength="maxlength"
      @input="handleInput"
    />
    <div class="password-strength" v-if="showStrength">
      <el-progress
        :percentage="strengthPercent"
        :color="strengthColor"
        :stroke-width="4"
        :show-text="false"
      />
      <span class="strength-text" :style="{ color: strengthColor }">
        {{ strengthText }}
      </span>
    </div>
  </div>
</template>

<script setup>
import { checkPasswordStrength } from '../../utils/validate'

const props = defineProps({
  modelValue: {
    type: String,
    default: ''
  },
  placeholder: {
    type: String,
    default: '请输入密码'
  },
  showPassword: {
    type: Boolean,
    default: true
  },
  showStrength: {
    type: Boolean,
    default: false
  },
  disabled: {
    type: Boolean,
    default: false
  },
  maxlength: {
    type: Number,
    default: 20
  }
})

const emit = defineEmits(['update:modelValue', 'change'])

const modelValue = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const strength = computed(() => checkPasswordStrength(modelValue.value))

const strengthPercent = computed(() => strength.value * 25)

const strengthText = computed(() => {
  const texts = ['', '弱', '中', '强', '很强']
  return texts[strength.value] || ''
})

const strengthColor = computed(() => {
  const colors = ['#F56C6C', '#E6A23C', '#409EFF', '#67C23A']
  return colors[strength.value - 1] || '#F56C6C'
})

function handleInput(val) {
  emit('change', val)
}
</script>

<style scoped>
.password-input {
  width: 100%;
}

.password-strength {
  margin-top: 8px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.strength-text {
  font-size: 12px;
  min-width: 36px;
}
</style>