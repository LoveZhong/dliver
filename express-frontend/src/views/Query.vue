<template>
  <div>
    <el-card>
      <template #header>
        <div class="card-header">
          <span>查询导出</span>
          <el-button type="success" @click="handleExport">导出Excel</el-button>
        </div>
      </template>

      <el-form :inline="true" :model="query" class="query-form">
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width:120px">
            <el-option label="待取" value="PENDING" />
            <el-option label="已取" value="PICKED" />
            <el-option label="异常" value="ABNORMAL" />
            <el-option label="退回" value="RETURN" />
          </el-select>
        </el-form-item>
        <el-form-item label="快递单号">
          <el-input v-model="query.trackingNumber" placeholder="单号" clearable style="width:150px" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="query.receiverPhone" placeholder="手机号" clearable style="width:150px" />
        </el-form-item>
        <el-form-item label="快递公司">
          <el-select v-model="query.expressCompany" placeholder="全部" clearable style="width:140px">
            <el-option v-for="c in companies" :key="c.name" :label="c.name" :value="c.name" />
          </el-select>
        </el-form-item>
        <el-form-item label="货架号">
          <el-select v-model="query.shelfCode" placeholder="全部" clearable style="width:120px">
            <el-option v-for="s in shelves" :key="s.shelfCode" :label="s.shelfCode" :value="s.shelfCode" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期范围">
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            style="width:240px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" style="width:100%" v-loading="loading">
        <el-table-column prop="trackingNumber" label="快递单号" width="160" align="left" />
        <el-table-column prop="expressCompany" label="快递公司" width="120" />
        <el-table-column prop="receiverName" label="收件人" width="100" />
        <el-table-column prop="receiverPhone" label="手机号" width="140" align="right" />
        <el-table-column prop="pickupCode" label="取件码" width="100" align="center" />
        <el-table-column prop="shelfCode" label="货架号" width="100" align="center" />
        <el-table-column prop="status" label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="inboundTime" label="入库时间" width="180" align="right" />
        <el-table-column prop="pickupTime" label="取件时间" width="180" align="right">
          <template #default="{ row }">
            <span :class="{ timeout: isTimeout(row) }">{{ row.pickupTime || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="inboundOperatorName" label="入库人" width="100" />
        <el-table-column prop="pickupOperatorName" label="取件人" width="100" />
        <el-table-column label="操作" width="260" fixed="right" align="center">
          <template #default="{ row }">
            <div class="action-cell">
              <button class="act-btn act-view" @click="showDetail(row)">
                <el-icon :size="13"><View /></el-icon>详情
              </button>
              <button v-if="row.status === 'PENDING'" class="act-btn act-edit" @click="handleEdit(row)">
                <el-icon :size="13"><Edit /></el-icon>编辑
              </button>
              <button v-if="row.status === 'PENDING'" class="act-btn act-abnormal" @click="handleAbnormal(row)">
                <el-icon :size="13"><Warning /></el-icon>异常
              </button>
              <button v-if="row.status === 'PENDING' || row.status === 'ABNORMAL'" class="act-btn act-return" @click="handleReturn(row)">
                <el-icon :size="13"><RefreshLeft /></el-icon>退回
              </button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.pageSize"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="handleSearch"
        style="margin-top:20px;justify-content:flex-end"
      />
    </el-card>

    <!-- 快递详情弹窗（含操作记录时间线） -->
    <el-dialog v-model="detailVisible" title="快递详情" width="600px">
      <el-tabs v-if="detail">
        <el-tab-pane label="基本信息">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="快递单号">{{ detail.trackingNumber }}</el-descriptions-item>
            <el-descriptions-item label="快递公司">{{ detail.expressCompany }}</el-descriptions-item>
            <el-descriptions-item label="收件人">{{ detail.receiverName }}</el-descriptions-item>
            <el-descriptions-item label="手机号">{{ detail.receiverPhone }}</el-descriptions-item>
            <el-descriptions-item label="取件码">{{ detail.pickupCode }}</el-descriptions-item>
            <el-descriptions-item label="货架号">{{ detail.shelfCode }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="statusType(detail.status)">{{ statusText(detail.status) }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="异常原因">{{ detail.abnormalReason || '-' }}</el-descriptions-item>
            <el-descriptions-item label="入库时间">{{ detail.inboundTime }}</el-descriptions-item>
            <el-descriptions-item label="取件时间">{{ detail.pickupTime || '-' }}</el-descriptions-item>
            <el-descriptions-item label="入库操作人">{{ detail.inboundOperatorName }}</el-descriptions-item>
            <el-descriptions-item label="取件操作人">{{ detail.pickupOperatorName || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>
        <el-tab-pane label="操作记录">
          <div v-loading="logsLoading">
            <el-timeline v-if="logs.length > 0">
              <el-timeline-item
                v-for="(log, index) in logs"
                :key="log.id"
                :timestamp="log.createTime"
                placement="top"
                :type="getLogType(log.operationType)"
              >
                <el-card shadow="hover" class="log-card">
                  <div class="log-header">
                    <el-tag size="small" :type="getLogType(log.operationType)">{{ log.operationType }}</el-tag>
                    <span class="log-operator">操作人：{{ log.operatorName || '系统' }}</span>
                  </div>
                  <p class="log-desc">{{ log.description }}</p>
                </el-card>
              </el-timeline-item>
            </el-timeline>
            <el-empty v-else description="暂无操作记录" :image-size="60" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>

    <!-- 编辑弹窗 -->
    <el-dialog v-model="editVisible" title="编辑快递信息" width="450px">
      <el-form :model="editForm" label-width="90px">
        <el-form-item label="快递单号">
          <el-input :value="editForm.trackingNumber" disabled />
        </el-form-item>
        <el-form-item label="收件人">
          <el-input v-model="editForm.receiverName" placeholder="请输入收件人姓名" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="editForm.receiverPhone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="快递公司">
          <el-select v-model="editForm.expressCompany" placeholder="请选择" style="width:100%">
            <el-option v-for="c in companies" :key="c.name" :label="c.name" :value="c.name" />
          </el-select>
        </el-form-item>
        <el-form-item label="货架号">
          <el-select v-model="editForm.shelfCode" placeholder="请选择" style="width:100%">
            <el-option v-for="s in shelves" :key="s.shelfCode" :label="s.shelfCode" :value="s.shelfCode" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmEdit">保存修改</el-button>
      </template>
    </el-dialog>

    <!-- 标记异常弹窗 -->
    <el-dialog v-model="abnormalVisible" title="标记异常" width="420px">
      <el-input v-model="abnormalReason" type="textarea" :rows="3" placeholder="请输入异常原因（如：包裹破损、收件人信息错误等）" />
      <template #footer>
        <el-button @click="abnormalVisible = false">取消</el-button>
        <el-button type="warning" @click="confirmAbnormal">确认标记</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { queryExpress, getCompanyList, getShelfList, exportExpress,
         getExpressLogs, updateExpress, expressReturn, expressAbnormal } from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { View, Edit, Warning, RefreshLeft, Download, FolderOpened, CircleCheck } from '@element-plus/icons-vue'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const companies = ref([])
const shelves = ref([])
const detailVisible = ref(false)
const editVisible = ref(false)
const detail = ref(null)
const logs = ref([])
const logsLoading = ref(false)
const dateRange = ref(null)

const query = reactive({
  status: '',
  trackingNumber: '',
  receiverPhone: '',
  expressCompany: '',
  shelfCode: '',
  startDate: '',
  endDate: '',
  page: 1,
  pageSize: 10
})

const editForm = reactive({
  id: null,
  trackingNumber: '',
  receiverName: '',
  receiverPhone: '',
  expressCompany: '',
  shelfCode: ''
})

const statusType = (s) => {
  const map = { PENDING: 'primary', PICKED: 'success', ABNORMAL: 'danger', RETURN: 'warning' }
  return map[s] || 'info'
}

const statusText = (s) => {
  const map = { PENDING: '待取', PICKED: '已取', ABNORMAL: '异常', RETURN: '退回' }
  return map[s] || s
}

const isTimeout = (row) => {
  if (row.status !== 'PENDING') return false
  const inbound = new Date(row.inboundTime)
  const now = new Date()
  return (now - inbound) / (1000 * 60 * 60 * 24) > 7
}

const getLogType = (type) => {
  const map = { '快递入库': '', '快递取件': 'success', '自取件': 'success',
               '批量取件': 'success', '批量自取件': 'success',
               '异常处理': 'danger', '退回': 'warning', '编辑快递': 'warning',
               '退回快递': 'info', '批量入库': '' }
  return map[type] || ''
}

const handleSearch = async () => {
  if (dateRange.value) {
    query.startDate = dateRange.value[0]
    query.endDate = dateRange.value[1]
  } else {
    query.startDate = ''
    query.endDate = ''
  }
  loading.value = true
  try {
    const res = await queryExpress({ ...query })
    tableData.value = res.data.records || []
    total.value = res.data.total || 0
  } catch (e) { /* handled by interceptor */ }
  loading.value = false
}

const handleReset = () => {
  Object.assign(query, {
    status: '', trackingNumber: '', receiverPhone: '', expressCompany: '', shelfCode: '',
    startDate: '', endDate: '', page: 1
  })
  dateRange.value = null
  handleSearch()
}

// 查看详情（含加载操作记录）
const showDetail = async (row) => {
  detail.value = row
  detailVisible.value = true
  logsLoading.value = true
  logs.value = []
  try {
    const res = await getExpressLogs(row.id)
    logs.value = res.data || []
  } catch (e) { /* ignore */ }
  logsLoading.value = false
}

// 编辑
const handleEdit = (row) => {
  editForm.id = row.id
  editForm.trackingNumber = row.trackingNumber
  editForm.receiverName = row.receiverName || ''
  editForm.receiverPhone = row.receiverPhone || ''
  editForm.expressCompany = row.expressCompany || ''
  editForm.shelfCode = row.shelfCode || ''
  editVisible.value = true
}

const confirmEdit = async () => {
  try {
    await updateExpress(editForm.id, editForm)
    ElMessage.success('修改成功')
    editVisible.value = false
    handleSearch()
  } catch (e) { /* handled by interceptor */ }
}

// 标记异常
const abnormalVisible = ref(false)
const abnormalReason = ref('')
const abnormalRowId = ref(null)
const handleAbnormal = async (row) => {
  abnormalRowId.value = row.id
  abnormalReason.value = ''
  abnormalVisible.value = true
}
const confirmAbnormal = async () => {
  if (!abnormalReason.value.trim()) {
    ElMessage.warning('请输入异常原因')
    return
  }
  try {
    await expressAbnormal(abnormalRowId.value, abnormalReason.value.trim())
    ElMessage.success('已标记为异常')
    abnormalVisible.value = false
    handleSearch()
  } catch (e) { /* handled by interceptor */ }
}

// 退回
const handleReturn = async (row) => {
  const { value: reason } = await ElMessageBox.prompt(
    `请输入退回原因`,
    '退回快递',
    { confirmButtonText: '确认退回', cancelButtonText: '取消', inputPlaceholder: '如：收件人拒收、地址错误等' }
  ).catch(() => null)
  if (!reason || !reason.trim()) return
  try {
    await expressReturn(row.id, reason.trim())
    ElMessage.success('退回成功')
    handleSearch()
  } catch (e) { /* handled by interceptor */ }
}

const handleExport = async () => {
  try {
    const res = await exportExpress({ ...query, pageSize: 99999 })
    const blob = new Blob([res], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = '快递记录导出.xlsx'
    a.click()
    window.URL.revokeObjectURL(url)
  } catch (e) { /* handled by interceptor */ }
}

onMounted(async () => {
  const [cRes, sRes] = await Promise.all([getCompanyList(), getShelfList()])
  companies.value = cRes.data || []
  shelves.value = sRes.data || []
  handleSearch()
})
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.query-form { margin-bottom: 15px; }
.timeout { color: #ef4444; font-weight: 600; }

/* ====== 操作列按钮组 ====== */
.action-cell {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
  flex-wrap: nowrap;
}
.act-btn {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 4px 10px;
  border: none;
  background: transparent;
  border-radius: 6px;
  cursor: pointer;
  font-size: 12px;
  font-weight: 500;
  white-space: nowrap;
  transition: all var(--transition-fast);
  line-height: 1.4;
}
.act-btn:hover {
  transform: translateY(-1px);
}
.act-view { color: #6366f1; }
.act-view:hover { background: #eef2ff; color: #4f46e5; }
.act-edit { color: #f59e0b; }
.act-edit:hover { background: #fffbeb; color: #d97706; }
.act-abnormal { color: #f59e0b; }
.act-abnormal:hover { background: #fffbeb; color: #d97706; }
.act-return { color: #64748b; }
.act-return:hover { background: #f1f5f9; color: #475569; }

/* ====== 详情弹窗 ====== */
.log-card { padding: 8px 12px; }
.log-header { display: flex; align-items: center; gap: 10px; margin-bottom: 4px; }
.log-operator { font-size: 12px; color: var(--color-text-muted); }
.log-desc { margin: 0; font-size: 13px; color: var(--color-text-secondary); }
</style>
