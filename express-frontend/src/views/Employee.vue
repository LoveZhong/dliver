<template>
  <div>
    <el-card>
      <template #header>
        <div class="card-header">
          <span>员工管理</span>
          <el-button v-if="isAdmin" type="primary" @click="handleAdd">新增员工</el-button>
        </div>
      </template>
      <el-table :data="tableData" style="width:100%" v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="账号" width="120" />
        <el-table-column prop="realName" label="姓名" width="120" />
        <el-table-column prop="phone" label="手机号" width="140" />
        <el-table-column prop="role" label="角色" width="110">
          <template #default="{ row }">
            <el-tag :type="roleTagType(row.role)" effect="dark">
              {{ roleLabel(row.role) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" :width="operationWidth" fixed="right" align="center">
          <template #default="{ row }">
            <!-- 自己的账号：只能编辑个人信息，不能禁用删除 -->
            <div class="action-cell" v-if="isSelf(row)">
              <button class="act-btn act-edit" @click="handleEdit(row)">
                <el-icon :size="13"><Edit /></el-icon>编辑
              </button>
              <span style="color:#94a3b8;font-size:12px">—</span>
            </div>
            <!-- 管理员账号：不能操作自己 -->
            <div class="action-cell" v-else-if="!canManage(row)">
              <span style="color:#94a3b8;font-size:12px">—</span>
            </div>
            <!-- 可管理的账号：显示完整操作 -->
            <div class="action-cell" v-else>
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

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑员工' : '新增员工'" width="500px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="80px">
        <el-form-item label="账号" prop="username">
          <el-input v-model="form.username" :disabled="isEdit" />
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
        <el-form-item label="角色" prop="role">
          <el-select v-model="form.role" style="width:100%" :disabled="isEdit">
            <!-- 系统只有一个管理员，新建账号只能为员工 -->
            <el-option label="驿站员工" value="STAFF" />
          </el-select>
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
import { ref, reactive, computed, onMounted } from 'vue'
import { getEmployeePage, createEmployee, updateEmployee, toggleEmployeeStatus, deleteEmployee } from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Edit, Delete, Lock, Unlock } from '@element-plus/icons-vue'

// 当前登录用户信息
const currentUser = JSON.parse(localStorage.getItem('user') || '{}')
const currentRole = currentUser.role || 'STAFF'
const currentUserId = currentUser.userId

// 是否为管理员
const isAdmin = computed(() => currentRole === 'ADMIN')

const loading = ref(false)
const tableData = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref(null)

// 操作列宽度：根据权限动态调整
const operationWidth = computed(() => {
  return isAdmin.value ? 200 : 160
})

const form = reactive({
  id: null,
  username: '',
  password: '',
  realName: '',
  phone: '',
  role: 'STAFF'
})

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }]
}

// 角色标签映射
const roleLabel = (role) => {
  const map = { 'ADMIN': '管理员', 'STAFF': '驿站员工' }
  return map[role] || role
}
const roleTagType = (role) => {
  const map = { 'ADMIN': 'warning', 'STAFF': '' }
  return map[role] || 'info'
}

// 判断是否为自己的账号
const isSelf = (row) => row.id === currentUserId

// 判断是否有权管理该账号
const canManage = (row) => {
  if (!isAdmin.value) return false
  // 管理员不能操作其他管理员账号（系统只有一个管理员）
  if ('ADMIN' === row.role) return false
  // 不能操作自己
  if (isSelf(row)) return false
  return true
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getEmployeePage({ page: page.value, pageSize: pageSize.value })
    tableData.value = res.data.records || []
    total.value = res.data.total || 0
  } finally { loading.value = false }
}

const handleAdd = () => {
  isEdit.value = false
  Object.assign(form, { id: null, username: '', password: '', realName: '', phone: '', role: 'STAFF' })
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
  // 编辑时非超管不能改角色
  if (isEdit.value && !isAdmin.value) {
    const original = tableData.value.find(t => t.id === form.id)
    if (original) form.role = original.role
  }
  if (isEdit.value) {
    await updateEmployee({ ...form })
    ElMessage.success('更新成功')
  } else {
    await createEmployee({ ...form })
    ElMessage.success('创建成功')
  }
  dialogVisible.value = false
  loadData()
}

const handleToggle = async (row) => {
  await toggleEmployeeStatus(row.id)
  ElMessage.success('操作成功')
  loadData()
}

const handleDelete = async (row) => {
  await ElMessageBox.confirm('确认删除该员工？', '提示', { type: 'warning' })
  await deleteEmployee(row.id)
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
