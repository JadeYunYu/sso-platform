<template>
  <div class="app-container post-page">
    <el-row>
      <splitpanes class="default-theme" style="height: 100%;">
        <!--部门数据-->
        <pane size="16">
          <div class="dept-tree-container">
            <el-input v-model="deptName" placeholder="请输入部门名称" clearable prefix-icon="Search" class="dept-search" />
            <el-tree
              :data="deptOptions"
              :props="{ label: 'label', children: 'children' }"
              :expand-on-click-node="false"
              :filter-node-method="filterNode"
              ref="deptTreeRef"
              node-key="id"
              highlight-current
              default-expand-all
              @node-click="handleNodeClick"
            />
          </div>
        </pane>
        <!--岗位数据-->
        <pane size="84">
          <CrudPage
            ref="crudRef"
            :searchConfig="searchConfig"
            :tableColumns="tableColumns"
            :api="postApi"
            :buttons="buttons"
            :formConfig="formConfig"
            primaryKey="postId"
          />
        </pane>
      </splitpanes>
    </el-row>
  </div>
</template>

<script setup name="Post">
import CrudPage from '@/components/Basic/CrudPage/index.vue'
import { Splitpanes, Pane } from "splitpanes"
import "splitpanes/dist/splitpanes.css"
import { deptTreeSelect } from "@/api/system/user"
import {
  listPost,
  getPost,
  delPost,
  addPost,
  updatePost
} from "@/api/system/post"

// CrudPage 引用
const crudRef = ref()

// 部门相关
const deptName = ref("")
const deptOptions = ref(undefined)
const deptTreeRef = ref()

// 自定义查询参数（部门ID）
const customParams = ref({ deptId: undefined })

// API 对象
const postApi = {
  list: (params) => {
    const finalParams = { ...params, ...customParams.value }
    return listPost(finalParams)
  },
  get: getPost,
  add: addPost,
  update: updatePost,
  del: delPost
}

// 按钮配置
const buttons = {
  add: { show: true, permission: 'system:post:add' },
  edit: { show: true, permission: 'system:post:edit' },
  delete: { show: true, permission: 'system:post:remove' },
  export: { show: true, permission: 'system:post:export' }
}

// 搜索配置
const searchConfig = [
  { prop: 'postCode', label: '岗位编码', type: 'input', width: '200px' },
  { prop: 'postName', label: '岗位名称', type: 'input', width: '200px' },
  { prop: 'status', label: '状态', type: 'select', dict: 'sys_normal_disable', width: '200px' }
]

// 表格列配置
const tableColumns = [
  { prop: 'postId', label: '岗位编号', width: 100 },
  { prop: 'postCode', label: '岗位编码', width: 150 },
  { prop: 'postName', label: '岗位名称', minWidth: 150 },
  { prop: 'deptName', label: '归属部门', minWidth: 120 },
  { prop: 'postSort', label: '岗位排序', width: 100 },
  { prop: 'status', label: '状态', width: 80, dict: 'sys_normal_disable' },
  { prop: 'createTime', label: '创建时间', formatter: 'datetime', width: 180 }
]

// 表单配置
const formConfig = {
  title: '岗位',
  width: '500px',
  labelWidth: '80px',
  fields: [
    {
      prop: 'deptId',
      label: '归属部门',
      type: 'tree-select',
      required: true,
      placeholder: '请选择归属部门',
      options: deptOptions,
      treeProps: { value: 'id', label: 'label', children: 'children' },
      checkStrictly: true,
      clearable: true
    },
    {
      prop: 'postName',
      label: '岗位名称',
      type: 'input',
      required: true,
      placeholder: '请输入岗位名称'
    },
    {
      prop: 'postCode',
      label: '岗位编码',
      type: 'input',
      required: true,
      placeholder: '请输入编码名称'
    },
    {
      prop: 'postSort',
      label: '岗位顺序',
      type: 'number',
      required: true,
      defaultValue: 0,
      min: 0
    },
    {
      prop: 'status',
      label: '岗位状态',
      type: 'radio',
      dict: 'sys_normal_disable',
      defaultValue: '0'
    },
    {
      prop: 'remark',
      label: '备注',
      type: 'textarea',
      placeholder: '请输入内容',
      rows: 2
    }
  ]
}

/** 通过条件过滤节点  */
function filterNode(value, data) {
  if (!value) return true
  return data.label.indexOf(value) !== -1
}

/** 根据名称筛选部门树 */
watch(deptName, val => {
  deptTreeRef.value?.filter(val)
})

/** 查询部门下拉树结构 */
function getDeptTree() {
  deptTreeSelect().then(response => {
    deptOptions.value = response.data
  })
}

/** 节点单击事件 */
function handleNodeClick(data) {
  customParams.value.deptId = data.id
  crudRef.value.refresh()
}

onMounted(() => {
  getDeptTree()
})
</script>

<style scoped>
.post-page {
  display: flex;
  flex-direction: column;
}

.dept-tree-container {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: #fff;
  padding: 10px;
  border-radius: 4px;
}

.dept-search {
  margin-bottom: 15px;
  flex-shrink: 0;
}

.dept-tree-container :deep(.el-tree) {
  flex: 1;
  overflow: auto;
}

:deep(.splitpanes.default-theme .splitpanes__pane) {
  background-color: transparent;
  overflow: auto;
}
</style>