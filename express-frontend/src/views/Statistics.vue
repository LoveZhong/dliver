<template>
  <div>
    <!-- 顶部操作栏 -->
    <div style="margin-bottom:20px;display:flex;justify-content:flex-end;gap:10px" v-if="isAdmin">
      <el-button type="success" @click="handleExportReport">
        <el-icon style="margin-right:4px"><Download /></el-icon>导出统计报表
      </el-button>
    </div>

    <!-- 第一行：饼图 + 趋势图 -->
    <el-row :gutter="20">
      <el-col :span="12">
        <el-card>
          <template #header>快递公司占比</template>
          <div ref="pieChart" style="height:350px"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header>近7天入库/取件趋势</template>
          <div ref="trendChart" style="height:350px"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 第二行：员工工作量 -->
    <el-row :gutter="20" style="margin-top:20px">
      <el-col :span="24">
        <el-card>
          <template #header>员工工作量统计</template>
          <el-table :data="workload" style="width:100%" max-height="350">
            <el-table-column prop="name" label="员工" width="120" />
            <el-table-column prop="inboundCount" label="入库量" width="100" />
            <el-table-column prop="pickupCount" label="取件量" width="100" />
            <el-table-column prop="total" label="合计" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <!-- 第三行：操作日志（仅管理员） -->
    <el-row :gutter="20" style="margin-top:20px" v-if="isAdmin">
      <el-col :span="24">
        <el-card>
          <template #header>操作日志</template>
          <el-table :data="logs" style="width:100%" max-height="400">
            <el-table-column prop="id" label="ID" width="80" />
            <el-table-column prop="operatorName" label="操作人" width="120" />
            <el-table-column prop="operationType" label="操作类型" width="120" />
            <el-table-column prop="description" label="描述" show-overflow-tooltip />
            <el-table-column prop="createTime" label="时间" width="180" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { getCompanyPie, getEmployeeWorkload, getOperationLogs, getTrendData, exportStatisticsReport } from '../api'
import * as echarts from 'echarts'
import { Download } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const workload = ref([])
const logs = ref([])
const pieChart = ref(null)
const trendChart = ref(null)
const isAdmin = ref(false)
let pieInstance = null
let trendInstance = null

onMounted(async () => {
  const user = JSON.parse(localStorage.getItem('user') || '{}')
  isAdmin.value = user.role === 'ADMIN'

  const promises = [getCompanyPie(), getEmployeeWorkload(), getTrendData(7)]
  if (isAdmin.value) {
    promises.push(getOperationLogs(50))
  }

  const results = await Promise.all(promises)
  const pieRes = results[0]
  const wlRes = results[1]
  const trendRes = results[2]
  const logRes = isAdmin.value ? results[3] : null

  workload.value = wlRes.data || []
  logs.value = logRes ? (logRes.data || []) : []

  await nextTick()

  // 饼图
  if (pieChart.value) {
    pieInstance = echarts.init(pieChart.value)
    const pieData = (pieRes.data || []).map(item => ({ name: item.name, value: item.value }))
    pieInstance.setOption({
      tooltip: { trigger: 'item' },
      legend: { orient: 'vertical', right: 10, top: 'center' },
      series: [{
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['40%', '50%'],
        data: pieData,
        emphasis: { itemStyle: { shadowBlur: 10, shadowOffsetX: 0, shadowColor: 'rgba(0,0,0,0.5)' } }
      }]
    })
  }

  // 趋势折线图（双Y轴）
  if (trendChart.value) {
    trendInstance = echarts.init(trendChart.value)
    const tData = trendRes.data || {}
    trendInstance.setOption({
      tooltip: { trigger: 'axis' },
      legend: { data: ['入库量', '取件量'], bottom: 0 },
      grid: { left: '3%', right: '4%', bottom: '15%', containLabel: true },
      xAxis: { type: 'category', data: tData.dates || [], boundaryGap: false },
      yAxis: [
        { type: 'value', name: '入库量', position: 'left', minInterval: 1 },
        { type: 'value', name: '取件量', position: 'right', minInterval: 1 }
      ],
      series: [
        {
          name: '入库量',
          type: 'line',
          smooth: true,
          data: tData.inbound || [],
          areaStyle: { opacity: 0.15 },
          itemStyle: { color: '#409EFF' },
          lineStyle: { width: 2 }
        },
        {
          name: '取件量',
          type: 'line',
          smooth: true,
          yAxisIndex: 1,
          data: tData.pickup || [],
          areaStyle: { opacity: 0.15 },
          itemStyle: { color: '#67C23A' },
          lineStyle: { width: 2 }
        }
      ]
    })
  }
})

onUnmounted(() => {
  if (pieInstance) { pieInstance.dispose(); pieInstance = null }
  if (trendInstance) { trendInstance.dispose(); trendInstance = null }
})

const handleExportReport = async () => {
  try {
    const res = await exportStatisticsReport()
    const blob = new Blob([res], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = '统计报表.xlsx'
    a.click()
    window.URL.revokeObjectURL(url)
    ElMessage.success('统计报表导出成功')
  } catch (e) { /* handled by interceptor */ }
}
</script>
