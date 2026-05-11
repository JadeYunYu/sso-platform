<template>
  <Transition name="context-menu">
    <div
      v-show="visible"
      ref="menuRef"
      class="context-menu"
      :style="menuStyle"
      @click.stop
    >
      <!-- 菜单项列表 -->
      <div class="menu-content">
        <template v-for="(item, index) in computedItems" :key="index">
          <!-- 分隔线 -->
          <div v-if="item.isDivider" class="menu-divider"></div>
          <!-- 菜单项 -->
          <div
            v-else
            class="menu-item"
            :class="{
              'is-disabled': item.disabled,
              'is-danger': item.danger
            }"
            @click="handleItemClick(item)"
          >
            <div class="item-icon" v-if="item.icon">
              <component :is="item.icon" />
            </div>
            <span class="item-label">{{ item.label }}</span>
            <!-- 快捷键提示 -->
            <span v-if="item.shortcut" class="item-shortcut">{{ item.shortcut }}</span>
          </div>
        </template>
      </div>
    </div>
  </Transition>
</template>

<script setup>
/**
 * ContextMenu 右键菜单组件
 *
 * @description 通用的右键菜单组件，支持自定义菜单项、分隔线、禁用状态、危险操作样式等
 * @example
 * <ContextMenu ref="contextMenuRef" :items="menuItems" />
 *
 * // 菜单项配置
 * const menuItems = [
 *   { icon: RefreshRight, label: '刷新页面', handler: () => refresh() },
 *   { divided: true },
 *   { icon: Close, label: '关闭当前', danger: true, handler: () => close() }
 * ]
 *
 * // 显示菜单
 * contextMenuRef.value.show(event)
 */

const props = defineProps({
  /** 菜单项配置数组 */
  items: {
    type: Array,
    default: () => []
  },
  /** 菜单最小宽度 */
  minWidth: {
    type: Number,
    default: 160
  },
  /** 菜单最大宽度 */
  maxWidth: {
    type: Number,
    default: 240
  },
  /** 相对于容器定位还是全局定位 */
  relative: {
    type: Boolean,
    default: true
  }
})

const emits = defineEmits(['select', 'close'])

const visible = ref(false)
const menuRef = ref(null)
const position = reactive({ x: 0, y: 0 })
const containerRect = ref(null)

// 计算菜单样式
const menuStyle = computed(() => {
  const style = {
    minWidth: `${props.minWidth}px`,
    maxWidth: `${props.maxWidth}px`
  }

  if (props.relative) {
    style.left = `${position.x}px`
    style.top = `${position.y}px`
  } else {
    style.position = 'fixed'
    style.left = `${position.x}px`
    style.top = `${position.y}px`
  }

  return style
})

// 计算菜单项（智能处理分隔线）
const computedItems = computed(() => {
  const result = []
  let pendingDivider = false

  for (let i = 0; i < props.items.length; i++) {
    const item = props.items[i]

    // 分隔线项
    if (item.divided) {
      // 标记有待处理的分隔线，等下一个可见菜单项时显示
      pendingDivider = true
      continue
    }

    // 普通菜单项
    if (item.visible !== false) {
      // 如果有待处理的分隔线，且不是第一个菜单项，添加分隔线
      if (pendingDivider && result.length > 0) {
        result.push({ isDivider: true })
        pendingDivider = false
      }
      result.push(item)
    }
  }

  return result
})

/**
 * 显示菜单
 * @param {MouseEvent} event - 触发事件
 * @param {DOMRect} parentRect - 父容器边界（relative 模式需要）
 */
function show(event, parentRect) {
  containerRect.value = parentRect || event.target.getBoundingClientRect()

  // 计算位置
  let x, y

  if (props.relative && parentRect) {
    // 相对于容器定位
    x = event.clientX - parentRect.left
    y = event.clientY - parentRect.top + 5
  } else {
    // 全局定位
    x = event.clientX
    y = event.clientY + 5
  }

  // 防止超出边界（延迟计算，等 DOM 渲染后）
  position.x = x
  position.y = y
  visible.value = true

  // DOM 渲染后调整位置
  nextTick(() => {
    adjustPosition()
  })

  // 添加全局点击监听
  document.body.addEventListener('click', handleClickOutside)
  document.addEventListener('keydown', handleKeyDown)
}

