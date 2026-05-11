<template>
  <div class="password-rule-tip">
    <div class="rule-title">密码要求：</div>
    <ul class="rule-list">
      <li :class="{ 'rule-pass': rules.length }">
        <el-icon v-if="rules.length"><CircleCheckFilled /></el-icon>
        <el-icon v-else><CircleCloseFilled /></el-icon>
        <span>长度 8-20 位</span>
      </li>
      <li :class="{ 'rule-pass': rules.digit }">
        <el-icon v-if="rules.digit"><CircleCheckFilled /></el-icon>
        <el-icon v-else><CircleCloseFilled /></el-icon>
        <span>包含数字</span>
      </li>
      <li :class="{ 'rule-pass': rules.letter }">
        <el-icon v-if="rules.letter"><CircleCheckFilled /></el-icon>
        <el-icon v-else><CircleCloseFilled /></el-icon>
        <span>包含字母（大小写均可）</span>
      </li>
      <li :class="{ 'rule-pass': rules.special }">
        <el-icon v-if="rules.special"><CircleCheckFilled /></el-icon>
        <el-icon v-else><CircleCloseFilled /></el-icon>
        <span>包含特殊符号</span>
      </li>
      <li :class="{ 'rule-pass': !rules.hasHorizontalSeq }">
        <el-icon v-if="!rules.hasHorizontalSeq"><CircleCheckFilled /></el-icon>
        <el-icon v-else><CircleCloseFilled /></el-icon>
        <span>不能包含键盘横向连续（如qwer、asdf）</span>
      </li>
      <li :class="{ 'rule-pass': !rules.hasSlopeSeq }">
        <el-icon v-if="!rules.hasSlopeSeq"><CircleCheckFilled /></el-icon>
        <el-icon v-else><CircleCloseFilled /></el-icon>
        <span>不能包含键盘斜向连续（如qaz、1qaz）</span>
      </li>
      <li :class="{ 'rule-pass': !rules.hasLogicSeq }">
        <el-icon v-if="!rules.hasLogicSeq"><CircleCheckFilled /></el-icon>
        <el-icon v-else><CircleCloseFilled /></el-icon>
        <span>不能包含逻辑连续（如abc、cba）</span>
      </li>
      <li :class="{ 'rule-pass': !rules.hasSameChars }">
        <el-icon v-if="!rules.hasSameChars"><CircleCheckFilled /></el-icon>
        <el-icon v-else><CircleCloseFilled /></el-icon>
        <span>不能包含连续相同字符（如aaa、111）</span>
      </li>
      <li :class="{ 'rule-pass': !rules.hasSimpleWord }">
        <el-icon v-if="!rules.hasSimpleWord"><CircleCheckFilled /></el-icon>
        <el-icon v-else><CircleCloseFilled /></el-icon>
        <span>不能使用常用弱密码</span>
      </li>
      <li :class="{ 'rule-pass': !rules.hasUsername }">
        <el-icon v-if="!rules.hasUsername"><CircleCheckFilled /></el-icon>
        <el-icon v-else><CircleCloseFilled /></el-icon>
        <span>不能包含账号或账号倒序</span>
      </li>
    </ul>
  </div>
</template>

<script setup>
import { CircleCheckFilled, CircleCloseFilled } from '@element-plus/icons-vue'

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

// 键盘横向规则
const KEYBOARD_HORIZONTAL_ARR = ['01234567890', 'qwertyuiop', 'asdfghjkl', 'zxcvbnm']

// 键盘斜向规则
const KEYBOARD_SLOPE_ARR = ['1qaz', '2wsx', '3edc', '4rfv', '5tgb', '6yhn', '7ujm', '8ik,', '9ol.', '0p;/',
  '=[;.', '-pl,', '0okm', '9ijn', '8uhb', '7ygv', '6tfc', '5rdx', '4esz']

// 常用词库
const SIMPLE_WORDS = ['admin', 'szim', 'epicrouter', 'password', 'grouter', 'dare', 'root',
  'guest', 'user', 'success', 'mustang', 'jordan', 'test', 'hunter', 'jennifer', 'batman',
  'thomas', 'soccer', 'killer', 'george', 'summer', 'hello', 'secret', 'enter', 'cookie', 'administrator',
  'xiaoming', 'taobao', 'iloveyou', 'woaini',
  'monkey', 'letmein', 'trustno1', 'dragon', 'baseball', 'master', 'sunshine', 'ashley', 'bailey', 'shadow',
  'superman', 'football', 'michael', 'qazwsx']

// 特殊符号集合
const SPECIAL_CHAR = "!\"#$%&'()*+,-./:;<=>?@[\\]^_`{|}~"

// 检测阈值
const LIMIT_HORIZONTAL_NUM = 4
const LIMIT_SLOPE_NUM = 3
const LIMIT_LOGIC_NUM = 3
const LIMIT_SAME_NUM = 3

