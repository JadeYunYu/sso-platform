<template>
  <div class="app-container">
    <CrudPage
      ref="crudRef"
      :searchConfig="searchConfig"
      :tableColumns="tableColumns"
      :api="roleApi"
      :buttons="buttons"
      primaryKey="roleId"
      :operationProps="{ width: 200 }"
      @add="handleAdd"
      @edit="handleUpdate"
      @delete="handleDelete"
      @export="handleExport"
    >
      <!-- 状态列插槽 -->
      <template #column-status="{ row }">
        <el-switch
          v-model="row.status"
          active-value="0"
          inactive-value="1"
          @change="handleStatusChange(row)"
        ></el-switch>
      </template>

      <!-- 自定义操作列 -->
      <template #operation="{ row }">
        <el-tooltip content="修改" placement="top" v-if="row.roleId !== 1">
          <el-button link type="primary" icon="Edit" @click="handleUpdate(row)" v-hasPermi="['system:role:edit']"></el-button>
        </el-tooltip>
        <el-tooltip content="删除" placement="top" v-if="row.roleId !== 1">
          <el-button link type="primary" icon="Delete" @click="handleDelete(row)" v-hasPermi="['system:role:remove']"></el-button>
        </el-tooltip>
        <el-tooltip content="分配用户" placement="top" v-if="row.roleId !== 1">
          <el-button link type="primary" icon="User" @click="handleAuthUser(row)" v-hasPermi="['system:role:edit']"></el-button>
        </el-tooltip>
        <el-tooltip content="应用授权" placement="top" v-if="row.roleId !== 1">
          <el-button link type="primary" icon="Grid" @click="handleAuthApp(row)" v-hasPermi="['system:role:edit']"></el-button>
        </el-tooltip>
      </template>
    </CrudPage>

    <!-- 添加或修改角色配置对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="roleRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="form.roleName" placeholder="请输入角色名称" />
        </el-form-item>
        <el-form-item prop="roleKey">
          <template #label>
            <span>
              <el-tooltip content="控制器中定义的权限字符，如：@PreAuthorize(`@ss.hasRole('admin')`)" placement="top">
                <el-icon><question-filled /></el-icon>
              </el-tooltip>
              权限字符
            </span>
          </template>
          <el-input v-model="form.roleKey" placeholder="请输入权限字符" />
        </el-form-item>
        <el-form-item label="角色顺序" prop="roleSort">
          <el-input-number v-model="form.roleSort" controls-position="right" :min="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio
              v-for="dict in sys_normal_disable"
              :key="dict.value"
              :value="dict.value"
            >{{ dict.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入内容"></el-input>
        </el-form-item>
        <el-form-item label="可访问应用">
          <el-checkbox-group v-model="form.appIdList">
            <el-checkbox
              v-for="app in appList"
              :key="app.id"
              :label="app.id"
            >
              <span>{{ app.appName }}</span>
              <el-tag size="small" effect="plain" :type="app.protocol === 'cas' ? '' : 'success'" style="margin-left: 4px">
                {{ app.protocol?.toUpperCase() }}
              </el-tag>
            </el-checkbox>
          </el-checkbox-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 应用授权弹窗 -->
    <RoleAppDialog
      v-model="appDialogVisible"
      :roleId="appDialogRoleId"
      @success="crudRef.refresh()"
    />

    </div>
</template>

<script setup name="Role">
import CrudPage from '@/components/Basic/CrudPage/index.vue'
import RoleAppDialog from './components/RoleAppDialog.vue'
import { addRole, changeRoleStatus, delRole, getRole, listRole, updateRole, getRoleAppIds } from "@/api/system/role"
import { listAllApp } from '@/api/sso/app'
import { useDict, useMessage } from '@/composables'
import { download } from 'sso-shared/utils'

const router = useRouter()
const { sys_normal_disable } = useDict('sys_normal_disable')
const message = useMessage()

// CrudPage 引用
const crudRef = ref()

// 表单引用
const roleRef = ref(null)

// 弹窗相关
const open = ref(false)
const title = ref("")
const form = ref({})

// 应用列表（用于角色表单）
const appList = ref([])

// 应用授权弹窗
const appDialogVisible = ref(false)
const appDialogRoleId = ref(null)

const rules = {
  roleName: [{ required: true, message: "角色名称不能为空", trigger: "blur" }],
  roleKey: [{ required: true, message: "权限字符不能为空", trigger: "blur" }],
  roleSort: [{ required: true, message: "角色顺序不能为空", trigger: "blur" }]
}

// API 对象
const roleApi = {
  list: listRole,
  del: delRole
}

// 按钮配置
const buttons = {
  add: { show: true, permission: 'system:role:add' },
  edit: { show: true, permission: 'system:role:edit' },
  delete: { show: true, permission: 'system:role:remove' },
  export: { show: true, permission: 'system:role:export' }
}

// 搜索配置
const searchConfig = [
  { prop: 'roleName', label: '角色名称', type: 'input' },
  { prop: 'roleKey', label: '权限字符', type: 'input' },
  { prop: 'status', label: '状态', type: 'select', dict: 'sys_normal_disable' },
  { prop: 'createTime', label: '创建时间', type: 'daterange', width: '308px', rangeName: 'Time' }
]

// 表格列配置
const tableColumns = [
  { prop: 'roleId', label: '角色编号', width: 120 },
  { prop: 'roleName', label: '角色名称', showOverflowTooltip: true, width: 150 },
  { prop: 'roleKey', label: '权限字符', showOverflowTooltip: true, width: 150 },
  { prop: 'roleSort', label: '显示顺序', width: 100 },
  { prop: 'status', label: '状态', width: 100, slot: 'status' },
  { prop: 'createTime', label: '创建时间', formatter: 'datetime' }
]

/** 重置表单 */
function reset() {
  form.value = {
    roleId: undefined,
    roleName: undefined,
    roleKey: undefined,
    roleSort: 0,
    status: "0",
    remark: undefined,
    appIdList: []
  }
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 加载应用列表 */
async function loadAppList() {
  const res = await listAllApp({ status: '0' })
  if (res.code === 200) {
    appList.value = res.data || []
  }
}

/** 新增按钮操作 */
async function handleAdd() {
  reset()
  await loadAppList()
  open.value = true
  title.value = "添加角色"
}

/** 修改按钮操作 */
async function handleUpdate(row) {
  reset()
  await loadAppList()
  const roleId = row.roleId
  getRole(roleId).then(response => {
    form.value = response.data
    form.value.roleSort = Number(form.value.roleSort)
    open.value = true
    title.value = "修改角色"
  })
  // 加载角色的应用授权
  getRoleAppIds(roleId).then(response => {
    form.value.appIdList = response.data || []
  })
}

/** 提交按钮 */
function submitForm() {
  roleRef.value.validate(valid => {
    if (valid) {
      if (form.value.roleId != undefined) {
        updateRole(form.value).then(() => {
          message.success("修改成功")
          open.value = false
          crudRef.value.refresh()
        })
      } else {
        addRole(form.value).then(() => {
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
  const roleId = row?.roleId
  message.confirm('是否确认删除角色编号为"' + roleId + '"的数据项?').then(function () {
    return delRole(roleId)
  }).then(() => {
    crudRef.value.refresh()
    message.success("删除成功")
  }).catch(() => {})
}

/** 导出按钮操作 */
function handleExport() {
  download("system/role/export", {
    ...crudRef.value.getQueryParams()
  }, `role_${new Date().getTime()}.xlsx`)
}

/** 角色状态修改 */
function handleStatusChange(row) {
  if (!row || !row.roleName) return
  let text = row.status === "0" ? "启用" : "停用"
  message.confirm('确认要"' + text + '""' + row.roleName + '"角色吗?').then(function () {
    return changeRoleStatus(row.roleId, row.status)
  }).then(() => {
    message.success(text + "成功")
  }).catch(function () {
    row.status = row.status === "0" ? "1" : "0"
  })
}

/** 分配用户 */
function handleAuthUser(row) {
  router.push("/role/authUser/" + row.roleId)
}

/** 应用授权 */
function handleAuthApp(row) {
  appDialogRoleId.value = row.roleId
  appDialogVisible.value = true
}
</script>