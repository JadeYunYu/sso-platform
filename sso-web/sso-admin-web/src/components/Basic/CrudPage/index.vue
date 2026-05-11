<template>
  <div class="crud-page">
    <!-- 搜索区域 -->
    <div v-if="showSearchArea" class="crud-search" v-show="showSearch">
      <el-form
        ref="queryFormRef"
        :model="queryParams"
        :inline="true"
        :label-width="searchLabelWidth"
      >
        <!-- 搜索前置插槽 -->
        <slot name="search-before" />

        <!-- 动态搜索表单项 -->
        <template v-for="item in searchConfig" :key="item.prop">
          <SearchFormItem
            v-if="item.visible !== false"
            :config="item"
            v-model="queryParams[item.prop]"
            :options="getSearchOptions(item)"
            @enter="handleQuery"
            @change="handleSearchChange"
          />
        </template>

        <!-- 搜索后置插槽 -->
        <slot name="search-after" />

        <!-- 搜索按钮 -->
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
          <slot name="search-extra" />
        </el-form-item>
      </el-form>
    </div>

    <!-- 内容区域 -->
    <div class="crud-content">
      <!-- 工具栏 -->
      <div class="crud-toolbar mb8">
        <!-- 左侧按钮组 -->
        <div class="toolbar-left">
          <el-button
            v-for="(btn, key) in visibleButtons"
            :key="key"
            :type="btn.type || 'primary'"
            plain
            :icon="btn.icon"
            :disabled="isButtonDisabled(btn.disabled)"
            @click="handleButtonClick(key)"
            v-hasPermi="btn.permission ? [btn.permission] : undefined"
          >
            {{ btn.text || defaultButtonTexts[key] }}
          </el-button>

          <!-- 工具栏左侧插槽 -->
          <slot name="toolbar-left" />
        </div>

        <!-- 右侧工具栏 -->
        <right-toolbar
          v-model:showSearch="showSearch"
          :columns="columnSettings"
          :showViewMode="showViewMode"
          v-model:viewMode="viewMode"
          @queryTable="getList"
        />

        <!-- 工具栏右侧插槽 -->
        <slot name="toolbar-right" />
      </div>

      <!-- 表格前置插槽 -->
      <slot name="table-before" />

      <!-- 数据表格 -->
      <el-table
        v-show="viewMode === 'list'"
        ref="tableRef"
        v-loading="loading"
        :data="dataList"
        :key="tableKey"
        v-bind="mergedTableProps"
        @selection-change="handleSelectionChange"
        @row-click="(row) => $emit('row-click', row)"
        @row-dblclick="(row) => $emit('row-dblclick', row)"
        @sort-change="handleSortChange"
      >
        <!-- 选择列 -->
        <el-table-column
          v-if="showSelection"
          type="selection"
          width="55"
          align="center"
          :selectable="selectable"
        />

        <!-- 动态列 -->
        <template v-for="col in tableColumns" :key="col.prop">
          <el-table-column
            v-if="isColumnVisible(col)"
            :prop="col.prop"
            :label="col.label"
            :width="col.width"
            :min-width="col.minWidth"
            :align="col.align || 'center'"
            :fixed="col.fixed"
            :sortable="col.sortable"
            :show-overflow-tooltip="col.showOverflowTooltip !== false"
          >
            <template #default="scope">
              <!-- 自定义插槽 -->
              <template v-if="col.slot">
                <slot :name="`column-${col.slot}`" :row="scope.row" :$index="scope.$index" />
              </template>

              <!-- 字典翻译 -->
              <template v-else-if="col.dict">
                <dict-tag :options="getDictOptions(col.dict)" :value="scope.row[col.prop]" />
              </template>

              <!-- 日期格式化 -->
              <template v-else-if="col.formatter === 'date'">
                {{ parseTime(scope.row[col.prop], '{y}-{m}-{d}') }}
              </template>

              <!-- 日期时间格式化 -->
              <template v-else-if="col.formatter === 'datetime'">
                {{ parseTime(scope.row[col.prop]) }}
              </template>

              <!-- 金额格式化 -->
              <template v-else-if="col.formatter === 'money'">
                {{ formatMoney(scope.row[col.prop]) }}
              </template>

              <!-- 百分比格式化 -->
              <template v-else-if="col.formatter === 'percent'">
                {{ scope.row[col.prop] ? `${scope.row[col.prop]}%` : '' }}
              </template>

              <!-- 默认显示 -->
              <template v-else>
                {{ scope.row[col.prop] }}
              </template>
            </template>
          </el-table-column>
        </template>

        <!-- 操作列 -->
        <el-table-column
          v-if="showOperation"
          label="操作"
          :width="mergedOperationProps.width"
          v-bind="mergedOperationProps"
        >
          <template #default="scope">
            <!-- 操作列前置插槽 -->
            <slot name="operation-before" :row="scope.row" />

            <!-- 自定义操作列 -->
            <template v-if="$slots.operation">
              <slot name="operation" :row="scope.row" />
            </template>

            <!-- 默认操作按钮 -->
            <template v-else>
              <el-button
                v-if="buttons.edit?.show !== false"
                link
                type="primary"
                icon="Edit"
                @click="handleEdit(scope.row)"
                v-hasPermi="buttons.edit?.permission ? [buttons.edit.permission] : undefined"
              >
                修改
              </el-button>
              <el-button
                v-if="buttons.delete?.show !== false"
                link
                type="primary"
                icon="Delete"
                @click="handleDelete(scope.row)"
                v-hasPermi="buttons.delete?.permission ? [buttons.delete.permission] : undefined"
              >
                删除
              </el-button>
            </template>

            <!-- 操作列后置插槽 -->
            <slot name="operation-after" :row="scope.row" />
          </template>
        </el-table-column>
      </el-table>

      <!-- 卡片模式 -->
      <div v-show="viewMode === 'card'" v-loading="loading" class="card-container">
        <slot name="card" :dataList="dataList" :selectedIds="ids" :toggleSelect="toggleCardSelect" />
      </div>

      <!-- 表格后置插槽 -->
      <slot name="table-after" />

      <!-- 分页 -->
      <pagination
        v-if="showPagination"
        v-show="total > 0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
      />
    </div>

    <!-- 内置表单弹窗 -->
    <FormDialog
      v-if="useBuiltInForm && hasFormApi"
      v-model="formDialogVisible"
      :formConfig="formConfig"
      :mode="formMode"
      :id="formId"
      :getApi="api.get"
      :addApi="api.add"
      :updateApi="api.update"
      @success="handleFormSuccess"
    >
      <!-- 传递自定义插槽到表单 -->
      <template v-for="(_, slotName) in $slots" #[slotName]="slotProps" :key="slotName">
        <slot :name="slotName" v-bind="slotProps" />
      </template>
    </FormDialog>

    <!-- 默认插槽：用于放置自定义弹窗等内容 -->
    <slot />
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useDict } from '@/composables'
import { useCrud } from './composables/useCrud'
import SearchFormItem from './components/SearchFormItem.vue'
import FormDialog from './components/FormDialog.vue'
import RightToolbar from '@/components/Basic/RightToolbar/index.vue'
import Pagination from '@/components/Basic/Pagination/index.vue'
import DictTag from '@/components/Basic/DictTag/index.vue'

