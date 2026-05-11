/**
 * CRUD 列表页逻辑复用
 */
import { ref, computed, onMounted, watch } from 'vue'
import { useMessage } from '@/composables'

export function useCrud(props, emit) {
  const message = useMessage()

  // 列表数据
  const dataList = ref([])
  const loading = ref(false)
  const total = ref(0)

  // 查询参数
  const queryParams = ref({
    pageNum: 1,
    pageSize: props.defaultPageSize || 10,
    orderByColumn: props.defaultSort?.prop || undefined,
    isAsc: props.defaultSort?.order === 'ascending' ? 'asc' : props.defaultSort?.order === 'descending' ? 'desc' : undefined
  })
  const dateRange = ref([])

  // 选择相关
  const selection = ref([])
  const ids = computed(() => selection.value.map(item => item[props.primaryKey]))
  const single = computed(() => selection.value.length === 1)
  const multiple = computed(() => selection.value.length > 0)

  // 搜索区域显示
  const showSearch = ref(true)

  // 表格引用
  const tableRef = ref(null)

  // 列显隐配置 - 数组格式，兼容 right-toolbar 组件
  const columnSettings = ref([])

  // ========== 表单相关状态 ==========
  // 是否使用内置表单
  const useBuiltInForm = computed(() => !!props.formConfig)

  // 表单弹窗状态
  const formDialogVisible = ref(false)
  const formMode = ref('add') // 'add' | 'edit'
  const formId = ref(null)

  // 判断是否有内置表单的API配置
  const hasFormApi = computed(() => {
    return props.api?.get || props.api?.add || props.api?.update
  })

  // 初始化列显隐配置
  const initColumnSettings = () => {
    columnSettings.value = props.tableColumns
      .filter(col => col.prop)
      .map((col, index) => ({
        key: index,
        label: col.label,
        prop: col.prop,
        visible: col.visible !== false
      }))
  }

  // 监听 tableColumns 变化，重新初始化列设置
  watch(() => props.tableColumns, () => {
    initColumnSettings()
  }, { immediate: true, deep: true })

  // 获取列表
  const getList = async () => {
    if (!props.api?.list) return

    loading.value = true
    try {
      const params = { ...queryParams.value }

      // 确保 params.params 对象存在
      params.params = params.params || {}

      // 处理日期范围 - 查找 daterange 类型的字段并转换为 beginTime/endTime
      props.searchConfig.forEach(item => {
        if (item.type === 'daterange' && item.prop) {
          const rangeValue = queryParams.value[item.prop]
          if (rangeValue && Array.isArray(rangeValue) && rangeValue.length === 2) {
            // 支持自定义参数名，默认使用 Time 后缀
            const propName = item.rangeName || 'Time'
            params.params['begin' + propName] = rangeValue[0]
            params.params['end' + propName] = rangeValue[1]
            delete params[item.prop]
          }
        }
      })

      const response = await props.api.list(params)
      let data = response.rows || response.data || []

      // 自定义数据转换
      if (props.dataTransform) {
        data = props.dataTransform(data, response)
      }

      dataList.value = data
      total.value = response.total || 0

      emit('load', { rows: dataList.value, total: total.value })
    } catch (error) {
      console.error('获取列表失败:', error)
    } finally {
      loading.value = false
    }
  }

  // 搜索
  const handleQuery = () => {
    queryParams.value.pageNum = 1
    getList()
  }

  // 重置
  const resetQuery = () => {
    // 重置查询参数中的搜索字段
    props.searchConfig.forEach(item => {
      if (item.prop) {
        queryParams.value[item.prop] = item.defaultValue ?? undefined
      }
    })
    queryParams.value.pageNum = 1
    emit('reset')
    getList()
  }

  // 选择变化
  const handleSelectionChange = (val) => {
    selection.value = val
    emit('selection-change', val)
  }

  // 新增
  const handleAdd = () => {
    // 如果配置了内置表单且有 add API，使用内置表单
    if (useBuiltInForm.value && hasFormApi.value) {
      openForm('add')
    }
    // 同时触发事件，允许外部监听
    emit('add')
  }

  // 编辑
  const handleEdit = (row) => {
    const data = row || selection.value[0]
    // 如果配置了内置表单且有 get/update API，使用内置表单
    if (useBuiltInForm.value && hasFormApi.value && data) {
      openForm('edit', data)
    }
    // 同时触发事件，允许外部监听
    emit('edit', data)
  }

  // 打开表单弹窗
  const openForm = (mode, row = null) => {
    formMode.value = mode
    formId.value = row ? row[props.primaryKey] : null
    formDialogVisible.value = true
  }

  // 关闭表单弹窗
  const closeForm = () => {
    formDialogVisible.value = false
    formId.value = null
  }

  // 表单提交成功回调
  const handleFormSuccess = (result) => {
    closeForm()
    getList()
    // 触发 form-success 事件，传递表单数据和模式
    emit('form-success', result)
  }

  // 删除
  const handleDelete = async (row) => {
    const deleteIds = row ? [row[props.primaryKey]] : ids.value
    if (deleteIds.length === 0) {
      message.warning('请选择要删除的数据')
      return
    }

    // 如果有 del API，自动处理；否则由外部处理
    if (props.api?.del) {
      try {
        await message.confirm(`是否确认删除编号为"${deleteIds.join(',')}"的数据项？`)
        await props.api.del(deleteIds)
        message.success('删除成功')
        getList()
        emit('delete', deleteIds)
      } catch (e) {
        // 取消确认
      }
    } else {
      emit('delete', deleteIds, row)
    }
  }

  // 导出 - 只触发事件，由外部处理
  const handleExport = () => {
    emit('export')
  }

  // 排序变化
  const handleSortChange = (sort) => {
    if (sort.prop) {
      queryParams.value.orderByColumn = sort.prop
      queryParams.value.isAsc = sort.order === 'ascending' ? 'asc' : 'desc'
    } else {
      queryParams.value.orderByColumn = undefined
      queryParams.value.isAsc = undefined
    }
    getList()
    emit('sort-change', sort)
  }

  // 刷新
  const refresh = () => {
    getList()
  }

  // 清空选择
  const clearSelection = () => {
    tableRef.value?.clearSelection()
    selection.value = []
  }

  // 获取选中行
  const getSelection = () => selection.value

  // 获取查询参数
  const getQueryParams = () => ({ ...queryParams.value })

  // 设置查询参数
  const setQueryParams = (params) => {
    Object.assign(queryParams.value, params)
  }

  // 判断按钮是否禁用
  const isButtonDisabled = (disabledType) => {
    switch (disabledType) {
      case 'single':
        return !single.value
      case 'multiple':
        return !multiple.value
      default:
        return false
    }
  }

  // 判断列是否显示
  const isColumnVisible = (col) => {
    // 如果 columnSettings 为空，使用 tableColumns 的默认配置
    if (columnSettings.value.length === 0) {
      return col.visible !== false
    }
    const setting = columnSettings.value.find(s => s.prop === col.prop)
    if (setting) {
      return setting.visible
    }
    return col.visible !== false
  }

  // 初始化
  onMounted(() => {
    // 确保列设置被初始化
    if (columnSettings.value.length === 0 && props.tableColumns.length > 0) {
      initColumnSettings()
    }
    // 初始化查询参数
    props.searchConfig.forEach(item => {
      if (item.prop && item.defaultValue !== undefined) {
        queryParams.value[item.prop] = item.defaultValue
      }
    })
    // 自动加载数据
    if (props.autoLoad !== false) {
      getList()
    }
  })

  return {
    // 数据
    dataList,
    loading,
    total,
    queryParams,
    dateRange,
    selection,
    ids,
    single,
    multiple,
    showSearch,
    tableRef,
    columnSettings,

    // 表单相关状态
    useBuiltInForm,
    formDialogVisible,
    formMode,
    formId,

    // 方法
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
    initColumnSettings,

    // 表单相关方法
    openForm,
    closeForm,
    handleFormSuccess
  }
}