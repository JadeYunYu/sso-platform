<template>
  <!-- 授权用户 -->
  <el-dialog title="选择用户" v-model="visible" width="800px" top="5vh" append-to-body>
    <CrudPage
      ref="crudRef"
      :searchConfig="searchConfig"
      :tableColumns="tableColumns"
      :api="userApi"
      :buttons="{ add: { show: false }, edit: { show: false }, delete: { show: false }, export: { show: false } }"
      primaryKey="userId"
      :showOperation="false"
      :autoLoad="false"
      @load="handleLoad"
      @selection-change="handleSelectionChange"
      @row-click="clickRow"
    />

    <template #footer>
      <div class="dialog-footer">
        <el-button type="primary" @click="handleSelectUser">确 定</el-button>
        <el-button @click="visible = false">取 消</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup name="SelectUser">
import CrudPage from '@/components/Basic/CrudPage/index.vue'
import { unallocatedUserList, authUserSelectAll } from "@/api/system/role"
import { useDict, useMessage } from '@/composables'

const props = defineProps({
  roleId: {
    type: [Number, String]
  }
})

const { sys_normal_disable } = useDict('sys_normal_disable')
const message = useMessage()

const crudRef = ref()
const userIds = ref([])
const visible = ref(false)

// API 对象
const userApi = {
  list: (params) => unallocatedUserList({ ...params, roleId: props.roleId })
}

// 搜索配置
const searchConfig = [
  { prop: 'userName', label: '用户名称', type: 'input', width: '200px' },
  { prop: 'phonenumber', label: '手机号码', type: 'input', width: '200px' }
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

// 显示弹框
function show() {
  visible.value = true
  nextTick(() => {
    crudRef.value?.getList()
  })
}

// 选择行
function clickRow(row) {
  crudRef.value?.getTableRef()?.toggleRowSelection(row)
}

// 多选框选中数据
function handleSelectionChange(selection) {
  userIds.value = selection.map(item => item.userId)
}

// 数据加载完成
function handleLoad() {
  // 加载完成后的处理
}

const emit = defineEmits(["ok"])

// 选择授权用户操作
function handleSelectUser() {
  const uIds = userIds.value.join(",")
  if (!uIds) {
    message.error("请选择要分配的用户")
    return
  }
  authUserSelectAll({ roleId: props.roleId, userIds: uIds }).then(res => {
    message.success(res.msg)
    visible.value = false
    emit("ok")
  })
}

defineExpose({
  show
})
</script>