const props = defineProps({
  // 搜索配置
  searchConfig: {
    type: Array,
    default: () => []
  },
  // 表格列配置
  tableColumns: {
    type: Array,
    default: () => []
  },
  // API
  api: {
    type: Object,
    required: true
  },
  // 主键字段
  primaryKey: {
    type: String,
    default: 'id'
  },
  // 按钮配置
  buttons: {
    type: Object,
    default: () => ({})
  },
  // 功能开关
  showSelection: {
    type: Boolean,
    default: true
  },
  // 选择列的可选判断函数
  selectable: {
    type: Function,
    default: null
  },
  showOperation: {
    type: Boolean,
    default: true
  },
  showSearchArea: {
    type: Boolean,
    default: true
  },
  showPagination: {
    type: Boolean,
    default: true
  },
  // 搜索表单标签宽度
  searchLabelWidth: {
    type: String,
    default: '68px'
  },
  // 表格属性配置（支持 el-table 所有属性，如 row-key, tree-props, default-expand-all 等）
  tableProps: {
    type: Object,
    default: () => ({})
  },
  // 操作列属性配置
  operationProps: {
    type: Object,
    default: () => ({})
  },
  // 是否自动加载
  autoLoad: {
    type: Boolean,
    default: true
  },
  // 数据转换函数（可用于树形数据转换等）
  dataTransform: {
    type: Function,
    default: null
  },
  // 表格 key，用于强制重新渲染（如树形表格展开/折叠）
  tableKey: {
    type: [String, Number],
    default: 0
  },
  // 是否显示视图模式切换
  showViewMode: {
    type: Boolean,
    default: false
  },
  // 默认视图模式
  defaultViewMode: {
    type: String,
    default: 'list'
  },
  // 默认每页条数
  defaultPageSize: {
    type: Number,
    default: 10
  },
  // 默认排序
  defaultSort: {
    type: Object,
    default: null
  },
  // ========== 表单配置 ==========
  // 表单配置（配置后启用内置表单）
  formConfig: {
    type: Object,
    default: null
  }
})

