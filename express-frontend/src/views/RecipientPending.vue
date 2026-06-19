<template>
  <div>
    <el-card>
      <template #header>
        <div class="card-header">
          <span>我的待取快递</span>
          <div>
            <el-button type="success" :disabled="selectedIds.length === 0" @click="handleBatchPickup" :loading="picking">
              批量取件 ({{ selectedIds.length }})
            </el-button>
          </div>
        </div>
      </template>
      <el-table :data="tableData" style="width:100%" v-loading="loading" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="取件码" width="120" align="center">
          <template #default="{ row }">
            <el-tag type="warning" size="large" style="font-size:16px;cursor:pointer" @click="copyCode(row.pickupCode)">
              {{ row.pickupCode }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="trackingNumber" label="快递单号" width="160" align="left" />
        <el-table-column prop="expressCompany" label="快递公司" width="100" />
        <el-table-column prop="receiverName" label="收件人" width="100" />
        <el-table-column prop="receiverPhone" label="手机号" width="130" align="right" />
        <el-table-column prop="shelfCode" label="货架位置" width="100" align="center" />
        <el-table-column label="入库时间" width="160" align="right">
          <template #default="{ row }">
            {{ row.inboundTime }}
            <el-tag v-if="isTimeout(row.inboundTime)" type="danger" size="small" style="margin-left:5px">超时</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" align="center">
          <template #default="{ row }">
            <el-button type="success" size="small" @click="handleSelfPickup(row)">取件</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { expressMyPending, expressSelfPickup, expressBatchSelfPickup } from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const picking = ref(false)
const tableData = ref([])
const selectedIds = ref([])

const isTimeout = (inboundTime) => {
  const now = new Date()
  const diff = now - new Date(inboundTime)
  return diff > 7 * 24 * 60 * 60 * 1000
}

const copyCode = (code) => {
  navigator.clipboard.writeText(code).then(() => {
    ElMessage.success('取件码已复制: ' + code)
  }).catch(() => {
    ElMessage.success('取件码: ' + code)
  })
}

const handleSelectionChange = (val) => {
  selectedIds.value = val.map(item => item.id)
}

const handleSelfPickup = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确认取件：${row.expressCompany} - ${row.trackingNumber}\n取件码：${row.pickupCode}\n收件人：${row.receiverName}`,
      '确认取件',
      { confirmButtonText: '确认取件', cancelButtonText: '取消', type: 'info' }
    )
  } catch { return }
  picking.value = true
  try {
    await expressSelfPickup(row.trackingNumber)
    ElMessage.success('取件成功！')
    tableData.value = tableData.value.filter(item => item.id !== row.id)
  } catch (e) { /* error handled by interceptor */ }
  picking.value = false
}

const handleBatchPickup = async () => {
  if (selectedIds.value.length === 0) return
  try {
    await ElMessageBox.confirm(
      `确认批量取件共 ${selectedIds.value.length} 件快递？`,
      '批量取件确认',
      { confirmButtonText: '确认取件', cancelButtonText: '取消', type: 'warning' }
    )
  } catch { return }
  picking.value = true
  try {
    await expressBatchSelfPickup(selectedIds.value)
    ElMessage.success(`批量取件成功！共 ${selectedIds.value.length} 条`)
    tableData.value = tableData.value.filter(item => !selectedIds.value.includes(item.id))
    selectedIds.value = []
  } catch (e) { /* error handled by interceptor */ }
  picking.value = false
}

onMounted(async () => {
  loading.value = true
  try {
    const res = await expressMyPending()
    tableData.value = res.data || []
  } catch (e) { /* ignore */ }
  loading.value = false
})
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
</style>