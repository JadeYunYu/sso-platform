<template>
  <div class="app-container">
    <CrudPage
      ref="crudRef"
      :searchConfig="searchConfig"
      :tableColumns="tableColumns"
      :operationProps="operationProps"
      :api="deptApi"
      :buttons="buttons"
      :showSelection="false"
      :showPagination="false"
      :tableProps="tableProps"
      :tableKey="tableKey"
      :dataTransform="transformTreeData"
      primaryKey="deptId"
      @add="handleAdd"
    >
      <!-- 工具栏按钮 -->
      <template #toolbar-left>
        <el-button
          type="primary"
          plain
          icon="Plus"
          @click="handleAdd()"
          v-hasPermi="['system:dept:add']"
        >新增</el-button>
        <el-button
          type="info"
          plain
          icon="Sort"
          @click="toggleExpandAll"
        >展开/折叠</el-button>
      </template>

      <!-- 自定义操作列 -->
      <template #operation="{ row }">
        <el-button link type="primary" icon="Edit" @click="handleUpdate(row)" v-hasPermi="['system:dept:edit']">修改</el-button>
        <el-button link type="primary" icon="Plus" @click="handleAdd(row)" v-hasPermi="['system:dept:add']">新增</el-button>
        <el-button v-if="row.parentId != 0" link type="primary" icon="Delete" @click="handleDelete(row)" v-hasPermi="['system:dept:remove']">删除</el-button>
      </template>
    </CrudPage>

    <!-- 添加或修改部门对话框 -->
    <el-dialog :title="title" v-model="open" width="600px" append-to-body>
      <el-form ref="deptRef" :model="form" :rules="rules" label-width="80px">
        <el-row>
          <el-col :span="24" v-if="form.parentId !== 0">
            <el-form-item label="上级部门" prop="parentId">
              <el-tree-select
                v-model="form.parentId"
                :data="deptOptions"
                :props="{ value: 'deptId', label: 'deptName', children: 'children' }"
                value-key="deptId"
                placeholder="选择上级部门"
                check-strictly
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="部门名称" prop="deptName">
              <el-input v-model="form.deptName" placeholder="请输入部门名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="显示排序" prop="orderNum">
              <el-input-number v-model="form.orderNum" controls-position="right" :min="0" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="负责人" prop="leader">
              <el-input v-model="form.leader" placeholder="请输入负责人" maxlength="20" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="联系电话" prop="phone">
              <el-input v-model="form.phone" placeholder="请输入联系电话" maxlength="11" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="form.email" placeholder="请输入邮箱" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="部门状态">
              <el-radio-group v-model="form.status">
                <el-radio
                  v-for="dict in sys_normal_disable"
                  :key="dict.value"
                  :value="dict.value"
                >{{ dict.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="Dept">
import CrudPage from '@/components/Basic/CrudPage/index.vue'
import { listDept, getDept, delDept, addDept, updateDept, listDeptExcludeChild } from "@/api/system/dept"
import { useDict, useMessage } from '@/composables'
import { handleTree } from '@/utils/common'

const { sys_normal_disable } = useDict('sys_normal_disable')
const message = useMessage()

// CrudPage 引用
const crudRef = ref()

// 表单引用
const deptRef = ref(null)

// 弹窗相关
const open = ref(false)
const title = ref("")
const form = ref({})
const deptOptions = ref([])

// 展开/折叠
const isExpandAll = ref(true)
const tableKey = ref(0)

const rules = {
  parentId: [{ required: true, message: "上级部门不能为空", trigger: "blur" }],
  deptName: [{ required: true, message: "部门名称不能为空", trigger: "blur" }],
  orderNum: [{ required: true, message: "显示排序不能为空", trigger: "blur" }],
  email: [{ type: "email", message: "请输入正确的邮箱地址", trigger: ["blur", "change"] }],
  phone: [{ pattern: /^1[3|4|5|6|7|8|9][0-9]\d{8}$/, message: "请输入正确的手机号码", trigger: "blur" }]
}

// API 对象
const deptApi = {
  list: listDept
}

// 按钮配置 - 隐藏默认按钮
const buttons = {
  add: { show: false },
  edit: { show: false },
  delete: { show: false },
  export: { show: false }
}

// 搜索配置
const searchConfig = [
  { prop: 'deptName', label: '部门名称', type: 'input' },
  { prop: 'status', label: '状态', type: 'select', dict: 'sys_normal_disable' }
]

const operationProps = {
  width: "200px"
}

// 表格列配置
const tableColumns = [
  { prop: 'deptName', label: '部门名称', align: 'left' },
  { prop: 'orderNum', label: '排序' },
  { prop: 'status', label: '状态', dict: 'sys_normal_disable' },
  { prop: 'createTime', label: '创建时间', formatter: 'datetime' }
]

// 表格属性 - 树形表格配置
const tableProps = computed(() => ({
  rowKey: 'deptId',
  treeProps: { children: 'children', hasChildren: 'hasChildren' },
  defaultExpandAll: isExpandAll.value
}))

// 数据转换 - 构建树形结构
function transformTreeData(data) {
  return handleTree(data, "deptId")
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 表单重置 */
function reset() {
  form.value = {
    deptId: undefined,
    parentId: undefined,
    deptName: undefined,
    orderNum: 0,
    leader: undefined,
    phone: undefined,
    email: undefined,
    status: "0"
  }
}

/** 展开/折叠操作 */
function toggleExpandAll() {
  isExpandAll.value = !isExpandAll.value
  tableKey.value++
}

/** 新增按钮操作 */
function handleAdd(row) {
  reset()
  listDept().then(response => {
    deptOptions.value = handleTree(response.data, "deptId")
  })
  if (row != undefined) {
    form.value.parentId = row.deptId
  }
  open.value = true
  title.value = "添加部门"
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  listDeptExcludeChild(row.deptId).then(response => {
    deptOptions.value = handleTree(response.data, "deptId")
  })
  getDept(row.deptId).then(response => {
    form.value = response.data
    open.value = true
    title.value = "修改部门"
  })
}

/** 提交按钮 */
function submitForm() {
  deptRef.value.validate(valid => {
    if (valid) {
      if (form.value.deptId != undefined) {
        updateDept(form.value).then(response => {
          message.success("修改成功")
          open.value = false
          crudRef.value.refresh()
        })
      } else {
        addDept(form.value).then(response => {
          message.success("新增成功")
          open.value = false
          crudRef.value.refresh()
        })
      }
    }
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  message.confirm('是否确认删除名称为"' + row.deptName + '"的数据项?').then(function() {
    return delDept(row.deptId)
  }).then(() => {
    crudRef.value.refresh()
    message.success("删除成功")
  }).catch(() => {})
}
</script>