const emit = defineEmits([
  'add',
  'edit',
  'delete',
  'export',
  'load',
  'selection-change',
  'row-click',
  'row-dblclick',
  'sort-change',
  'update:viewMode',
  'reset',
  'form-success'  // 内置表单提交成功事件
])

// 视图模式
// 默认按钮文字
const defaultButtonTexts = {
  add: '新增',
  edit: '修改',
  delete: '删除',
  export: '导出'
}

// 默认按钮配置
const defaultButtons = {
  add: { show: true, type: 'primary', icon: 'Plus' },
  edit: { show: true, type: 'success', icon: 'Edit', disabled: 'single' },
  delete: { show: true, type: 'danger', icon: 'Delete', disabled: 'multiple' },
  export: { show: false, type: 'warning', icon: 'Download' }
}

// 合并按钮配置
const mergedButtons = computed(() => {
  const result = {}
  Object.keys(defaultButtons).forEach(key => {
    result[key] = {
      ...defaultButtons[key],
      ...(props.buttons[key] || {})
    }
  })
  return result
})

// 可见按钮
const visibleButtons = computed(() => {
  const result = {}
  Object.entries(mergedButtons.value).forEach(([key, btn]) => {
    if (btn.show !== false) {
      result[key] = btn
    }
  })
  return result
})

// 默认表格属性
const defaultTableProps = {
  border: true,
  stripe: false,
  size: 'default'
}

// 合并表格属性
const mergedTableProps = computed(() => {
  return {
    ...defaultTableProps,
    ...props.tableProps
  }
})

// 默认操作列属性
const defaultOperationProps = {
  width: 150,
  align: 'center',
  fixed: 'right',
  className: 'small-padding fixed-width'
}

// 合并操作列属性
const mergedOperationProps = computed(() => {
  return {
    ...defaultOperationProps,
    ...props.operationProps
  }
})

// 使用 useCrud hook
const {
  dataList,
  loading,
  total,
  queryParams,
  showSearch,
  tableRef,
  columnSettings,
  ids,
  selection,
  getList,
  handleQuery,
  resetQuery,
  handleSelectionChange,
  handleAdd,
  handleEdit,
  handleDelete,
  handleExport,
  handleSortChange,
  refresh,
  clearSelection,
  getSelection,
  getQueryParams,
  setQueryParams,
  isButtonDisabled,
  isColumnVisible,
  // 表单相关
  useBuiltInForm,
  formDialogVisible,
  formMode,
  formId,
  openForm,
  closeForm,
  handleFormSuccess
} = useCrud(props, emit)

