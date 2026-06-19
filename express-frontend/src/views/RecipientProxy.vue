<template>
  <div>
    <el-card>
      <template #header><span>帮人代取</span></template>
      <el-alert type="info" :closable="false" style="margin-bottom:15px">
        输入他人手机号，查询其待取快递并帮忙代取。代取记录将被标记为"代取"。
      </el-alert>
      <div style="display:flex;gap:10px;max-width:500px">
        <el-input
          v-model="phone"
          placeholder="请输入收件人手机号"
          size="large"
          clearable
          @keyup.enter="handleSearch"
        >
          <template #append>
            <el-button type="primary" @click="handleSearch" :loading="searching">查询</el-button>
          </template>
        </el-input>
      </div>

      <!-- 查询结果 -->
      <div v-if="results.length > 0" style="margin-top:20px">
        <div style="margin-bottom:10px;display:flex;justify-content:space-between;align-items:center">
          <span>手机号 <b>{{ phone }}</b> 共找到 <b>{{ results.length }}</b> 条待取快递</span>
          <el-button type="success" :disabled="selectedIds.length === 0" @click="handleBatchProxyPickup" :loading="picking">
            批量代取 ({{ selectedIds.length }})
          </el-button>
        </div>
        <el-table :data="results" style="width:100%" @selection-change="handleSelectionChange">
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
              <el-button type="success" size="small" @click="handleSingleProxyPickup(row)">代取</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { expressPendingByPhone, expressPickup, expressBatchPickup } from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'

const phone = ref('')
const searching = ref(false)
const picking = ref(false)
const results = ref([])
const selectedIds = ref([])

const handleSearch = async () => {
  if (!phone.value.trim()) return
  searching.value = true
  results.value = []
  selectedIds.value = []
  try {
    const res = await expressPendingByPhone(phone.value.trim())
    results.value = res.data || []
    if (results.value.length === 0) {
      ElMessage.info('该手机号没有待取快递')
    }
  } catch (e) { /* ignore */ }
  searching.value = false
}

const handleSelectionChange = (val) => {
  selectedIds.value = val.map(item => item.id)
}

const handleSingleProxyPickup = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确认帮人代取：${row.expressCompany} - ${row.trackingNumber}\n取件码：${row.pickupCode}\n收件人：${row.receiverName} (${row.receiverPhone})`,
      '确认代取',
      { confirmButtonText: '确认代取', cancelButtonText: '取消', type: 'warning' }
    )
  } catch { return }
  picking.value = true
  try {
    await expressPickup(row.trackingNumber)
    ElMessage.success('代取成功！')
    results.value = results.value.filter(item => item.id !== row.id)
  } catch (e) { /* error handled by interceptor */ }
  picking.value = false
}

const handleBatchProxyPickup = async () => {
  if (selectedIds.value.length === 0) return
  try {
    await ElMessageBox.confirm(
      `确认批量代取共 ${selectedIds.value.length} 件快递？（代取记录将被标记为"代取"）`,
      '批量代取确认',
      { confirmButtonText: '确认代取', cancelButtonText: '取消', type: 'warning' }
    )
  } catch { return }
  picking.value = true
  try {
    await expressBatchPickup(selectedIds.value)
    ElMessage.success(`批量代取成功！共 ${selectedIds.value.length} 条`)
    results.value = results.value.filter(item => !selectedIds.value.includes(item.id))
    selectedIds.value = []
  } catch (e) { /* error handled by interceptor */ }
  picking.value = false
}
</script>
