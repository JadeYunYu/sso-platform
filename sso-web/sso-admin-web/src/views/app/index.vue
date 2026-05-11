<template>
  <div class="app-container">
    <CrudPage
      ref="crudRef"
      :searchConfig="searchConfig"
      :tableColumns="tableColumns"
      :api="appApi"
      :buttons="buttons"
      :showViewMode="true"
      :defaultViewMode="'card'"
      v-model:viewMode="viewMode"
      primaryKey="id"
      :showSelection="false"
      :operationProps="{ width: 240 }"
      @add="handleAdd"
      @edit="handleEdit"
    >
      <!-- 卡片模式 -->
      <template #card="{ dataList }">
        <div class="app-card-grid">
          <div
            v-for="app in dataList"
            :key="app.id"
            class="app-manage-card"
            :class="{ 'card-disabled': app.status === '1' }"
            @click="handleCardClick(app)"
          >
            <!-- 顶部装饰条 -->
            <div class="card-header-bar" :class="`bar-${app.protocol || 'cas'}`"></div>

            <!-- Logo区域 -->
            <div class="card-logo-wrapper">
              <div class="card-logo">
                <el-image v-if="app.logo" :src="logoUrl(app.logo)" fit="contain">
                  <template #error>
                    <el-icon :size="36"><Monitor /></el-icon>
                  </template>
                </el-image>
                <el-icon v-else :size="36"><Monitor /></el-icon>
              </div>
            </div>

            <!-- 应用信息 -->
            <div class="card-content">
              <div class="card-title-row">
                <div class="card-title">{{ app.appName }}</div>
                <el-tag v-if="app.appType" size="small" effect="plain" class="type-tag">
                  {{ app.appType === 'web' ? 'Web' : app.appType === 'mobile' ? '移动' : '桌面' }}
                </el-tag>
              </div>
              <div class="card-code">
                <el-icon size="12"><Key /></el-icon>
                <span>{{ app.appCode }}</span>
              </div>
              <div class="card-meta">
                <el-tag :type="app.protocol === 'cas' ? '' : 'success'" size="small" effect="light" class="protocol-tag">
                  {{ app.protocol?.toUpperCase() }}
                </el-tag>
                <el-tag :type="app.status === '0' ? 'success' : 'danger'" size="small" effect="light">
                  {{ app.status === '0' ? '正常' : '停用' }}
                </el-tag>
              </div>
              <!-- Client ID -->
              <div class="card-client-id" v-if="app.clientId">
                <span class="label">Client ID:</span>
                <span class="value">{{ app.clientId }}</span>
              </div>
            </div>

            <!-- 操作按钮 -->
            <div class="card-actions">
              <el-button size="small" type="primary" :icon="View" @click.stop="handleDetail(app)">详情</el-button>
              <el-button size="small" type="default" :icon="Edit" @click.stop="handleEdit(app)" v-hasPermi="['sso:app:edit']">编辑</el-button>
              <div class="dropdown-wrapper" @click.stop.prevent>
                <el-dropdown trigger="click" v-hasPermi="['sso:app:resetSecret', 'sso:app:remove']">
                  <el-button size="small" type="default">
                    更多<el-icon class="el-icon--right"><ArrowDown /></el-icon>
                  </el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item :icon="RefreshRight" @click.stop="handleResetSecret(app)" v-hasPermi="['sso:app:resetSecret']">重置密钥</el-dropdown-item>
                      <el-dropdown-item :icon="Delete" divided @click.stop="crudRef.handleDelete(app)" v-hasPermi="['sso:app:remove']">删除应用</el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </div>
            </div>
          </div>
        </div>
      </template>

      <!-- 表格模式 - 协议列自定义 -->
      <template #column-protocol="{ row }">
        <el-tag :type="row.protocol === 'cas' ? 'primary' : 'success'">
          {{ row.protocol?.toUpperCase() }}
        </el-tag>
      </template>

      <!-- 表格模式 - 同步状态列 -->
      <template #column-syncEnabled="{ row }">
        <el-tag :type="row.syncEnabled ? 'success' : 'info'" size="small">
          {{ row.syncEnabled ? '启用' : '未启用' }}
        </el-tag>
      </template>

      <!-- 操作列 -->
      <template #operation="{ row }">
        <el-button link type="primary" :icon="View" @click="handleDetail(row)">详情</el-button>
        <el-button link type="primary" :icon="Edit" @click="handleEdit(row)" v-hasPermi="['sso:app:edit']">编辑</el-button>
        <el-button link type="warning" :icon="RefreshRight" @click="handleResetSecret(row)" v-hasPermi="['sso:app:resetSecret']">重置密钥</el-button>
        <el-button link type="danger" :icon="Delete" @click="crudRef.handleDelete(row)" v-hasPermi="['sso:app:remove']">删除</el-button>
      </template>
    </CrudPage>

    <!-- 应用表单弹窗 -->
    <AppFormDialog
      v-model="dialogVisible"
      :mode="dialogMode"
      :id="dialogId"
      @success="crudRef.refresh()"
    />
  </div>
</template>

<script setup name="AppManage">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { Monitor, View, Edit, RefreshRight, Delete, Key, ArrowDown } from '@element-plus/icons-vue'
import { listApp, delApp, resetAppSecret } from '@/api/sso/app'
import { useMessage } from '@/composables'
import CrudPage from '@/components/Basic/CrudPage/index.vue'
import AppFormDialog from './components/AppFormDialog.vue'

