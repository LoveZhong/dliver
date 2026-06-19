<template>
  <div class="register-page">
    <!-- 左侧装饰区 -->
    <div class="reg-left">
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

        <div class="float-shapes">
          <div class="shape shape-1"></div>
          <div class="shape shape-2"></div>
          <div class="shape shape-3"></div>
        </div>

        <div class="feature-list">
          <div class="feature-item">
            <span class="feature-dot"></span>
            <span>一号码双角色 · 员工/取件人</span>
          </div>
          <div class="feature-item">
            <span class="feature-dot"></span>
            <span>管理员统一管理 · 安全可控</span>
          </div>
          <div class="feature-item">
            <span class="feature-dot"></span>
            <span>忘记密码？管理员帮您重置</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 右侧注册表单 -->
    <div class="reg-right">
      <div class="reg-form-wrapper">
        <div class="form-header">
          <h2>创建账号</h2>
          <p>使用手机号注册，同一号码可同时注册员工和取件人</p>
        </div>

        <!-- 角色选择 -->
        <div class="role-tabs">
          <div
            class="role-tab"
            :class="{ active: form.role === 'STAFF' }"
            @click="form.role = 'STAFF'"
          >
            <span class="role-icon">&#128188;</span>
            <span class="role-label">员工注册</span>
          </div>
          <div
            class="role-tab"
            :class="{ active: form.role === 'PICKUP_USER' }"
            @click="form.role = 'PICKUP_USER'"
          >
            <span class="role-icon">&#128100;</span>
            <span class="role-label">取件人注册</span>
          </div>
        </div>

        <el-form :model="form" :rules="rules" ref="formRef" label-width="0" size="large">
          <el-form-item prop="phone">
            <el-input v-model="form.phone" placeholder="请输入手机号（作为登录账号）" maxlength="11" />
          </el-form-item>
          <el-form-item prop="realName">
            <el-input v-model="form.realName" placeholder="请输入真实姓名" />
          </el-form-item>
          <el-form-item prop="password">
            <el-input v-model="form.password" type="password" placeholder="请设置密码（至少6位）" prefix-icon="Lock" show-password />
          </el-form-item>
          <el-form-item prop="confirmPassword">
            <el-input v-model="form.confirmPassword" type="password" placeholder="请确认密码" prefix-icon="Lock" show-password @keyup.enter="handleRegister" />
          </el-form-item>
          <el-form-item>
            <el-button
              type="primary"
              :loading="loading"
              style="width:100%;height:46px;font-size:16px;letter-spacing:2px"
              @click="handleRegister"
            >
              {{ loading ? '注册中...' : '立即注册' }}
            </el-button>
          </el-form-item>
        </el-form>

        <div class="reg-footer">
          <p>已有账号？<a @click="$router.push('/login')">返回登录</a></p>
          <p class="forgot-link"><a @click="$router.push('/forgot-password')">忘记密码？申请找回</a></p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { register } from '../api'
import { ElMessage } from 'element-plus'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)
const form = reactive({
  phone: '',
  realName: '',
  password: '',
  confirmPassword: '',
  role: 'STAFF' // 默认选员工
})

const validateConfirmPass = (rule, value, callback) => {
  if (value !== form.password) {
    callback(new Error('两次密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  password: [
    { required: true, message: '请设置密码', trigger: 'blur' },
    { min: 6, message: '密码至少6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validateConfirmPass, trigger: 'blur' }
  ]
}

const handleRegister = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    // 以手机号为username发送注册请求（后端以phone为主标识）
    await register({
      username: form.phone,
      password: form.password,
      realName: form.realName,
      phone: form.phone,
      role: form.role
    })
    const roleLabel = form.role === 'STAFF' ? '员工' : '取件人'
    ElMessage.success(`${roleLabel}账号注册成功，即将跳转登录页...`)
    setTimeout(() => router.push('/login'), 1200)
  } catch (e) { /* handled by interceptor — 后端会返回具体重复提示 */ }
  finally { loading.value = false }
}
</script>

<style scoped>
.register-page {
  display: flex;
  height: 100vh;
  overflow: hidden;
}

/* 左侧装饰区域 */
.reg-left {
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
  width: 72px; height: 72px;
  margin-bottom: 28px;
}
.brand-icon svg {
  width: 100%; height: 100%;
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

.float-shapes .shape {
  position: absolute;
  border-radius: 50%;
  opacity: 0.08;
  animation: float 8s ease-in-out infinite;
}
.shape-1 { width:300px;height:300px;top:-80px;right:-80px;background:#fff;animation-delay:0s; }
.shape-2 { width:200px;height:200px;bottom:-40px;left:-40px;background:#a78bfa;animation-delay:-3s; }
.shape-3 { width:120px;height:120px;top:50%;right:30%;background:#fbbf24;animation-delay:-5s; }

@keyframes float {
  0%,100% { transform: translateY(0) rotate(0deg); }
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
  width: 8px; height: 8px;
  border-radius: 50%;
  background: linear-gradient(135deg, #fbbf24, #f59e0b);
  box-shadow: 0 0 12px rgba(251,191,36,0.5);
  flex-shrink: 0;
}

/* ====== 右侧表单区域 ====== */
.reg-right {
  width: 48%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fafbff;
  position: relative;
}
.reg-right::before {
  content: '';
  position: absolute;
  top: 0; left: 0;
  width: 1px;
  height: 100%;
  background: linear-gradient(to bottom, transparent, rgba(99,102,241,0.2), transparent);
}

.reg-form-wrapper {
  width: 400px;
  padding: 20px;
}

.form-header {
  margin-bottom: 28px;
}
.form-header h2 {
  font-size: 28px;
  font-weight: 700;
  color: var(--color-text);
  margin-bottom: 8px;
}
.form-header p {
  color: var(--color-text-muted);
  font-size: 14px;
}

/* 角色选择标签 */
.role-tabs {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
}
.role-tab {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 12px 16px;
  border-radius: var(--radius-md);
  border: 2px solid #e2e8f0;
  cursor: pointer;
  transition: all 0.25s ease;
  background: #fff;
}
.role-tab:hover {
  border-color: #a5b4fc;
  box-shadow: 0 2px 8px rgba(99,102,241,0.08);
}
.role-tab.active {
  border-color: var(--color-primary);
  background: linear-gradient(135deg, rgba(99,102,241,0.06), rgba(139,92,246,0.06));
  box-shadow: 0 2px 12px rgba(99,102,241,0.12);
}
.role-icon {
  font-size: 18px;
}
.role-label {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text);
}
.role-tab.active .role-label {
  color: var(--color-primary);
}

/* 底部链接 */
.reg-footer {
  text-align: center;
  margin-top: 20px;
}
.reg-footer p {
  font-size: 14px;
  color: var(--color-text-muted);
}
.reg-footer a {
  color: var(--color-primary);
  cursor: pointer;
  font-weight: 500;
  text-decoration: none;
}
.reg-footer a:hover {
  text-decoration: underline;
}
.forgot-link {
  margin-top: 10px;
}

@media (max-width: 900px) {
  .reg-left { display: none; }
  .reg-right { width: 100%; }
}
</style>
