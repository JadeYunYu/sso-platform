<template>
  <div class="strength-bar-wrapper">
    <span class="strength-label">密码强度：</span>
    <div class="strength-bar">
      <div class="segment" :class="{ active: level >= 1, weak: level === 1 }"></div>
      <div class="segment" :class="{ active: level >= 2, medium: level === 2 }"></div>
      <div class="segment" :class="{ active: level >= 3, strong: level === 3 }"></div>
    </div>
    <span class="strength-text" :class="strengthClass">{{ strengthText }}</span>
  </div>
</template>

<script setup>
const props = defineProps({
  password: {
    type: String,
    default: ''
  },
  username: {
    type: String,
    default: ''
  }
})

// 检测规则（简化版，只用于强度计算）
const checks = computed(() => {
  const pwd = props.password || ''
  return {
    length: pwd.length >= 8 && pwd.length <= 20,
    digit: /\d/.test(pwd),
    letter: /[a-zA-Z]/.test(pwd),
    special: /[!"#$%&'()*+,\-.\/:;<=>?@[\\\]^_`{|}~]/.test(pwd),
    hasSeq: /[a-z]{3,}/i.test(pwd) && /(abc|bcd|cde|def|efg|fgh|ghi|hij|ijk|jkl|klm|lmn|mno|nop|opq|pqr|qrs|rst|stu|tuv|uvw|vwx|wxy|xyz)/i.test(pwd),
    hasRepeat: /(.)\1{2,}/.test(pwd)
  }
})

// 计算强度等级
const level = computed(() => {
  const pwd = props.password || ''
  if (!pwd) return 0

  const { length, digit, letter, special, hasSeq, hasRepeat } = checks.value
  let score = 0

  // 基础分数
  if (length) score += 2
  if (digit) score += 1
  if (letter) score += 1
  if (special) score += 2

  // 扣分项
  if (hasSeq) score -= 1
  if (hasRepeat) score -= 1

  // 长度加分
  if (pwd.length >= 12) score += 1
  if (pwd.length >= 16) score += 1

  // 确保分数在有效范围内
  score = Math.max(0, Math.min(score, 6))

  if (score <= 2) return 1  // 弱
  if (score <= 4) return 2  // 中
  return 3                   // 强
})

const strengthClass = computed(() => {
  if (level.value === 0) return ''
  if (level.value === 1) return 'weak'
  if (level.value === 2) return 'medium'
  return 'strong'
})

const strengthText = computed(() => {
  if (level.value === 0) return ''
  if (level.value === 1) return '弱'
  if (level.value === 2) return '中'
  return '强'
})
</script>

<style lang="scss" scoped>
.strength-bar-wrapper {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;

  .strength-label {
    font-size: 13px;
    color: #606266;
  }

  .strength-bar {
    display: flex;
    gap: 4px;
    flex: 1;

    .segment {
      flex: 1;
      height: 8px;
      background: #e4e7ed;
      border-radius: 2px;
      transition: background 0.3s;

      &.active {
        &.weak {
          background: #f56c6c;
        }

        &.medium {
          background: #e6a23c;
        }

        &.strong {
          background: #67c23a;
        }
      }
    }
  }

  .strength-text {
    font-size: 13px;
    font-weight: 500;
    min-width: 50px;
    text-align: right;

    &.weak {
      color: #f56c6c;
    }

    &.medium {
      color: #e6a23c;
    }

    &.strong {
      color: #67c23a;
    }
  }
}
</style>