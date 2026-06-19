<template>
  <div>
    <el-card>
      <template #header>
        <div class="card-header">
          <span>取件人管理</span>
          <el-button type="primary" @click="handleAdd">新增取件人</el-button>
        </div>
      </template>
      <el-table :data="tableData" style="width:100%" v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="账号（手机号）" width="150" />
        <el-table-column prop="realName" label="姓名" width="120" />
        <el-table-column prop="phone" label="手机号" width="140" />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="180" fixed="right" align="center">
          <template #default="{ row }">
            <div class="action-cell">
              <button class="act-btn act-edit" @click="handleEdit(row)">
                <el-icon :size="13"><Edit /></el-icon>编辑
              </button>
              <button :class="['act-btn', row.status === 1 ? 'act-disable' : 'act-enable']" @click="handleToggle(row)">
                <el-icon :size="13"><component :is="row.status === 1 ? 'Lock' : 'Unlock'" /></el-icon>
                {{ row.status === 1 ? '禁用' : '启用' }}
              </button>
              <button class="act-btn act-del" @click="handleDelete(row)">
                <el-icon :size="13"><Delete /></el-icon>删除
              </button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="loadData"
        style="margin-top:20px;justify-content:flex-end"
      />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑取件人' : '新增取件人'" width="500px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="80px">
        <el-form-item label="账号" prop="username">
          <el-input v-model="form.username" :disabled="isEdit" placeholder="手机号作为登录账号" />
        </el-form-item>
        <el-form-item label="密码" :prop="isEdit ? '' : 'password'">
          <el-input v-model="form.password" type="password" :placeholder="isEdit ? '留空则不修改' : '请输入密码'" />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="form.realName" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getRecipientPage, createRecipient, updateRecipient, toggleRecipientStatus, deleteRecipient } from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Edit, Delete, Lock, Unlock } from '@element-plus/icons-vue'

const loading = ref(false)
const tableData = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref(null)

const form = reactive({
  id: null,
  username: '',
  password: '',
  realName: '',
  phone: ''
})

const rules = {
  username: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { pattern: /^\d{11}$/, message: '请输入11位手机号', trigger: 'blur' }
  ],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^\d{11}$/, message: '请输入11位手机号', trigger: 'blur' }
  ]
}

const loadData = async () => {
  loading.value = true
  const res = await getRecipientPage({ page: page.value, pageSize: pageSize.value })
  tableData.value = res.data.records
  total.value = res.data.total
  loading.value = false
}

const handleAdd = () => {
  isEdit.value = false
  Object.assign(form, { id: null, username: '', password: '', realName: '', phone: '' })
  dialogVisible.value = true
}

const handleEdit = (row) => {
  isEdit.value = true
  Object.assign(form, { ...row, password: '' })
  dialogVisible.value = true
}

const handleSubmit = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (isEdit.value) {
    await updateRecipient({ ...form })
    ElMessage.success('更新成功')
  } else {
    await createRecipient({ ...form })
    ElMessage.success('创建成功')
  }
  dialogVisible.value = false
  loadData()
}

const handleToggle = async (row) => {
  await toggleRecipientStatus(row.id)
  ElMessage.success('操作成功')
  loadData()
}

const handleDelete = async (row) => {
  await ElMessageBox.confirm('确认删除该取件人？', '提示', { type: 'warning' })
  await deleteRecipient(row.id)
  ElMessage.success('删除成功')
  loadData()
}

onMounted(loadData)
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
.act-disable { color: #f59e0b; }
.act-disable:hover { background: #fffbeb; color: #d97706; }
.act-enable { color: #10b981; }
.act-enable:hover { background: #ecfdf5; color: #059669; }
.act-del { color: #ef4444; }
.act-del:hover { background: #fef2f2; color: #dc2626; }
</style>