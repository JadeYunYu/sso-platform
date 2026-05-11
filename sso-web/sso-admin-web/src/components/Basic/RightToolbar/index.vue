<template>
  <div class="top-right-btn" :style="style">
    <el-row>
      <!-- 工具按钮组 -->
      <div class="toolbar-btn-group">
        <el-tooltip class="item" effect="dark" :content="showSearch ? '隐藏搜索' : '显示搜索'" placement="top" v-if="search">
          <button class="toolbar-btn" :class="{ 'is-active': showSearch }" @click="toggleSearch()">
            <el-icon><Filter /></el-icon>
          </button>
        </el-tooltip>
        <el-tooltip class="item" effect="dark" content="刷新" placement="top">
          <button class="toolbar-btn" @click="refresh()">
            <el-icon><Refresh /></el-icon>
          </button>
        </el-tooltip>
        <el-tooltip class="item" effect="dark" content="显隐列" placement="top" v-if="Object.keys(columns).length > 0">
          <button class="toolbar-btn" @click="showColumn()" v-if="showColumnsType == 'transfer'">
            <el-icon><Operation /></el-icon>
          </button>
          <el-dropdown trigger="click" :hide-on-click="false" v-if="showColumnsType == 'checkbox'">
            <button class="toolbar-btn">
              <el-icon><Operation /></el-icon>
            </button>
            <template #dropdown>
            <el-dropdown-menu>
              <!-- 全选/反选 按钮 -->
              <el-dropdown-item>
                <el-checkbox :indeterminate="isIndeterminate" v-model="isChecked" @change="toggleCheckAll"> 列展示 </el-checkbox>
              </el-dropdown-item>
              <div class="check-line"></div>
              <template v-for="(item, key) in columns" :key="item.key">
                <el-dropdown-item>
                  <el-checkbox v-model="item.visible" @change="checkboxChange($event, key)" :label="item.label" />
                </el-dropdown-item>
              </template>
            </el-dropdown-menu>
          </template>
          </el-dropdown>
        </el-tooltip>
        <!-- 视图模式切换 -->
        <el-tooltip class="item" effect="dark" :content="currentViewMode === 'list' ? '卡片视图' : '列表视图'" placement="top" v-if="showViewMode">
          <button class="toolbar-btn" :class="{ 'is-active': currentViewMode === 'card' }" @click="toggleViewMode()">
            <el-icon><component :is="currentViewMode === 'list' ? Grid : List" /></el-icon>
          </button>
        </el-tooltip>
      </div>
    </el-row>
    <el-dialog :title="title" v-model="open" append-to-body>
      <el-transfer
        :titles="['显示', '隐藏']"
        v-model="value"
        :data="transferData"
        @change="dataChange"
      ></el-transfer>
    </el-dialog>
  </div>
</template>

<script setup>
import { Grid, List, Filter, Refresh, Operation } from '@element-plus/icons-vue'

const props = defineProps({
  /* 是否显示检索条件 */
  showSearch: {
    type: Boolean,
    default: true
  },
  /* 显隐列信息（数组格式、对象格式） */
  columns: {
    type: [Array, Object],
    default: () => ({})
  },
  /* 是否显示检索图标 */
  search: {
    type: Boolean,
    default: true
  },
  /* 显隐列类型（transfer穿梭框、checkbox复选框） */
  showColumnsType: {
    type: String,
    default: "checkbox"
  },
  /* 右外边距 */
  gutter: {
    type: Number,
    default: 10
  },
  /* 是否显示视图模式切换 */
  showViewMode: {
    type: Boolean,
    default: false
  },
  /* 视图模式 */
  viewMode: {
    type: String,
    default: 'list'
  }
})

const emits = defineEmits(['update:showSearch', 'queryTable', 'update:viewMode'])

// 当前视图模式
const currentViewMode = ref(props.viewMode)

// 监听外部 viewMode 变化
watch(() => props.viewMode, (newVal) => {
  currentViewMode.value = newVal
})

// 视图模式切换（List <-> Card）
function toggleViewMode() {
  currentViewMode.value = currentViewMode.value === 'list' ? 'card' : 'list'
  emits('update:viewMode', currentViewMode.value)
}