// 键盘横向连续检测
function checkLateralKeyboardSite(password) {
  const lowerPassword = password.toLowerCase()
  const n = lowerPassword.length
  for (let i = 0; i + LIMIT_HORIZONTAL_NUM <= n; i++) {
    const subStr = lowerPassword.substring(i, i + LIMIT_HORIZONTAL_NUM)
    for (const configStr of KEYBOARD_HORIZONTAL_ARR) {
      const revOrderStr = configStr.split('').reverse().join('')
      if (configStr.includes(subStr) || revOrderStr.includes(subStr)) {
        return true
      }
    }
  }
  return false
}

// 键盘斜向连续检测
function checkKeyboardSlantSite(password) {
  const lowerPassword = password.toLowerCase()
  const n = lowerPassword.length
  for (let i = 0; i + LIMIT_SLOPE_NUM <= n; i++) {
    const subStr = lowerPassword.substring(i, i + LIMIT_SLOPE_NUM)
    for (const configStr of KEYBOARD_SLOPE_ARR) {
      const revOrderStr = configStr.split('').reverse().join('')
      if (configStr.includes(subStr) || revOrderStr.includes(subStr)) {
        return true
      }
    }
  }
  return false
}

// 逻辑位置连续检测（abc、cba）
function checkSequentialChars(password) {
  const lowerPassword = password.toLowerCase()
  const n = lowerPassword.length
  const pwdCharArr = lowerPassword.split('')
  for (let i = 0; i + LIMIT_LOGIC_NUM <= n; i++) {
    let normalCount = 0
    let reversedCount = 0
    for (let j = 0; j < LIMIT_LOGIC_NUM - 1; j++) {
      if (pwdCharArr[i + j + 1].charCodeAt(0) - pwdCharArr[i + j].charCodeAt(0) === 1) {
        normalCount++
        if (normalCount === LIMIT_LOGIC_NUM - 1) return true
      }
      if (pwdCharArr[i + j].charCodeAt(0) - pwdCharArr[i + j + 1].charCodeAt(0) === 1) {
        reversedCount++
        if (reversedCount === LIMIT_LOGIC_NUM - 1) return true
      }
    }
  }
  return false
}

// 相邻相同字符检测（aaa、111）
function checkSequentialSameChars(password) {
  const n = password.length
  const pwdCharArr = password.split('')
  for (let i = 0; i + LIMIT_SAME_NUM <= n; i++) {
    let count = 0
    for (let j = 0; j < LIMIT_SAME_NUM - 1; j++) {
      if (pwdCharArr[i + j] === pwdCharArr[i + j + 1]) {
        count++
        if (count === LIMIT_SAME_NUM - 1) return true
      }
    }
  }
  return false
}

// 常用词库检测
function checkSimpleWord(password) {
  return SIMPLE_WORDS.includes(password.toLowerCase())
}

// 账号检测
function checkPasswdAccount(password, account) {
  if (!account) return false
  const lowerPassword = password.toLowerCase()
  const lowerAccount = account.toLowerCase()
  const reversedAccount = lowerAccount.split('').reverse().join('')
  if (lowerPassword === lowerAccount || lowerPassword.includes(lowerAccount)) return true
  if (lowerPassword === reversedAccount) return true
  return false
}

// 计算规则验证状态
const rules = computed(() => {
  const pwd = props.password || ''
  const username = props.username || ''

  return {
    length: pwd.length >= 8 && pwd.length <= 20,
    digit: /\d/.test(pwd),
    letter: /[a-zA-Z]/.test(pwd),
    special: pwd.split('').some(c => SPECIAL_CHAR.includes(c)),
    hasHorizontalSeq: checkLateralKeyboardSite(pwd),
    hasSlopeSeq: checkKeyboardSlantSite(pwd),
    hasLogicSeq: checkSequentialChars(pwd),
    hasSameChars: checkSequentialSameChars(pwd),
    hasSimpleWord: checkSimpleWord(pwd),
    hasUsername: checkPasswdAccount(pwd, username)
  }
})

// 是否全部通过
const allPassed = computed(() => {
  return Object.entries(rules.value).every(([key, value]) => {
    if (key.startsWith('has')) return !value
    return value
  })
})

defineExpose({
  allPassed,
  rules
})
</script>

<style lang="scss" scoped>
.password-rule-tip {
  padding: 12px 16px;
  background: #f5f7fa;
  border-radius: 8px;
  font-size: 13px;

  .rule-title {
    color: #606266;
    font-weight: 500;
    margin-bottom: 8px;
  }

  .rule-list {
    list-style: none;
    padding: 0;
    margin: 0;

    li {
      display: flex;
      align-items: center;
      gap: 6px;
      padding: 4px 0;
      color: #909399;

      .el-icon {
        font-size: 16px;
      }

      &.rule-pass {
        color: #67c23a;

        .el-icon {
          color: #67c23a;
        }
      }

      &:not(.rule-pass) {
        .el-icon {
          color: #f56c6c;
        }
      }
    }
  }
}
</style>