<template>
  <div class="login-page">
    <!-- 左侧装饰区 -->
    <div class="login-left">
      <div class="left-content">
        <div class="brand">
          <div class="brand-icon">
            <svg viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg">
              <rect x="4" y="8" width="40" height="32" rx="3" stroke="white" stroke-width="2.5" fill="none"/>
              <path d="M24 20L14 26H34L24 20Z" stroke="white" stroke-width="2" stroke-linejoin="round"/>
              <path d="M14 26V34H34V26" stroke="white" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
              <circle cx="36" cy="16" r="6" fill="#fbbf24" stroke="white" stroke-width="2"/>
              <path d="M34 16L38 18L36 13L38 12L34 16Z" fill="white"/>
            </svg>
          </div>
          <h1>Express Station</h1>
          <p>智能快递驿站管理系统</p>
        </div>

        <!-- 装饰性浮动元素 -->
        <div class="float-shapes">
          <div class="shape shape-1"></div>
          <div class="shape shape-2"></div>
          <div class="shape shape-3"></div>
        </div>

        <div class="feature-list">
          <div class="feature-item">
            <span class="feature-dot"></span>
            <span>智能入库 · 自动分配货架</span>
          </div>
          <div class="feature-item">
            <span class="feature-dot"></span>
            <span>多角色权限 · 安全可靠</span>
          </div>
          <div class="feature-item">
            <span class="feature-dot"></span>
            <span>数据可视化 · 高效管理</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 右侧登录表单 -->
    <div class="login-right">
      <div class="login-form-wrapper">
        <div class="form-header">
          <h2>欢迎回来</h2>
          <p>请登录您的账号以继续</p>
        </div>

        <el-form :model="form" :rules="rules" ref="formRef" label-width="0" size="large">
          <el-form-item prop="username">
            <el-input
              v-model="form.username"
              placeholder="请输入手机号/账号"
              prefix-icon="User"
            />
          </el-form-item>
          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              prefix-icon="Lock"
              show-password
              @keyup.enter="handleLogin"
            />
          </el-form-item>
          <el-form-item>
            <el-button
              type="primary"
              :loading="loading"
              style="width:100%;height:46px;font-size:16px;letter-spacing:2px"
              @click="handleLogin"
            >
              {{ loading ? '登录中...' : '登 录' }}
            </el-button>
          </el-form-item>
        </el-form>

        <div class="login-footer">
          <div class="footer-links">
            <a @click="$router.push('/register')">立即注册</a>
            <span class="divider">|</span>
            <a @click="$router.push('/forgot-password')">忘记密码？</a>
          </div>
        </div>
      </div>
    </div>

    <!-- 角色选择弹窗 — 当同一账号存在多个角色时弹出 -->
    <el-dialog
      v-model="roleDialogVisible"
      title="选择登录身份"
      width="400px"
      :close-on-click-modal="false"
      :close-on-press-escape="false"
      :show-close="false"
      center
      append-to-body
    >
      <p class="role-dialog-desc">您的账号同时拥有以下身份，请选择本次登录使用的角色：</p>
      <div class="role-options">
        <div
          v-for="role in availableRoles"
          :key="role"
          class="role-option-card"
          :class="{ selected: selectedLoginRole === role }"
          @click="selectedLoginRole = role"
        >
          <span class="role-option-icon">{{ role === 'ADMIN' || role === 'STAFF' ? '&#128188;' : '&#128100;' }}</span>
          <span class="role-option-label">{{ roleLabel(role) }}</span>
          <span class="role-option-check" v-if="selectedLoginRole === role">&#10003;</span>
        </div>
      </div>
      <template #footer>
        <el-button @click="cancelRoleSelect">取消</el-button>
        <el-button type="primary" :loading="loading" @click="confirmRoleSelect">确认登录</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { login } from '../api'
import { ElMessage } from 'element-plus'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)
const form = reactive({
  username: '',
  password: ''
})

// 角色选择相关状态
const roleDialogVisible = ref(false)
const availableRoles = ref([])
const selectedLoginRole = ref('')

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

// 角色中文标签映射
const roleLabel = (role) => {
  const map = {
    'ADMIN': '管理员',
    'STAFF': '员工',
    'PICKUP_USER': '取件人'
  }
  return map[role] || role
}

// 取消角色选择
const cancelRoleSelect = () => {
  roleDialogVisible.value = false
  availableRoles.value = []
  selectedLoginRole.value = ''
}

// 确认角色选择后重新登录
const confirmRoleSelect = async () => {
  if (!selectedLoginRole.value) {
    ElMessage.warning('请选择一个角色')
    return
  }
  loading.value = true
  try {
    const res = await login({
      username: form.username,
      password: form.password,
      selectedRole: selectedLoginRole.value
    })
    localStorage.setItem('token', res.data.token)
    localStorage.setItem('user', JSON.stringify(res.data))
    ElMessage.success('登录成功')
    if (res.data.role === 'PICKUP_USER') {
      router.push('/recipient/dashboard')
    } else {
      router.push('/dashboard')
    }
  } catch (e) { /* handled by interceptor */ }
  finally {
    loading.value = false
    roleDialogVisible.value = false
  }
}

