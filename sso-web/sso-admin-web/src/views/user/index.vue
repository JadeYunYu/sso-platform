<template>
  <div class="app-container user-page">
    <el-row :gutter="20" style="height: 100%;">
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
        <!--用户数据-->
        <pane size="84">
          <!-- 添加或修改用户配置对话框 -->
          <el-dialog :title="title" v-model="open" width="800px" append-to-body>
            <el-form :model="form" :rules="rules" ref="userRef" label-width="80px">
              <el-row>
                <el-col :span="12">
                  <el-form-item label="用户昵称" prop="nickName">
                    <el-input v-model="form.nickName" placeholder="请输入用户昵称" maxlength="30" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="归属部门" prop="deptId">
                    <el-tree-select v-model="form.deptId" :data="enabledDeptOptions" :props="{ value: 'id', label: 'label', children: 'children' }" value-key="id" placeholder="请选择归属部门" clearable check-strictly />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row>
                <el-col :span="12">
                  <el-form-item label="手机号码" prop="phonenumber">
                    <el-input v-model="form.phonenumber" placeholder="请输入手机号码" maxlength="11" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="邮箱" prop="email">
                    <el-input v-model="form.email" placeholder="请输入邮箱" maxlength="50" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row>
                <el-col :span="12">
                  <el-form-item v-if="form.userId == undefined" label="用户名称" prop="userName">
                    <el-input v-model="form.userName" placeholder="请输入用户名称" maxlength="30" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item v-if="form.userId == undefined" label="用户密码" prop="password">
                    <el-input v-model="form.password" placeholder="请输入用户密码" type="password" maxlength="20" show-password />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row>
                <el-col :span="12">
                  <el-form-item label="用户性别">
                    <el-select v-model="form.sex" placeholder="请选择">
                      <el-option v-for="dict in sys_user_sex" :key="dict.value" :label="dict.label" :value="dict.value"></el-option>
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="状态">
                    <el-radio-group v-model="form.status">
                      <el-radio v-for="dict in sys_normal_disable" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
                    </el-radio-group>
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row>
                <el-col :span="12">
                  <el-form-item label="岗位">
                    <el-select v-model="form.postIds" multiple placeholder="请选择">
                      <el-option v-for="item in postOptions" :key="item.postId" :label="item.postName" :value="item.postId" :disabled="item.status == 1"></el-option>
                    </el-select>
                  </el-form-item>
                </el-col>
                
              </el-row>
              <el-row>
                <el-col :span="24">
                  <el-form-item label="角色">
                    <el-transfer
                      v-model="form.roleIds"
                      :data="roleOptions"
                      :titles="['待选角色', '已选角色']"
                      :props="{ key: 'roleId', label: 'roleName' }"
                      filterable
                      filter-placeholder="请输入角色名称"
                    />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row>
                <el-col :span="24">
                  <el-form-item label="备注">
                    <el-input v-model="form.remark" type="textarea" placeholder="请输入内容"></el-input>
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

          <!-- 用户导入对话框 -->
          <el-dialog :title="upload.title" v-model="upload.open" width="400px" append-to-body>
            <el-upload ref="uploadRef" :limit="1" accept=".xlsx, .xls" :headers="upload.headers" :action="upload.url + '?updateSupport=' + upload.updateSupport" :disabled="upload.isUploading" :on-progress="handleFileUploadProgress" :on-success="handleFileSuccess" :on-change="handleFileChange" :on-remove="handleFileRemove" :auto-upload="false" drag>
              <el-icon class="el-icon--upload"><upload-filled /></el-icon>
              <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
              <template #tip>
                <div class="el-upload__tip text-center">
                  <div class="el-upload__tip">
                    <el-checkbox v-model="upload.updateSupport" />是否更新已经存在的用户数据
                  </div>
                  <span>仅允许导入xls、xlsx格式文件。</span>
                  <el-link type="primary" underline="never" style="font-size: 12px; vertical-align: baseline" @click="importTemplate">下载模板</el-link>
                </div>
              </template>
            </el-upload>
            <template #footer>
              <div class="dialog-footer">
                <el-button type="primary" @click="submitFileForm">确 定</el-button>
                <el-button @click="upload.open = false">取 消</el-button>
              </div>
            </template>
          </el-dialog>

          <CrudPage
            ref="crudRef"
            :searchConfig="searchConfig"
            :tableColumns="tableColumns"
            :api="userApi"
            :buttons="buttons"
            primaryKey="userId"
            :operationProps="{ width: 150 }"
            :autoLoad="false"
            @add="handleAdd"
            @edit="handleUpdate"
            @delete="handleDelete"
            @export="handleExport"
          >
            <!-- 工具栏扩展按钮 -->
            <template #toolbar-left>
              <el-button type="info" plain icon="Upload" @click="handleImport" v-hasPermi="['system:user:import']">导入</el-button>
            </template>

            <!-- 状态列插槽 -->
            <template #column-status="{ row }">
              <el-switch
                v-model="row.status"
                active-value="0"
                inactive-value="1"
                @change="handleStatusChange(row)"
              />
            </template>

            <!-- 自定义操作列 -->
            <template #operation="{ row }">
              <el-tooltip content="修改" placement="top" v-if="row.userId !== 1">
                <el-button link type="primary" icon="Edit" @click="handleUpdate(row)" v-hasPermi="['system:user:edit']" />
              </el-tooltip>
              <el-tooltip content="删除" placement="top" v-if="row.userId !== 1">
                <el-button link type="primary" icon="Delete" @click="handleDelete(row)" v-hasPermi="['system:user:remove']" />
              </el-tooltip>
              <el-tooltip content="重置密码" placement="top" v-if="row.userId !== 1">
                <el-button link type="primary" icon="Key" @click="handleResetPwd(row)" v-hasPermi="['system:user:resetPwd']" />
              </el-tooltip>
              <el-tooltip content="授权" placement="top" v-if="row.userId !== 1">
                <el-button link type="primary" icon="CircleCheck" @click="handleAuthRole(row)" v-hasPermi="['system:user:edit']" />
              </el-tooltip>
            </template>
          </CrudPage>
        </pane>
      </splitpanes>
    </el-row>

    <!-- 授权角色弹框 -->
    <el-dialog title="用户授权角色" v-model="authOpen" width="800px" append-to-body>
      <el-form :model="authForm" label-width="80px">
        <el-form-item label="用户昵称">
          <el-input v-model="authForm.nickName" disabled />
        </el-form-item>
        <el-form-item label="登录账号">
          <el-input v-model="authForm.userName" disabled />
        </el-form-item>
        <el-form-item label="角色">
          <el-transfer
            v-model="authForm.roleIds"
            :data="authRoleOptions"
            :titles="['待选角色', '已选角色']"
            :props="{ key: 'roleId', label: 'roleName' }"
            filterable
            filter-placeholder="请输入角色名称"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitAuthRole">确 定</el-button>
          <el-button @click="authOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="User">