// 显隐数据
const value = ref([])
// 弹出层标题
const title = ref("显示/隐藏")
// 是否显示弹出层
const open = ref(false)

const style = computed(() => {
  const ret = {}
  if (props.gutter) {
    ret.marginRight = `${props.gutter / 2}px`
  }
  return ret
})

// 是否全选/半选 状态
const isChecked = computed({
  get: () => Array.isArray(props.columns) ? props.columns.every(col => col.visible) : Object.values(props.columns).every((col) => col.visible),
  set: () => {}
})
const isIndeterminate = computed(() => Array.isArray(props.columns) ? props.columns.some((col) => col.visible) && !isChecked.value : Object.values(props.columns).some((col) => col.visible) && !isChecked.value)
const transferData = computed(() => Array.isArray(props.columns) ? props.columns.map((item, index) => ({ key: index, label: item.label })) : Object.keys(props.columns).map((key, index) => ({ key: index, label: props.columns[key].label })))

// 搜索
function toggleSearch() {
  emits("update:showSearch", !props.showSearch)
}

// 刷新
function refresh() {
  emits("queryTable")
}

// 右侧列表元素变化
function dataChange(data) {
  if (Array.isArray(props.columns)) {
    for (let item in props.columns) {
      const key = props.columns[item].key
      props.columns[item].visible = !data.includes(key)
    }
  } else {
    Object.keys(props.columns).forEach((key, index) => {
      props.columns[key].visible = !data.includes(index)
    })
  }
}

// 打开显隐列dialog
function showColumn() {
  open.value = true
}

if (props.showColumnsType == "transfer") {
  // transfer穿梭显隐列初始默认隐藏列
  if (Array.isArray(props.columns)) {
    for (let item in props.columns) {
      if (props.columns[item].visible === false) {
        value.value.push(parseInt(item))
      }
    }
  } else {
    Object.keys(props.columns).forEach((key, index) => {
      if (props.columns[key].visible === false) {
        value.value.push(index)
      }
    })
  }
}

// 单勾选
function checkboxChange(event, key) {
  if (Array.isArray(props.columns)) {
    props.columns.filter(item => item.key == key)[0].visible = event
  } else {
    props.columns[key].visible = event
  }
}

// 切换全选/反选
function toggleCheckAll() {
  const newValue = !isChecked.value
  if (Array.isArray(props.columns)) {
    props.columns.forEach((col) => (col.visible = newValue))
  } else {
    Object.values(props.columns).forEach((col) => (col.visible = newValue))
  }
}
</script>

<style lang='scss' scoped>
:deep(.el-transfer__button) {
  border-radius: 50%;
  display: block;
  margin-left: 0px;
}
:deep(.el-transfer__button:first-child) {
  margin-bottom: 10px;
}

// 工具栏按钮组（模拟 el-radio-group 风格）
.toolbar-btn-group {
  display: inline-flex;

  :deep(.toolbar-btn) {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    padding: 8px 12px;
    font-size: 14px;
    color: var(--el-text-color-regular);
    background: var(--el-fill-color-blank);
    border: 1px solid var(--el-border-color);
    cursor: pointer;
    transition: all 0.2s;
    user-select: none;

    &:hover {
      color: var(--el-color-primary);
    }

    &.is-active {
      color: var(--el-color-white);
      background-color: var(--el-color-primary);
      border-color: var(--el-color-primary);
    }
  }

  // 相邻按钮合并边框
  :deep(> *:not(:first-child) .toolbar-btn) {
    margin-left: -1px;
  }

  :deep(> *:first-child .toolbar-btn) {
    border-radius: 4px 0 0 4px;
  }

  :deep(> *:last-child .toolbar-btn) {
    border-radius: 0 4px 4px 0;
  }

  // 只有一个按钮时
  :deep(> *:only-child .toolbar-btn) {
    border-radius: 4px;
  }
}
</style>

<style lang="scss">
// 全局样式，覆盖 dropdown menu 的默认样式
.column-dropdown {
  padding: 0 !important;

  .el-dropdown-menu__item {
    padding: 0 !important;
    line-height: normal !important;
  }
}

</style>