const handleLogin = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const res = await login(form)
    // 判断后端返回是否需要选择角色
    if (res.data.needSelectRole) {
      // 需要选择角色，弹出选择框
      availableRoles.value = res.data.availableRoles || []
      selectedLoginRole.value = ''
      roleDialogVisible.value = true
      return
    }
    // 正常登录，直接跳转
    localStorage.setItem('token', res.data.token)
    localStorage.setItem('user', JSON.stringify(res.data))
    ElMessage.success('登录成功')
    if (res.data.role === 'PICKUP_USER') {
      router.push('/recipient/dashboard')
    } else {
      router.push('/dashboard')
    }
  } catch (e) { /* handled by interceptor */ }
  finally { loading.value = false }
}
</script>

<style scoped>
.login-page {
  display: flex;
  height: 100vh;
  overflow: hidden;
}

/* ====== 左侧装饰区域 ====== */
.login-left {
  width: 52%;
  background: linear-gradient(145deg, #1e1b4b 0%, #312e81 30%, #4338ca 60%, #6366f1 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  overflow: hidden;
}

.left-content {
  position: relative;
  z-index: 2;
  padding: 60px;
  color: #fff;
}

.brand-icon {
  width: 72px;
  height: 72px;
  margin-bottom: 28px;
}
.brand-icon svg {
  width: 100%;
  height: 100%;
  filter: drop-shadow(0 4px 12px rgba(255,255,255,0.15));
}

.brand h1 {
  font-size: 36px;
  font-weight: 700;
  letter-spacing: 1px;
  margin-bottom: 10px;
  background: linear-gradient(135deg, #fff, #c7d2fe);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.brand p {
  font-size: 16px;
  opacity: 0.75;
  letter-spacing: 2px;
  margin-bottom: 50px;
}

/* 浮动装饰形状 */
.float-shapes .shape {
  position: absolute;
  border-radius: 50%;
  opacity: 0.08;
  animation: float 8s ease-in-out infinite;
}
.shape-1 {
  width: 300px; height: 300px;
  top: -80px; right: -80px;
  background: #fff;
  animation-delay: 0s;
}
.shape-2 {
  width: 200px; height: 200px;
  bottom: -40px; left: -40px;
  background: #a78bfa;
  animation-delay: -3s;
}
.shape-3 {
  width: 120px; height: 120px;
  top: 50%; right: 30%;
  background: #fbbf24;
  animation-delay: -5s;
}

@keyframes float {
  0%, 100% { transform: translateY(0) rotate(0deg); }
  50% { transform: translateY(-25px) rotate(5deg); }
}

.feature-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}
.feature-item {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 15px;
  opacity: 0.85;
  transition: opacity var(--transition-normal);
}
.feature-item:hover { opacity: 1; }

.feature-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: linear-gradient(135deg, #fbbf24, #f59e0b);
  box-shadow: 0 0 12px rgba(251,191,36,0.5);
  flex-shrink: 0;
}

/* ====== 右侧表单区域 ====== */
.login-right {
  width: 48%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fafbff;
  position: relative;
}

.login-right::before {
  content: '';
  position: absolute;
  top: 0; left: 0;
  width: 1px;
  height: 100%;
  background: linear-gradient(to bottom, transparent, rgba(99,102,241,0.2), transparent);
}

.login-form-wrapper {
  width: 380px;
  padding: 20px;
}

.form-header {
  margin-bottom: 36px;
}
.form-header h2 {
  font-size: 28px;
  font-weight: 700;
  color: var(--color-text);
  margin-bottom: 8px;
  letter-spacing: 0.5px;
}
.form-header p {
  color: var(--color-text-muted);
  font-size: 14px;
}

.login-footer {
  text-align: center;
  margin-top: 28px;
}
.footer-links {
  margin-top: 14px;
  font-size: 13px;
  color: var(--color-text-muted);
}
.footer-links a {
  color: var(--color-primary);
  cursor: pointer;
  font-weight: 500;
  text-decoration: none;
}
.footer-links a:hover {
  text-decoration: underline;
}
.footer-links .divider {
  margin: 0 10px;
  color: #cbd5e1;
}

/* 角色选择弹窗样式 */
.role-dialog-desc {
  text-align: center;
  color: var(--color-text-muted);
  font-size: 14px;
  margin-bottom: 20px;
}
.role-options {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.role-option-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 20px;
  border: 2px solid #e2e8f0;
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: all 0.25s ease;
  background: #fff;
}
.role-option-card:hover {
  border-color: #a5b4fc;
  box-shadow: 0 2px 8px rgba(99,102,241,0.08);
}
.role-option-card.selected {
  border-color: var(--color-primary);
  background: linear-gradient(135deg, rgba(99,102,241,0.06), rgba(139,92,246,0.06));
  box-shadow: 0 2px 12px rgba(99,102,241,0.15);
}
.role-option-icon {
  font-size: 24px;
}
.role-option-label {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text);
  flex: 1;
}
.role-option-check {
  color: var(--color-primary);
  font-size: 18px;
  font-weight: 700;
}

/* 响应式 */
@media (max-width: 900px) {
  .login-left { display: none; }
  .login-right { width: 100%; }
}
</style>