import CrudPage from '@/components/Basic/CrudPage/index.vue'
import { getToken } from "sso-shared/utils/auth"
import { useAppStore } from '@/store/modules'
import { changeUserStatus, listUser, resetUserPwd, delUser, getUser, updateUser, addUser, deptTreeSelect, getAuthRole, updateAuthRole } from "@/api/system/user"
import { getConfigKey } from "@/api/system/config"
import { download } from 'sso-shared/utils'
import { Splitpanes, Pane } from "splitpanes"
import "splitpanes/dist/splitpanes.css"
import { useDict, useMessage } from '@/composables'

const appStore = useAppStore()
const { sys_normal_disable, sys_user_sex } = useDict('sys_normal_disable', 'sys_user_sex')
const message = useMessage()

// CrudPage 引用
const crudRef = ref()

// 表单和组件引用
const userRef = ref(null)
const uploadRef = ref(null)
const deptTreeRef = ref(null)

// 弹窗相关
const open = ref(false)
const title = ref("")
const form = ref({})
const postOptions = ref([])
const roleOptions = ref([])

// 授权弹框相关
const authOpen = ref(false)
const authForm = ref({
  userId: undefined,
  userName: undefined,
  nickName: undefined,
  roleIds: []
})
const authRoleOptions = ref([])

// 部门相关
const deptName = ref("")
const deptOptions = ref(undefined)
const enabledDeptOptions = ref(undefined)
const initPassword = ref(undefined)

// 日期范围
const dateRange = ref([])

/*** 用户导入参数 */
const upload = reactive({
  open: false,
  title: "",
  isUploading: false,
  updateSupport: 0,
  headers: { Authorization: "Bearer " + getToken() },
  url: import.meta.env.VITE_APP_BASE_API + "/system/user/importData",
  selectedFile: null
})

// 自定义查询参数（部门ID）
const customParams = ref({ deptId: undefined })