// 判断是否有内置表单所需的API
const hasFormApi = computed(() => {
  return props.api?.get || props.api?.add || props.api?.update
})

// 视图模式
const viewMode = ref(props.defaultViewMode)

// 卡片选择切换
const toggleCardSelect = (id) => {
  const item = dataList.value.find(d => d[props.primaryKey] === id)
  if (!item) return

  const index = selection.value.findIndex(s => s[props.primaryKey] === id)
  if (index > -1) {
    selection.value.splice(index, 1)
  } else {
    selection.value.push(item)
  }

  // 同步到表格选择
  if (tableRef.value) {
    tableRef.value.clearSelection()
    selection.value.forEach(row => {
      tableRef.value.toggleRowSelection(row, true)
    })
  }
}

// 监听 viewMode 变化
watch(viewMode, (newVal) => {
  emit('update:viewMode', newVal)
  // 视图模式变化时刷新数据
  getList()
})

// 字典缓存
const dictCache = ref({})

// 获取字典选项
const getDictOptions = (dictType) => {
  if (!dictType) return []
  if (!dictCache.value[dictType]) {
    const dicts = useDict(dictType)
    dictCache.value[dictType] = dicts[dictType] || []
  }
  return dictCache.value[dictType]
}

// 获取搜索选项
const getSearchOptions = (config) => {
  if (config.options) {
    return typeof config.options === 'function' ? config.options() : config.options
  }
  if (config.dict) {
    return getDictOptions(config.dict)
  }
  return []
}

// 搜索字段变化触发搜索
const handleSearchChange = () => {
  handleQuery()
}

// 按钮点击处理
const handleButtonClick = (key) => {
  switch (key) {
    case 'add':
      handleAdd()
      break
    case 'edit':
      handleEdit()
      break
    case 'delete':
      handleDelete()
      break
    case 'export':
      handleExport()
      break
  }
}

// 金额格式化
const formatMoney = (value) => {
  if (value === null || value === undefined) return ''
  return Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

// 解析时间
const parseTime = (time, pattern) => {
  if (!time) return ''
  const format = pattern || '{y}-{m}-{d} {h}:{i}:{s}'
  let date
  if (typeof time === 'object') {
    date = time
  } else {
    if (typeof time === 'string') {
      if (/^[0-9]+$/.test(time)) {
        time = parseInt(time)
      } else {
        time = time.replace(/-/g, '/').replace('T', ' ').replace(/\.\d{3}/g, '')
      }
    }
    if (typeof time === 'number' && time.toString().length === 10) {
      time = time * 1000
    }
    date = new Date(time)
  }
  const formatObj = {
    y: date.getFullYear(),
    m: date.getMonth() + 1,
    d: date.getDate(),
    h: date.getHours(),
    i: date.getMinutes(),
    s: date.getSeconds()
  }
  const timeStr = format.replace(/{([ymdhis])+}/g, (result, key) => {
    const value = formatObj[key]
    return value < 10 ? '0' + value : value
  })
  return timeStr
}

// 暴露方法
defineExpose({
  refresh,
  clearSelection,
  getSelection,
  getQueryParams,
  setQueryParams,
  getList,
  getTableRef: () => tableRef.value,
  viewMode,
  ids,
  toggleCardSelect,
  // 表单相关方法
  openForm,
  closeForm,
  // 删除方法
  handleDelete
})
</script>

<style scoped>
.crud-page {
  padding: 0;
}

.mb8 {
  margin-bottom: 8px;
}

.crud-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.card-container {
  min-height: 200px;
}
</style>