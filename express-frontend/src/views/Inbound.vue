<template>
  <div>
    <el-card>
      <template #header>
        <div class="card-header">
          <span>快递入库</span>
          <div>
            <el-upload
              :action="''"
              :auto-upload="false"
              :show-file-list="false"
              :on-change="handleFileChange"
              accept=".xlsx,.xls"
              style="display:inline-block;margin-right:10px"
            >
              <el-button type="success">Excel批量导入</el-button>
            </el-upload>
            <el-button type="primary" @click="handleAdd">单条录入</el-button>
          </div>
        </div>
      </template>

      <el-table :data="recentRecords" style="width:100%" v-loading="loading">
        <el-table-column prop="trackingNumber" label="快递单号" width="160" align="left" />
        <el-table-column prop="expressCompany" label="快递公司" width="120" />
        <el-table-column prop="receiverName" label="收件人" width="100" />
        <el-table-column prop="receiverPhone" label="手机号" width="140" align="right" />
        <el-table-column prop="pickupCode" label="取件码" width="100" align="center">
          <template #default="{ row }">
            <el-tag type="warning">{{ row.pickupCode }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="shelfCode" label="货架号" width="100" align="center" />
        <el-table-column prop="status" label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'PENDING' ? 'primary' : 'info'">
              {{ row.status === 'PENDING' ? '待取' : row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="inboundTime" label="入库时间" width="180" align="right" />
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" title="快递入库" width="550px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="110px">
        <el-form-item label="快递单号" prop="trackingNumber">
          <el-input v-model="form.trackingNumber" placeholder="请输入快递单号" @blur="handleTrackingBlur" />
        </el-form-item>
        <el-form-item label="快递公司" prop="expressCompany">
          <el-select v-model="form.expressCompany" style="width:100%" filterable allow-create placeholder="选择快递公司">
            <el-option v-for="c in companies" :key="c.name" :label="c.name" :value="c.name" />
          </el-select>
        </el-form-item>
        <el-form-item label="收件人姓名" prop="receiverName">
          <el-input v-model="form.receiverName" />
        </el-form-item>
        <el-form-item label="收件人手机" prop="receiverPhone">
          <el-input v-model="form.receiverPhone" placeholder="用于关联取件人账号" />
        </el-form-item>
        <el-form-item label="货架位置" prop="shelfCode">
          <el-select v-model="form.shelfCode" style="width:100%" filterable allow-create placeholder="留空自动分配最优货架">
            <el-option v-for="s in shelves" :key="s.shelfCode" :label="s.shelfCode + (s.shelfCode === recommendedShelf ? ' (推荐)' : '')" :value="s.shelfCode" />
          </el-select>
          <div v-if="recommendedShelf && !form.shelfCode" style="color:#909399;font-size:12px;margin-top:4px">
            智能推荐：{{ recommendedShelf }} （当前待取件最少的货架）
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定入库</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { expressInbound, expressInboundCheck, batchImport, queryExpress, getCompanyList, getShelfList } from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref(null)
const recentRecords = ref([])
const companies = ref([])
const shelves = ref([])
const recommendedShelf = ref('')
const duplicateWarning = ref('')

const form = reactive({
  trackingNumber: '',
  expressCompany: '',
  receiverName: '',
  receiverPhone: '',
  shelfCode: ''
})

const rules = {
  trackingNumber: [{ required: true, message: '请输入快递单号', trigger: 'blur' }],
  expressCompany: [{ required: true, message: '请选择快递公司', trigger: 'blur' }],
  receiverPhone: [{ required: true, message: '请输入手机号', trigger: 'blur' }]
}

const loadRecent = async () => {
  const res = await queryExpress({ pageSize: 20, status: 'PENDING' })
  recentRecords.value = res.data.records || []
}

// 加载智能推荐的货架
const loadRecommendedShelf = async () => {
  try {
    const res = await expressInboundCheck({})
    if (res.data && res.data.recommendedShelf) {
      recommendedShelf.value = res.data.recommendedShelf
    }
  } catch (e) { /* ignore */ }
}

// 单号失焦时触发查重
const handleTrackingBlur = async () => {
  if (!form.trackingNumber.trim()) return
  try {
    const res = await expressInboundCheck({ trackingNumber: form.trackingNumber.trim() })
    if (res.data && !res.data.canInbound && res.data.warnings && res.data.warnings.length > 0) {
      duplicateWarning.value = res.data.warnings[0]
    } else {
      duplicateWarning.value = ''
    }
    // 更新推荐货架
    if (res.data && res.data.recommendedShelf) {
      recommendedShelf.value = res.data.recommendedShelf
    }
  } catch (e) { /* ignore */ }
}

const handleAdd = () => {
  Object.assign(form, { trackingNumber: '', expressCompany: '', receiverName: '', receiverPhone: '', shelfCode: '' })
  duplicateWarning.value = ''
  loadRecommendedShelf()
  dialogVisible.value = true
}

const handleSubmit = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  // 如果有查重警告，让用户确认
  if (duplicateWarning.value) {
    try {
      await ElMessageBox.confirm(
        duplicateWarning.value + '\n是否继续入库？',
        '重复提醒',
        { confirmButtonText: '强制入库', cancelButtonText: '取消', type: 'warning' }
      )
    } catch {
      return
    }
  }

  submitting.value = true
  try {
    await expressInbound({ ...form })
    ElMessage.success('入库成功，已自动分配货架：' + (form.shelfCode || recommendedShelf.value || '系统默认'))
    dialogVisible.value = false
    loadRecent()
  } catch (e) {
    // 后端返回的禁用/错误信息由拦截器处理
  } finally {
    submitting.value = false
  }
}

const handleFileChange = async (file) => {
  // 文件类型校验
  const ext = file.name.substring(file.name.lastIndexOf('.')).toLowerCase()
  if (!['.xlsx', '.xls'].includes(ext)) {
    ElMessage.error('请选择Excel文件（.xlsx 或 .xls）')
    return
  }
  try {
    const formData = new FormData()
    formData.append('file', file.raw)
    loading.value = true
    const res = await batchImport(formData)
    ElMessage.success(`成功导入 ${res.data ? '数据' : ''}，请查看下方列表`)
    // 刷新列表
    loadRecent()
  } catch (e) {
    console.error('批量导入失败:', e)
    ElMessage.error(e.message || '导入失败，请检查文件格式或取件人状态')
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  loadRecent()
  const [cRes, sRes] = await Promise.all([getCompanyList(), getShelfList()])
  companies.value = cRes.data || []
  shelves.value = sRes.data || []
  loadRecommendedShelf()
})
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
</style>