const rules = {
  userName: [{ required: true, message: "用户名称不能为空", trigger: "blur" }, { min: 2, max: 20, message: "用户名称长度必须介于 2 和 20 之间", trigger: "blur" }],
  nickName: [{ required: true, message: "用户昵称不能为空", trigger: "blur" }],
  password: [{ required: true, message: "用户密码不能为空", trigger: "blur" }, { min: 5, max: 20, message: "用户密码长度必须介于 5 和 20 之间", trigger: "blur" }, { pattern: /^[^<>"'|\\]+$/, message: "不能包含非法字符：< > \" ' \\\ |", trigger: "blur" }],
  email: [{ type: "email", message: "请输入正确的邮箱地址", trigger: ["blur", "change"] }],
  phonenumber: [{ pattern: /^1[3|4|5|6|7|8|9][0-9]\d{8}$/, message: "请输入正确的手机号码", trigger: "blur" }]
}

// API 对象
const userApi = {
  list: (params) => {
    const finalParams = { ...params, ...customParams.value }
    if (dateRange.value && dateRange.value.length === 2) {
      finalParams.params = finalParams.params || {}
      finalParams.params.beginTime = dateRange.value[0]
      finalParams.params.endTime = dateRange.value[1]
    }
    return listUser(finalParams)
  },
  del: delUser
}

// 按钮配置
const buttons = {
  add: { show: true, permission: 'system:user:add' },
  edit: { show: true, permission: 'system:user:edit' },
  delete: { show: true, permission: 'system:user:remove' },
  export: { show: true, permission: 'system:user:export' }
}

// 搜索配置
const searchConfig = [
  { prop: 'userName', label: '用户名称', type: 'input', width: '240px' },
  { prop: 'phonenumber', label: '手机号码', type: 'input', width: '240px' },
  { prop: 'status', label: '状态', type: 'select', dict: 'sys_normal_disable', width: '240px' }
]

// 表格列配置
const tableColumns = [
  { prop: 'userId', label: '用户编号' },
  { prop: 'userName', label: '用户名称', showOverflowTooltip: true },
  { prop: 'nickName', label: '用户昵称', showOverflowTooltip: true },
  { prop: 'deptName', label: '部门', showOverflowTooltip: true },
  { prop: 'phonenumber', label: '手机号码', width: 120 },
  { prop: 'status', label: '状态', slot: 'status' },
  { prop: 'createTime', label: '创建时间', width: 160, formatter: 'datetime' }
]

/** 通过条件过滤节点  */
const filterNode = (value, data) => {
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
    enabledDeptOptions.value = filterDisabledDept(JSON.parse(JSON.stringify(response.data)))
  })
}

/** 过滤禁用的部门 */
function filterDisabledDept(deptList) {
  return deptList.filter(dept => {
    if (dept.disabled) {
      return false
    }
    if (dept.children && dept.children.length) {
      dept.children = filterDisabledDept(dept.children)
    }
    return true
  })
}

/** 节点单击事件 */
function handleNodeClick(data) {
  customParams.value.deptId = data.id
  crudRef.value.refresh()
}

/** 重置查询（重写） */
function handleResetQuery() {
  dateRange.value = []
  customParams.value.deptId = undefined
  deptTreeRef.value?.setCurrentKey(null)
}

/** 用户状态修改  */
function handleStatusChange(row) {
  if (!row || !row.userName) return
  let text = row.status === "0" ? "启用" : "停用"
  message.confirm('确认要"' + text + '""' + row.userName + '"用户吗?').then(function () {
    return changeUserStatus(row.userId, row.status)
  }).then(() => {
    message.success(text + "成功")
  }).catch(function () {
    row.status = row.status === "0" ? "1" : "0"
  })
}

/** 授权按钮操作 */
function handleAuthRole(row) {
  authForm.value = {
    userId: row.userId,
    userName: row.userName,
    nickName: row.nickName,
    roleIds: []
  }
  getAuthRole(row.userId).then(response => {
    authRoleOptions.value = response.data.roles
    // 已选角色ID
    const selectedRoleIds = response.data.roles.filter(r => r.flag).map(r => r.roleId)
    authForm.value.roleIds = selectedRoleIds
    authOpen.value = true
  })
}

/** 提交授权角色 */
function submitAuthRole() {
  const userId = authForm.value.userId
  const roleIds = authForm.value.roleIds.join(",")
  updateAuthRole({ userId: userId, roleIds: roleIds }).then(() => {
    message.success("授权成功")
    authOpen.value = false
    crudRef.value.refresh()
  })
}

