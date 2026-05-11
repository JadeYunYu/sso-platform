<template>
  <div>
    <el-dropdown trigger="click" @command="handleSetSize">
      <div class="size-icon--style">
        <svg-icon class-name="size-icon" icon-class="size" />
      </div>
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item v-for="item of sizeOptions" :key="item.value" :disabled="size === item.value" :command="item.value">
            {{ item.label }}
          </el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>
  </div>
</template>

<script setup>
import { useMessage } from 'sso-shared/composables'

/**
 * SizeSelect 组件
 * 需要传入 useAppStore 函数来获取应用状态
 *
 * @param {Function} getAppStore - 获取 app store 的函数
 */
const props = defineProps({
  getAppStore: {
    type: Function,
    required: true
  }
})

const appStore = props.getAppStore()
const size = computed(() => appStore.size)
const message = useMessage()
const sizeOptions = ref([
  { label: "较大", value: "large" },
  { label: "默认", value: "default" },
  { label: "稍小", value: "small" },
])

function handleSetSize(size) {
  message.loading("正在设置布局大小，请稍候...")
  appStore.setSize(size)
  setTimeout(() => window.location.reload(), 1000)
}
</script>

<style lang='scss' scoped>
.size-icon--style {
  font-size: 18px;
  line-height: 50px;
  padding-right: 7px;
}
</style>