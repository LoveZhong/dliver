<template>
  <div>
    <el-card>
      <template #header>
        <span>快递取件</span>
      </template>
      <div class="pickup-input">
        <el-radio-group v-model="searchType" style="margin-bottom:10px">
          <el-radio-button value="code">单号/取件码</el-radio-button>
          <el-radio-button value="phone">手机号（批量）</el-radio-button>
        </el-radio-group>
        <div style="display:flex;gap:10px">
          <el-input
            v-model="identifier"
            :placeholder="searchType === 'code' ? '请输入取件码或快递单号' : '请输入收件人手机号'"
            size="large"
            clearable
            @keyup.enter="handleSearch"
          >
            <template #append>
              <el-button type="primary" @click="handleSearch" :loading="searching">查询</el-button>
            </template>
          </el-input>
        </div>
      </div>

      <!-- 单号查询结果 -->
      <div v-if="currentRecord && searchType === 'code'" style="margin-top:20px">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="快递单号">{{ currentRecord.trackingNumber }}</el-descriptions-item>
          <el-descriptions-item label="快递公司">{{ currentRecord.expressCompany }}</el-descriptions-item>
          <el-descriptions-item label="收件人">{{ currentRecord.receiverName }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ currentRecord.receiverPhone }}</el-descriptions-item>
          <el-descriptions-item label="取件码">
            <el-tag type="warning" size="large">{{ currentRecord.pickupCode }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="货架号">{{ currentRecord.shelfCode }}</el-descriptions-item>
          <el-descriptions-item label="入库时间">{{ currentRecord.inboundTime }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="currentRecord.status === 'PENDING' ? 'primary' : 'danger'">
              {{ currentRecord.status === 'PENDING' ? '待取' : currentRecord.status }}
            </el-tag>
          </el-descriptions-item>
        </el-descriptions>
        <div class="action-buttons" style="margin-top:15px">
          <el-button type="success" @click="handleSinglePickup" :loading="picking">确认取件</el-button>
          <el-button type="warning" @click="showAbnormalDialog">标记异常</el-button>
          <el-button type="danger" @click="showReturnDialog">退回处理</el-button>
        </div>
      </div>

      <!-- 手机号查询结果 -->
      <div v-if="phoneResults.length > 0 && searchType === 'phone'" style="margin-top:20px">
        <div style="margin-bottom:10px;display:flex;justify-content:space-between;align-items:center">
          <span>共找到 <b>{{ phoneResults.length }}</b> 条待取快递</span>
          <el-button type="success" :disabled="selectedIds.length === 0" @click="handleBatchPickup" :loading="picking">
            批量取件 ({{ selectedIds.length }})
          </el-button>
        </div>
        <el-table :data="phoneResults" style="width:100%" @selection-change="handlePhoneSelection">
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column label="取件码" width="110" align="center">
            <template #default="{ row }"><el-tag type="warning">{{ row.pickupCode }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="trackingNumber" label="快递单号" width="160" align="left" />
          <el-table-column prop="expressCompany" label="快递公司" width="100" />
          <el-table-column prop="receiverName" label="收件人" width="100" />
          <el-table-column prop="shelfCode" label="货架" width="100" align="center" />
          <el-table-column prop="inboundTime" label="入库时间" width="180" align="right" />
          <el-table-column label="操作" width="100" align="center">
            <template #default="{ row }">
              <el-button type="success" size="small" @click="handleSingleById(row)">取件</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-card>

    <el-card style="margin-top:20px">
      <template #header>今日取件记录</template>
      <el-table :data="recentPickups" style="width:100%">
        <el-table-column prop="trackingNumber" label="快递单号" width="160" align="left" />
        <el-table-column prop="receiverName" label="收件人" width="100" />
        <el-table-column prop="pickupCode" label="取件码" width="100" align="center" />
        <el-table-column prop="pickupTime" label="取件时间" width="180" align="right" />
        <el-table-column prop="pickupOperatorName" label="操作人" width="100" />
      </el-table>
    </el-card>

    <el-dialog v-model="abnormalVisible" title="异常处理" width="400px">
      <el-input v-model="abnormalReason" placeholder="请输入异常原因" type="textarea" :rows="3" />
      <template #footer>
        <el-button @click="abnormalVisible = false">取消</el-button>
        <el-button type="primary" @click="handleAbnormal">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="returnVisible" title="退回处理" width="400px">
      <el-input v-model="returnReason" placeholder="请输入退回原因" type="textarea" :rows="3" />
      <template #footer>
        <el-button @click="returnVisible = false">取消</el-button>
        <el-button type="primary" @click="handleReturn">确定退回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { expressPickup, expressLookup, expressBatchPickup, expressPendingByPhone, expressAbnormal, expressReturn, queryExpress } from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'

const searchType = ref('code')
const identifier = ref('')
const searching = ref(false)
const picking = ref(false)
const currentRecord = ref(null)
const phoneResults = ref([])
const selectedIds = ref([])
const recentPickups = ref([])
const abnormalVisible = ref(false)
const abnormalReason = ref('')
const returnVisible = ref(false)
const returnReason = ref('')

const handleSearch = async () => {
  if (!identifier.value.trim()) return
  searching.value = true
  currentRecord.value = null
  phoneResults.value = []
  selectedIds.value = []

  try {
    if (searchType.value === 'code') {
      // 按单号/取件码查询 → 先查询显示，再确认取件
      const res = await expressLookup(identifier.value.trim())
      currentRecord.value = res.data
    } else {
      // 按手机号查询 → 显示待取件列表
      const res = await expressPendingByPhone(identifier.value.trim())
      phoneResults.value = res.data || []
      if (phoneResults.value.length === 0) {
        ElMessage.info('该手机号没有待取快递')
      }
    }
  } catch (e) {
    // error handled by interceptor
  } finally {
    searching.value = false
  }
}

const handlePhoneSelection = (val) => {
  selectedIds.value = val.map(item => item.id)
}

const handleSinglePickup = async () => {
  if (!currentRecord.value) return
  try {
    await ElMessageBox.confirm(
      `确认取件（代取）：${currentRecord.value.expressCompany} - ${currentRecord.value.trackingNumber}\n取件码：${currentRecord.value.pickupCode}\n收件人：${currentRecord.value.receiverName}`,
      '确认代取',
      { confirmButtonText: '确认取件', cancelButtonText: '取消', type: 'warning' }
    )
  } catch { return }
  picking.value = true
  try {
    await expressPickup(currentRecord.value.trackingNumber)
    ElMessage.success('取件成功！')
    identifier.value = ''
    currentRecord.value = null
    loadRecent()
  } catch (e) { /* error handled by interceptor */ }
  picking.value = false
}

const handleSingleById = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确认取件（代取）：${row.expressCompany} - ${row.trackingNumber}\n取件码：${row.pickupCode}\n收件人：${row.receiverName}`,
      '确认代取',
      { confirmButtonText: '确认取件', cancelButtonText: '取消', type: 'warning' }
    )
  } catch { return }
  picking.value = true
  try {
    // 通过快递单号进行取件（单条取件API接受单号/取件码）
    await expressPickup(row.trackingNumber)
    ElMessage.success('取件成功！')
    phoneResults.value = phoneResults.value.filter(item => item.id !== row.id)
    loadRecent()
  } catch (e) { /* error handled by interceptor */ }
  picking.value = false
}

const handleBatchPickup = async () => {
  if (selectedIds.value.length === 0) return
  try {
    await ElMessageBox.confirm(
      `确认批量代取共 ${selectedIds.value.length} 件快递？`,
      '批量取件确认',
      { confirmButtonText: '确认取件', cancelButtonText: '取消', type: 'warning' }
    )
  } catch { return }
  picking.value = true
  try {
    await expressBatchPickup(selectedIds.value)
    ElMessage.success(`批量取件成功！共 ${selectedIds.value.length} 条`)
    identifier.value = ''
    phoneResults.value = []
    selectedIds.value = []
    loadRecent()
  } catch (e) { /* error handled by interceptor */ }
  picking.value = false
}

const showAbnormalDialog = () => {
  abnormalReason.value = ''
  abnormalVisible.value = true
}

const handleAbnormal = async () => {
  if (!abnormalReason.value) return
  await expressAbnormal(currentRecord.value.id, abnormalReason.value)
  ElMessage.success('已标记为异常')
  abnormalVisible.value = false
  currentRecord.value = null
  loadRecent()
}

const showReturnDialog = () => {
  returnReason.value = ''
  returnVisible.value = true
}

const handleReturn = async () => {
  if (!returnReason.value) return
  await expressReturn(currentRecord.value.id, returnReason.value)
  ElMessage.success('已退回')
  returnVisible.value = false
  currentRecord.value = null
  loadRecent()
}

const loadRecent = async () => {
  const today = new Date().toISOString().split('T')[0]
  const res = await queryExpress({ pageSize: 20, status: 'PICKED', startDate: today, endDate: today })
  recentPickups.value = res.data.records || []
}

onMounted(loadRecent)
</script>

<style scoped>
.pickup-input { max-width: 600px; }
.action-buttons { display: flex; gap: 10px; }
</style>