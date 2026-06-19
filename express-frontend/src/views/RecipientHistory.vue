<template>
  <div>
    <el-card>
      <template #header>
        <div class="card-header">
          <span>我的历史取件</span>
          <span style="color:#909399;font-size:13px">共 {{ total }} 条记录</span>
        </div>
      </template>

      <!-- 空状态 -->
      <el-empty v-if="!loading && allData.length === 0" description="暂无取件记录">
        <template #image>
          <div style="font-size:50px;">📦</div>
        </template>
      </el-empty>

      <el-table :data="pagedData" style="width:100%" v-loading="loading" v-else>
        <el-table-column prop="trackingNumber" label="快递单号" width="160" align="left" />
        <el-table-column prop="expressCompany" label="快递公司" width="100" />
        <el-table-column prop="pickupTime" label="取件时间" width="180" align="right" />
        <el-table-column label="取件方式" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="row.proxyEmployeeName ? 'warning' : 'success'">
              {{ row.proxyEmployeeName ? '代取' : '本人取件' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="proxyEmployeeName" label="代取人" width="100" align="center">
          <template #default="{ row }">
            {{ row.proxyEmployeeName || '-' }}
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <el-pagination
        v-if="total > pageSize"
        v-model:current-page="currentPage"
        :page-size="pageSize"
        :total="total"
        layout="prev, pager, next"
        style="margin-top:16px;justify-content:flex-end"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { expressMyHistory } from '../api'

const loading = ref(false)
const allData = ref([])
const currentPage = ref(1)
const pageSize = 10

const total = computed(() => allData.value.length)
const pagedData = computed(() => {
  const start = (currentPage.value - 1) * pageSize
  return allData.value.slice(start, start + pageSize)
})

onMounted(async () => {
  loading.value = true
  try {
    const res = await expressMyHistory()
    allData.value = res.data || []
  } catch (e) { /* error handled by interceptor */ }
  loading.value = false
})
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
</style>
