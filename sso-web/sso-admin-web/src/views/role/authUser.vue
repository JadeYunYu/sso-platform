<template>
  <div class="app-container">
    <CrudPage
      ref="crudRef"
      :searchConfig="searchConfig"
      :tableColumns="tableColumns"
      :api="userApi"
      :buttons="{ add: { show: false }, edit: { show: false }, delete: { show: false }, export: { show: false } }"
      primaryKey="userId"
      :operationProps="{ width: 150 }"
      :autoLoad="true"
      @load="handleLoad"
      @selection-change="handleSelectionChange"
    >
      <!-- 工具栏扩展按钮 -->
      <template #toolbar-left>
        <el-button
          type="primary"
          plain
          icon="Plus"
          @click="openSelectUser"
          v-hasPermi="['system:role:add']"
        >添加用户</el-button>
        <el-button
          type="danger"
          plain
          icon="CircleClose"
          :disabled="multiple"
          @click="cancelAuthUserAll"
          v-hasPermi="['system:role:remove']"
        >批量取消授权</el-button>
        <el-button
          type="warning"
          plain
          icon="Close"
          @click="handleClose"
        >关闭</el-button>
      </template>

      <!-- 操作列 -->
      <template #operation="{ row }">
        <el-button
          link
          type="primary"
          icon="CircleClose"
          @click="cancelAuthUser(row)"
          v-hasPermi="['system:role:remove']"
        >取消授权</el-button>
      </template>
    </CrudPage>

    <!-- 选择用户弹窗 -->
    <select-user ref="selectRef" :roleId="roleId" @ok="handleQuery" />
  </div>
</template>

<script setup name="AuthUser">
import CrudPage from '@/components/Basic/CrudPage/index.vue'
import selectUser from "./selectUser"
import { allocatedUserList, authUserCancel, authUserCancelAll } from "@/api/system/role"
import { useMessage, useTab } from '@/composables'

const route = useRoute()
const message = useMessage()
const tab = useTab()

// CrudPage 引用
const crudRef = ref()

// 选择用户弹窗引用
const selectRef = ref()

// 角色ID
const roleId = route.params.roleId

// 多选禁用状态
const multiple = ref(true)

// 选中的用户ID列表
const userIds = ref([])

// API 对象
const userApi = {
  list: (params) => allocatedUserList({ ...params, roleId })
}

// 搜索配置
const searchConfig = [
  { prop: 'userName', label: '用户名称', type: 'input', width: '240px' },
  { prop: 'phonenumber', label: '手机号码', type: 'input', width: '240px' }
]

// 表格列配置
const tableColumns = [
  { prop: 'userName', label: '用户名称', showOverflowTooltip: true },
  { prop: 'nickName', label: '用户昵称', showOverflowTooltip: true },
  { prop: 'email', label: '邮箱', showOverflowTooltip: true },
  { prop: 'phonenumber', label: '手机', showOverflowTooltip: true },
  { prop: 'status', label: '状态', dict: 'sys_normal_disable' },
  { prop: 'createTime', label: '创建时间', width: 180, formatter: 'datetime' }
]

/** 返回按钮 */
function handleClose() {
  const obj = { path: "/role" }
  tab.closeOpenPage(obj)
}

/** 数据加载完成 */
function handleLoad() {
  // 数据加载完成后的处理
}

/** 多选框选中数据 */
function handleSelectionChange(selection) {
  userIds.value = selection.map(item => item.userId)
  multiple.value = !selection.length
}

/** 搜索按钮操作 */
function handleQuery() {
  crudRef.value.refresh()
}

/** 打开授权用户表弹窗 */
function openSelectUser() {
  selectRef.value.show()
}

/** 取消授权按钮操作 */
function cancelAuthUser(row) {
  message.confirm('确认要取消该用户"' + row.userName + '"角色吗？').then(function () {
    return authUserCancel({ userId: row.userId, roleId })
  }).then(() => {
    crudRef.value.refresh()
    message.success("取消授权成功")
  }).catch(() => {})
}

/** 批量取消授权按钮操作 */
function cancelAuthUserAll() {
  const uIds = userIds.value.join(",")
  message.confirm("是否取消选中用户授权数据项?").then(function () {
    return authUserCancelAll({ roleId, userIds: uIds })
  }).then(() => {
    crudRef.value.refresh()
    message.success("取消授权成功")
  }).catch(() => {})
}
</script>