// 调整位置防止超出边界
function adjustPosition() {
  if (!menuRef.value) return

  const menuRect = menuRef.value.getBoundingClientRect()
  const viewportWidth = window.innerWidth
  const viewportHeight = window.innerHeight

  // 水平方向超出右边界
  if (menuRect.right > viewportWidth - 10) {
    if (props.relative && containerRect.value) {
      position.x = containerRect.value.width - menuRect.width - 10
    } else {
      position.x = viewportWidth - menuRect.width - 10
    }
  }

  // 垂直方向超出下边界
  if (menuRect.bottom > viewportHeight - 10) {
    if (props.relative && containerRect.value) {
      position.y = containerRect.value.height - menuRect.height - 10
    } else {
      position.y = viewportHeight - menuRect.height - 10
    }
  }
}

// 点击外部关闭
function handleClickOutside(e) {
  if (menuRef.value && !menuRef.value.contains(e.target)) {
    close()
  }
}

// ESC 关闭
function handleKeyDown(e) {
  if (e.key === 'Escape') {
    close()
  }
}

// 关闭菜单
function close() {
  visible.value = false
  document.body.removeEventListener('click', handleClickOutside)
  document.removeEventListener('keydown', handleKeyDown)
  emits('close')
}

// 菜单项点击
function handleItemClick(item) {
  if (item.disabled) return

  close()

  if (item.handler) {
    item.handler()
  }

  emits('select', item)
}

// 暴露方法
defineExpose({
  show,
  close
})

// 组件卸载时清理监听
onUnmounted(() => {
  document.body.removeEventListener('click', handleClickOutside)
  document.removeEventListener('keydown', handleKeyDown)
})
</script>

<style lang="scss" scoped>
.context-menu {
  position: absolute;
  z-index: 3000;
  background: var(--el-bg-color-overlay);
  border-radius: 12px;
  padding: 6px 0;
  box-shadow:
    0 6px 16px 0 rgba(0, 0, 0, 0.08),
    0 3px 6px -4px rgba(0, 0, 0, 0.12),
    0 9px 28px 8px rgba(0, 0, 0, 0.05);
  border: 1px solid var(--el-border-color-light);
  backdrop-filter: blur(4px);

  .menu-content {
    display: flex;
    flex-direction: column;
    gap: 2px;
  }

  .menu-divider {
    height: 1px;
    margin: 4px 12px;
    background: var(--el-border-color-lighter);
  }

  .menu-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 10px 16px;
    margin: 0 4px;
    border-radius: 8px;
    cursor: pointer;
    font-size: 14px;
    color: var(--el-text-color-primary);
    transition: all 0.2s ease;
    position: relative;

    &:hover:not(.is-disabled) {
      background: var(--el-fill-color-light);
    }

    &:active:not(.is-disabled) {
      background: var(--el-fill-color);
      transform: scale(0.98);
    }

    &.is-disabled {
      opacity: 0.5;
      cursor: not-allowed;
    }

    &.is-danger {
      color: var(--el-color-danger);

      &:hover:not(.is-disabled) {
        background: rgba(220, 76, 100, 0.1);
      }

      .item-icon {
        color: var(--el-color-danger);
      }
    }

    .item-icon {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 18px;
      height: 18px;
      color: var(--el-text-color-secondary);
      flex-shrink: 0;

      svg {
        width: 100%;
        height: 100%;
      }
    }

    .item-label {
      flex: 1;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .item-shortcut {
      font-size: 12px;
      color: var(--el-text-color-placeholder);
      background: var(--el-fill-color);
      padding: 2px 6px;
      border-radius: 4px;
      margin-left: auto;
    }
  }
}

// 入场动画
.context-menu-enter-active {
  animation: context-menu-in 0.15s ease-out;
}

.context-menu-leave-active {
  animation: context-menu-out 0.1s ease-in;
}

@keyframes context-menu-in {
  from {
    opacity: 0;
    transform: translateY(-8px) scale(0.95);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

@keyframes context-menu-out {
  from {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
  to {
    opacity: 0;
    transform: translateY(-4px) scale(0.98);
  }
}
</style>