const router = useRouter()
const message = useMessage()
const crudRef = ref(null)
const viewMode = ref('card')

// 弹窗状态
const dialogVisible = ref(false)
const dialogMode = ref('add')
const dialogId = ref(null)

// API配置
const appApi = {
  list: listApp,
  del: delApp
}

// 搜索配置
const searchConfig = [
  { prop: 'appName', label: '应用名称', type: 'input', width: '200px' },
  { prop: 'appCode', label: '应用编码', type: 'input', width: '150px' },
  { prop: 'protocol', label: '协议', type: 'select', options: [
    { label: 'CAS', value: 'cas' },
    { label: 'OAuth2', value: 'oauth2' }
  ], width: '120px' },
  { prop: 'status', label: '状态', type: 'select', dict: 'sys_normal_disable', width: '120px' }
]

// 表格列配置
const tableColumns = [
  { prop: 'appCode', label: '应用编码', minWidth: 120 },
  { prop: 'appName', label: '应用名称', minWidth: 150 },
  { prop: 'protocol', label: '协议', width: 100, slot: 'protocol' },
  { prop: 'clientId', label: 'Client ID', minWidth: 200 },
  { prop: 'syncEnabled', label: '用户同步', width: 90, slot: 'syncEnabled' },
  { prop: 'status', label: '状态', width: 80, dict: 'sys_normal_disable' },
  { prop: 'createTime', label: '创建时间', formatter: 'datetime', width: 170 }
]

// 按钮配置
const buttons = {
  add: { show: true, type: 'primary', icon: 'Plus', permission: 'sso:app:add' },
  edit: { show: false },
  delete: { show: false },
  export: { show: false }
}

// 新增应用
function handleAdd() {
  dialogMode.value = 'add'
  dialogId.value = null
  dialogVisible.value = true
}

// 编辑应用
function handleEdit(row) {
  dialogMode.value = 'edit'
  dialogId.value = row.id
  dialogVisible.value = true
}

// 查看详情
function handleDetail(row) {
  router.push(`/app/detail/${row.id}`)
}

// 卡片点击
function handleCardClick(app) {
  handleDetail(app)
}

// 处理logo URL
function logoUrl(logo) {
  if (!logo) return ''
  // 如果已经是完整URL则直接返回
  if (logo.startsWith('http://') || logo.startsWith('https://')) {
    return logo
  }
  // 拼接基础API路径
  return import.meta.env.VITE_APP_BASE_API + logo
}

// 重置密钥
function handleResetSecret(app) {
  message.confirm(`确定要重置应用【${app.appName}】的密钥吗？重置后原密钥将失效。`, '警告', { type: 'warning' })
    .then(async () => {
      const res = await resetAppSecret(app.id)
      if (res.code === 200) {
        message.success(res.msg || '密钥已重置，请妥善保管新密钥')
      }
    })
    .catch(() => {})
}
</script>

<style scoped lang="scss">
.app-card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
  padding: 16px 0;
}

.app-manage-card {
  background: #fff;
  border-radius: 12px;
  border: 1px solid #e4e7ed;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.3s ease;
  position: relative;

  &:hover {
    border-color: var(--el-color-primary-light-3);
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
    transform: translateY(-2px);

    .card-header-bar {
      height: 6px;
    }
  }

  &.card-disabled {
    opacity: 0.7;
    background: #fafafa;

    .card-header-bar {
      background: #c0c4cc !important;
    }
  }
}

// 顶部装饰条
.card-header-bar {
  height: 4px;
  transition: height 0.3s;

  &.bar-cas {
    background: linear-gradient(90deg, #409eff, #79bbff);
  }

  &.bar-oauth2 {
    background: linear-gradient(90deg, #67c23a, #95d475);
  }
}

// Logo区域
.card-logo-wrapper {
  padding: 16px 16px 12px;
}

.card-logo {
  width: 56px;
  height: 56px;
  background: linear-gradient(135deg, #f5f7fa, #e4e7ed);
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--el-color-primary);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);

  .el-image {
    width: 100%;
    height: 100%;
    border-radius: 12px;
  }
}

// 应用信息
.card-content {
  padding: 0 16px 12px;

  .card-title-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 6px;
  }

  .card-title {
    font-size: 16px;
    font-weight: 600;
    color: #303133;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .type-tag {
    font-size: 11px;
    padding: 0 6px;
    height: 20px;
    line-height: 18px;
  }

  .card-code {
    display: flex;
    align-items: center;
    gap: 4px;
    font-size: 12px;
    color: #909399;
    margin-bottom: 10px;

    .el-icon {
      color: #c0c4cc;
    }
  }

  .card-meta {
    display: flex;
    gap: 8px;
    margin-bottom: 10px;

    .protocol-tag {
      font-weight: 500;
    }
  }

  .card-client-id {
    font-size: 11px;
    color: #c0c4cc;
    background: #f5f7fa;
    padding: 4px 8px;
    border-radius: 4px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;

    .label {
      color: #909399;
      margin-right: 4px;
    }

    .value {
      font-family: monospace;
      color: #606266;
    }
  }
}

// 操作按钮
.card-actions {
  padding: 12px 16px;
  border-top: 1px solid #ebeef5;
  background: #fafafa;
  display: flex;
  justify-content: flex-end;
  gap: 8px;

  .dropdown-wrapper {
    display: inline-block;
  }
}
</style>