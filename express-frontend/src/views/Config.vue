<template>
  <div>
    <el-card style="margin-bottom:20px">
      <template #header>系统配置</template>
      <el-form label-width="120px">
        <el-form-item label="超时提醒天数">
          <el-input-number v-model="timeoutDays" :min="1" :max="30" />
          <el-button type="primary" style="margin-left:10px" @click="saveTimeout">保存</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card style="margin-bottom:20px">
      <template #header>
        <div class="card-header">
          <span>快递公司管理</span>
          <el-button type="primary" @click="handleAddCompany">新增</el-button>
        </div>
      </template>
      <el-table :data="companies" style="width:100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="公司名称" width="200" />
        <el-table-column prop="code" label="编码" width="120" />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center">
          <template #default="{ row }">
            <div class="action-cell">
              <button class="act-btn act-edit" @click="handleEditCompany(row)">
                <el-icon :size="13"><Edit /></el-icon>编辑
              </button>
              <button class="act-btn act-del" @click="handleDeleteCompany(row)">
                <el-icon :size="13"><Delete /></el-icon>删除
              </button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card>
      <template #header>
        <div class="card-header">
          <span>货架管理</span>
          <el-button type="primary" @click="handleAddShelf">新增</el-button>
        </div>
      </template>
      <el-table :data="shelves" style="width:100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="shelfCode" label="货架编号" width="200" />
        <el-table-column prop="area" label="区域" width="120" />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center">
          <template #default="{ row }">
            <div class="action-cell">
              <button class="act-btn act-edit" @click="handleEditShelf(row)">
                <el-icon :size="13"><Edit /></el-icon>编辑
              </button>
              <button class="act-btn act-del" @click="handleDeleteShelf(row)">
                <el-icon :size="13"><Delete /></el-icon>删除
              </button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 数据备份 -->
    <el-card style="margin-top:20px">
      <template #header><span>数据备份</span></template>
      <el-alert type="info" :closable="false" style="margin-bottom:15px">
        执行数据库全量备份，生成SQL文件保存到backup目录。请确保mysqldump已在系统PATH中。
      </el-alert>
      <div style="display:flex;gap:10px;align-items:center;flex-wrap:wrap">
        <el-button type="warning" @click="handleBackup" :loading="backuping">
          <el-icon style="margin-right:4px"><FolderOpened /></el-icon>立即备份数据库
        </el-button>
        <el-tag v-if="lastBackupInfo.fileName" type="success" effect="plain">
          上次备份：{{ lastBackupInfo.fileName }} ({{ lastBackupInfo.fileSize }})
        </el-tag>
      </div>

      <!-- 备份文件列表 -->
      <div v-if="backups.length > 0" style="margin-top:15px">
        <el-divider content-position="left">历史备份文件</el-divider>
        <el-table :data="backups" size="small" style="max-width:600px">
          <el-table-column prop="name" label="文件名" />
          <el-table-column prop="size" label="大小" width="100" />
          <el-table-column prop="lastModified" label="备份时间" width="180" />
        </el-table>
      </div>
    </el-card>

    <!-- 数据完整性校验 -->
    <el-card style="margin-top:20px">
      <template #header><span>数据完整性校验</span></template>
      <el-alert type="info" :closable="false" style="margin-bottom:15px">
        点击按钮开始校验数据库数据完整性。
      </el-alert>
      <el-button type="primary" @click="handleIntegrityCheck" :loading="checking">
        <el-icon style="margin-right:4px"><CircleCheck /></el-icon>开始校验
      </el-button>

      <!-- 校验结果 -->
      <div v-if="checkResult !== null" style="margin-top:15px">
        <el-divider content-position="left">校验结果</el-divider>
        <el-result
          :icon="checkResult.passed ? 'success' : 'warning'"
          :title="checkResult.passed ? '数据完整性通过' : '发现 ' + checkResult.issueCount + ' 个问题'"
          :sub-title="'检查时间：' + checkResult.checkTime + ' | 总记录数：' + checkResult.totalRecords"
        >
          <template #extra v-if="checkResult.issues && checkResult.issues.length > 0">
            <el-table :data="checkResult.issues" size="small" border style="max-width:700px;margin-top:10px">
              <el-table-column prop="type" label="类型" width="120">
                <template #default="{ row }">
                  <el-tag :type="row.type === '孤儿引用' ? 'danger' : 'warning'" size="small">{{ row.type }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="table" label="表" width="100" />
              <el-table-column prop="id" label="ID" width="80" />
              <el-table-column prop="description" label="描述" show-overflow-tooltip />
            </el-table>
          </template>
          <template #extra v-else-if="checkResult.issues && checkResult.issues.length === 0">
            <el-text type="success">所有数据引用完整，未发现异常。</el-text>
          </template>
        </el-result>
      </div>
    </el-card>

    <!-- 密码重置审批管理 -->
    <el-card style="margin-top:20px">
      <template #header>
        <div class="card-header">
          <span>密码重置审批</span>
          <el-tag :type="pendingCount > 0 ? 'danger' : 'info'" effect="plain" round>
            待处理: {{ pendingCount }}
          </el-tag>
        </div>
      </template>
      <el-alert type="warning" :closable="false" style="margin-bottom:15px">
        用户提交的密码重置申请将在此处显示，您可以审核并设置新密码。审批通过后用户即可使用新密码登录。
      </el-alert>

      <!-- 数据库表不存在时的友好提示 -->
      <el-alert v-if="resetTableError && !loadingReset" type="error" :closable="false" show-icon style="margin-bottom:15px">
        <template #title>密码重置功能暂不可用</template>
        数据库中缺少 <code>password_reset_request</code> 表，请执行以下SQL创建：
        <pre style="background:#1e293b;color:#e2e8f0;padding:8px 12px;border-radius:6px;margin-top:8px;font-size:12px;overflow-x:auto">-- 在MySQL中执行 init.sql 中的以下建表语句即可启用此功能
CREATE TABLE IF NOT EXISTS password_reset_request (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    phone VARCHAR(20) NOT NULL COMMENT '申请重置的手机号',
    user_type VARCHAR(20) NOT NULL COMMENT 'STAFF/PICKUP_USER',
    reason VARCHAR(255) COMMENT '申请原因',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
    new_password VARCHAR(255) COMMENT '管理员设置的新密码',
    admin_id BIGINT COMMENT '审批管理员ID',
    admin_name VARCHAR(50) COMMENT '审批管理员姓名',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;</pre>
      </el-alert>

      <!-- 状态筛选标签 -->
      <el-radio-group v-model="resetFilter" size="small" style="margin-bottom:12px" @change="loadResetRequests">
        <el-radio-button label="">全部</el-radio-button>
        <el-radio-button label="PENDING">待处理</el-radio-button>
        <el-radio-button label="APPROVED">已通过</el-radio-button>
        <el-radio-button label="REJECTED">已拒绝</el-radio-button>
      </el-radio-group>

      <el-table :data="resetRequests" v-loading="loadingReset" style="width:100%" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column prop="userType" label="账号类型" width="110">
          <template #default="{ row }">
            <el-tag :type="row.userType === 'STAFF' ? '' : 'success'" size="small">
              {{ row.userType === 'STAFF' ? '员工账号' : '取件人账号' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="申请原因" min-width="150" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="申请时间" width="170" />
        <el-table-column label="操作" width="200" align="center">
          <template #default="{ row }">
            <div class="action-cell" v-if="row.status === 'PENDING'">
              <button class="act-btn act-edit" @click="handleApprove(row)">
                <el-icon :size="13"><Check /></el-icon>批准
              </button>
              <button class="act-btn act-del" @click="handleReject(row)">
                <el-icon :size="13"><Close /></el-icon>拒绝
              </button>
            </div>
            <span v-else style="color:#94a3b8;font-size:12px">—</span>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div style="display:flex;justify-content:flex-end;margin-top:12px" v-if="resetTotal > 10">
        <el-pagination
          small
          layout="prev, pager, next"
          :total="resetTotal"
          :page-size="10"
          :current-page="resetPage"
          @current-change="(p) => { resetPage = p; loadResetRequests() }"
        />
      </div>
    </el-card>

    <!-- 审批通过 — 确认重置为默认密码 -->
    <el-dialog v-model="approveDialogVisible" title="批准密码重置" width="420px" destroy-on-close>
      <el-descriptions :column="1" border size="small" style="margin-bottom:16px">
        <el-descriptions-item label="手机号">{{ currentReset.phone }}</el-descriptions-item>
        <el-descriptions-item label="账号类型">
          {{ currentReset.userType === 'STAFF' ? '员工账号' : '取件人账号' }}
        </el-descriptions-item>
        <el-descriptions-item label="申请原因">{{ currentReset.reason || '无' }}</el-descriptions-item>
      </el-descriptions>
      <div style="background:#fef3c7;border-radius:8px;padding:12px 16px;color:#92400e;font-size:13px">
        批准后该账号密码将重置为系统默认密码，请及时通知用户修改。
      </div>
      <template #footer>
        <el-button @click="approveDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="approving" @click="confirmApprove">确认批准</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="companyDialog" :title="isEditCompany ? '编辑快递公司' : '新增快递公司'" width="400px">
      <el-form :model="companyForm" label-width="100px">
        <el-form-item label="公司名称">
          <el-input v-model="companyForm.name" />
        </el-form-item>
        <el-form-item label="编码">
          <el-input v-model="companyForm.code" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="companyDialog = false">取消</el-button>
        <el-button type="primary" @click="saveCompany">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="shelfDialog" :title="isEditShelf ? '编辑货架' : '新增货架'" width="400px">
      <el-form :model="shelfForm" label-width="100px">
        <el-form-item label="货架编号">
          <el-input v-model="shelfForm.shelfCode" placeholder="A01-01" />
        </el-form-item>
        <el-form-item label="区域">
          <el-input v-model="shelfForm.area" placeholder="A区" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="shelfDialog = false">取消</el-button>
        <el-button type="primary" @click="saveShelf">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import {
  getAllCompanies, createCompany, updateCompany, deleteCompany,
  getAllShelves, createShelf, updateShelf, deleteShelf,
  getConfigValue, setConfig,
  backupDatabase, integrityCheck, getBackupList,
  getResetRequests, approveReset, rejectReset
} from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { FolderOpened, CircleCheck, Edit, Delete, Check, Close } from '@element-plus/icons-vue'

const timeoutDays = ref(7)
const companies = ref([])
const shelves = ref([])

const companyDialog = ref(false)
const isEditCompany = ref(false)
const companyForm = reactive({ id: null, name: '', code: '' })

const shelfDialog = ref(false)
const isEditShelf = ref(false)
const shelfForm = reactive({ id: null, shelfCode: '', area: '' })

// 数据备份相关
const backuping = ref(false)
const backups = ref([])
const lastBackupInfo = reactive({ fileName: '', fileSize: '' })

// 数据完整性校验相关
const checking = ref(false)
const checkResult = ref(null)

// 密码重置审批相关
const loadingReset = ref(false)
const resetRequests = ref([])
const resetFilter = ref('')
const resetPage = ref(1)
const resetTotal = ref(0)
const pendingCount = ref(0)
const approveDialogVisible = ref(false)
const approving = ref(false)
const currentReset = reactive({ id: null, phone: '', userType: '', reason: '' })

// 状态标签映射
const statusLabel = (status) => {
  const map = { 'PENDING': '待处理', 'APPROVED': '已通过', 'REJECTED': '已拒绝' }
  return map[status] || status
}
const statusTagType = (status) => {
  const map = { 'PENDING': 'warning', 'APPROVED': 'success', 'REJECTED': 'danger' }
  return map[status] || 'info'
}

const saveTimeout = async () => {
  await setConfig({ key: 'timeout_days', value: String(timeoutDays.value), desc: '超时提醒天数' })
  ElMessage.success('保存成功')
}

const loadCompanies = async () => {
  const res = await getAllCompanies()
  companies.value = res.data || []
}

const loadShelves = async () => {
  const res = await getAllShelves()
  shelves.value = res.data || []
}

const handleAddCompany = () => {
  isEditCompany.value = false
  Object.assign(companyForm, { id: null, name: '', code: '' })
  companyDialog.value = true
}

const handleEditCompany = (row) => {
  isEditCompany.value = true
  Object.assign(companyForm, { ...row })
  companyDialog.value = true
}

const saveCompany = async () => {
  if (isEditCompany.value) {
    await updateCompany({ ...companyForm })
  } else {
    await createCompany({ ...companyForm })
  }
  ElMessage.success('保存成功')
  companyDialog.value = false
  loadCompanies()
}

const handleDeleteCompany = async (row) => {
  await ElMessageBox.confirm('确认删除？', '提示', { type: 'warning' })
  await deleteCompany(row.id)
  ElMessage.success('删除成功')
  loadCompanies()
}

const handleAddShelf = () => {
  isEditShelf.value = false
  Object.assign(shelfForm, { id: null, shelfCode: '', area: '' })
  shelfDialog.value = true
}

const handleEditShelf = (row) => {
  isEditShelf.value = true
  Object.assign(shelfForm, { ...row })
  shelfDialog.value = true
}

const saveShelf = async () => {
  if (isEditShelf.value) {
    await updateShelf({ ...shelfForm })
  } else {
    await createShelf({ ...shelfForm })
  }
  ElMessage.success('保存成功')
  shelfDialog.value = false
  loadShelves()
}

const handleDeleteShelf = async (row) => {
  await ElMessageBox.confirm('确认删除？', '提示', { type: 'warning' })
  await deleteShelf(row.id)
  ElMessage.success('删除成功')
  loadShelves()
}

// 数据备份
const handleBackup = async () => {
  backuping.value = true
  try {
    const res = await backupDatabase()
    const data = res.data
    lastBackupInfo.fileName = data.fileName
    lastBackupInfo.fileSize = data.fileSize
    ElMessage.success('备份成功：' + data.fileName)
    loadBackups()
  } catch (e) { /* handled by interceptor */ }
  backuping.value = false
}

// 加载备份文件列表
const loadBackups = async () => {
  try {
    const res = await getBackupList()
    backups.value = res.data || []
  } catch (e) { /* ignore */ }
}

// 数据完整性校验
const handleIntegrityCheck = async () => {
  checking.value = true
  try {
    const res = await integrityCheck()
    checkResult.value = res.data
    if (res.data.passed) {
      ElMessage.success('数据完整性校验通过')
    } else {
      ElMessage.warning('发现 ' + res.data.issueCount + ' 个数据问题，请查看详情')
    }
  } catch (e) { /* handled by interceptor */ }
  checking.value = false
}

onMounted(async () => {
  const val = await getConfigValue('timeout_days')
  if (val.data) timeoutDays.value = parseInt(val.data)
  loadCompanies()
  loadShelves()
  loadBackups()
  loadResetRequests()
})

// ====== 密码重置审批方法 ======
const resetTableError = ref(false) // 标记表是否不存在
const loadResetRequests = async () => {
  loadingReset.value = true
  resetTableError.value = false
  try {
    const res = await getResetRequests({ status: resetFilter.value || undefined, page: resetPage.value, size: 10 }, { silent: true })
    const data = res.data
    // 兼容后端返回格式：可能是分页对象或数组
    if (Array.isArray(data)) {
      resetRequests.value = data
      resetTotal.value = data.length
    } else if (data.records) {
      resetRequests.value = data.records
      resetTotal.value = data.total || 0
    } else {
      resetRequests.value = data.list || []
      resetTotal.value = data.total || 0
    }
    // 单独获取待处理数量
    try {
      const pendingRes = await getResetRequests({ status: 'PENDING', page: 1, size: 1 }, { silent: true })
      const pData = pendingRes.data
      pendingCount.value = Array.isArray(pData) ? pData.length : (pData.total || 0)
    } catch { /* ignore */ }
  } catch (e) {
    // 数据库表可能尚未创建，优雅降级不弹错误提示
    resetTableError.value = true
    resetRequests.value = []
    resetTotal.value = 0
    pendingCount.value = 0
  }
  loadingReset.value = false
}

// 批准重置 — 打开弹窗
const handleApprove = (row) => {
  Object.assign(currentReset, { id: row.id, phone: row.phone, userType: row.userType, reason: row.reason })
  approveDialogVisible.value = true
}

// 确认批准 — 密码自动重置为系统默认值
const confirmApprove = async () => {
  approving.value = true
  try {
    await approveReset(currentReset.id)
    ElMessage.success('已批准重置，用户密码已恢复为默认值')
    approveDialogVisible.value = false
    loadResetRequests()
  } catch (e) { /* handled by interceptor */ }
  approving.value = false
}

// 拒绝重置申请
const handleReject = async (row) => {
  await ElMessageBox.confirm(`确认拒绝手机号 ${row.phone} 的密码重置申请？`, '拒绝确认', { type: 'warning' })
  try {
    await rejectReset(row.id)
    ElMessage.success('已拒绝该申请')
    loadResetRequests()
  } catch (e) { /* handled by interceptor */ }
}
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.action-cell { display: flex; align-items: center; justify-content: center; gap: 2px; flex-wrap: nowrap; }
.act-btn {
  display: inline-flex; align-items: center; gap: 3px;
  padding: 4px 10px; border: none; background: transparent;
  border-radius: 6px; cursor: pointer; font-size: 12px; font-weight: 500;
  white-space: nowrap; transition: all var(--transition-fast); line-height: 1.4;
}
.act-btn:hover { transform: translateY(-1px); }
.act-edit { color: #f59e0b; }
.act-edit:hover { background: #fffbeb; color: #d97706; }
.act-del { color: #ef4444; }
.act-del:hover { background: #fef2f2; color: #dc2626; }
</style>