/** 重置密码按钮操作 */
function handleResetPwd(row) {
  message.prompt('请输入"' + row.userName + '"的新密码', "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    closeOnClickModal: false,
    inputPattern: /^.{5,20}$/,
    inputErrorMessage: "用户密码长度必须介于 5 和 20 之间",
    inputValidator: (value) => {
      if (/<|>|"|'|\||\\/.test(value)) {
        return "不能包含非法字符：< > \" ' \\\ |"
      }
    },
  }).then(({ value }) => {
    resetUserPwd(row.userId, value).then(() => {
      message.success("修改成功，新密码是：" + value)
    })
  }).catch(() => {})
}

/** 导入按钮操作 */
function handleImport() {
  upload.title = "用户导入"
  upload.open = true
  upload.selectedFile = null
}

/** 下载模板操作 */
function importTemplate() {
  download("system/user/importTemplate", {}, `user_template_${new Date().getTime()}.xlsx`)
}

/**文件上传中处理 */
const handleFileUploadProgress = (event, file, fileList) => {
  upload.isUploading = true
}

/** 文件选择处理 */
const handleFileChange = (file, fileList) => {
  upload.selectedFile = file
}

/** 文件删除处理 */
const handleFileRemove = (file, fileList) => {
  upload.selectedFile = null
}

/** 文件上传成功处理 */
const handleFileSuccess = (response, file, fileList) => {
  upload.open = false
  upload.isUploading = false
  uploadRef.value?.handleRemove(file)
  message.alert("<div style='overflow: auto;overflow-x: hidden;max-height: 70vh;padding: 10px 20px 0;'>" + response.msg + "</div>", "导入结果", { dangerouslyUseHTMLString: true })
  crudRef.value.refresh()
}

/** 提交上传文件 */
function submitFileForm() {
  const file = upload.selectedFile
  if (!file || file.length === 0 || !file.name.toLowerCase().endsWith('.xls') && !file.name.toLowerCase().endsWith('.xlsx')) {
    message.error("请选择后缀为 xls 或 xlsx 的文件。")
    return
  }
  uploadRef.value?.submit()
}

/** 重置操作表单 */
function reset() {
  form.value = {
    userId: undefined,
    deptId: undefined,
    userName: undefined,
    nickName: undefined,
    password: undefined,
    phonenumber: undefined,
    email: undefined,
    sex: undefined,
    status: "0",
    remark: undefined,
    postIds: [],
    roleIds: []
  }
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  getUser().then(response => {
    postOptions.value = response.data.posts
    roleOptions.value = response.data.roles
    open.value = true
    title.value = "添加用户"
    form.value.password = initPassword.value
  })
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const userId = row?.userId
  getUser(userId).then(response => {
    form.value = response.data.user
    postOptions.value = response.data.posts
    roleOptions.value = response.data.roles
    form.value.postIds = response.data.postIds
    form.value.roleIds = response.data.roleIds
    open.value = true
    title.value = "修改用户"
    form.value.password = ""
  })
}

/** 提交按钮 */
function submitForm() {
  userRef.value.validate(valid => {
    if (valid) {
      if (form.value.userId != undefined) {
        updateUser(form.value).then(() => {
          message.success("修改成功")
          open.value = false
          crudRef.value.refresh()
        })
      } else {
        addUser(form.value).then(() => {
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
  const userIds = row?.userId
  message.confirm('是否确认删除用户编号为"' + userIds + '"的数据项？').then(function () {
    return delUser(userIds)
  }).then(() => {
    crudRef.value.refresh()
    message.success("删除成功")
  }).catch(() => {})
}

/** 导出按钮操作 */
function handleExport() {
  const params = { ...crudRef.value.getQueryParams(), ...customParams.value }
  if (dateRange.value && dateRange.value.length === 2) {
    params.params = params.params || {}
    params.params.beginTime = dateRange.value[0]
    params.params.endTime = dateRange.value[1]
  }
  download("system/user/export", params, `user_${new Date().getTime()}.xlsx`)
}

onMounted(() => {
  getDeptTree()
  crudRef.value.getList()
  getConfigKey("sys.user.initPassword").then(response => {
    initPassword.value = response.msg
  })
})
</script>

<style scoped>
.user-page {
  height: calc(100vh - 84px);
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