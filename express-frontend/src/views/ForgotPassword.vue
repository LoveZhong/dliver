<template>
  <div class="forgot-page">
    <!-- 左侧装饰区 -->
    <div class="forgot-left">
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
          <h1>找回密码</h1>
          <p>提交申请后，管理员将为您重置密码</p>
        </div>

        <div class="float-shapes">
          <div class="shape shape-1"></div>
          <div class="shape shape-2"></div>
          <div class="shape shape-3"></div>
        </div>

        <div class="feature-list">
          <div class="feature-item">
            <span class="feature-dot"></span>
            <span>提交密码重置申请</span>
          </div>
          <div class="feature-item">
            <span class="feature-dot"></span>
            <span>管理员审核通过后生效</span>
          </div>
          <div class="feature-item">
            <span class="feature-dot"></span>
            <span>使用新密码即可登录</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 右侧表单 -->
    <div class="forgot-right">
      <div class="forgot-form-wrapper">
        <div class="form-header">
          <h2>密码重置申请</h2>
          <p>请填写以下信息，管理员审核后将为您设置新密码</p>
        </div>

        <!-- 步骤指示器 -->
        <el-steps :active="step" align-center style="margin-bottom:28px">
          <el-step title="填写信息" />
          <el-step title="提交成功" />
        </el-steps>

        <!-- 步骤1：填写表单 -->
        <el-form v-if="step === 0" :model="form" :rules="rules" ref="formRef" label-width="0" size="large">
          <el-form-item prop="phone">
            <el-input v-model="form.phone" placeholder="请输入注册手机号" maxlength="11" prefix-icon="Phone" />
          </el-form-item>
          <el-form-item prop="userType">
            <el-select v-model="form.userType" placeholder="请选择账号类型" style="width:100%">
              <el-option label="员工账号" value="STAFF" />
              <el-option label="取件人账号" value="PICKUP_USER" />
            </el-select>
          </el-form-item>
          <el-form-item prop="reason">
            <el-input
              v-model="form.reason"
              type="textarea"
              :rows="3"
              placeholder="请简要说明忘记密码的原因（选填）"
              maxlength="200"
              show-word-limit
            />
          </el-form-item>
          <el-form-item>
            <el-button
              type="primary"
              :loading="loading"
              style="width:100%;height:46px;font-size:16px;letter-spacing:2px"
              @click="handleSubmit"
            >
              {{ loading ? '提交中...' : '提交申请' }}
            </el-button>
          </el-form-item>
        </el-form>

        <!-- 步骤2：成功提示 -->
        <div v-else class="success-panel">
          <div class="success-icon">&#10003;</div>
          <h3>申请已提交</h3>
          <p>您的密码重置请求已发送给管理员，请耐心等待审核。</p>
          <p class="success-hint">审核通过后，您可以使用新密码登录系统。</p>
          <el-button type="primary" size="large" @click="$router.push('/login')" style="margin-top:16px;width:200px">
            返回登录
          </el-button>
        </div>

        <div class="forgot-footer">
          <p><a @click="$router.push('/login')">返回登录</a></p>
          <p><a @click="$router.push('/register')">注册新账号</a></p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { requestPasswordReset } from '../api'
import { ElMessage } from 'element-plus'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)
const step = ref(0) // 0=填写表单, 1=成功
const form = reactive({
  phone: '',
  userType: '',
  reason: ''
})

const rules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  userType: [{ required: true, message: '请选择账号类型', trigger: 'change' }]
}

const handleSubmit = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await requestPasswordReset({
      phone: form.phone,
      userType: form.userType,
      reason: form.reason || ''
    })
    step.value = 1 // 显示成功页面
    ElMessage.success('申请提交成功，等待管理员审核')
  } catch (e) { /* handled by interceptor */ }
  finally { loading.value = false }
}
</script>

<style scoped>
.forgot-page {
  display: flex;
  height: 100vh;
  overflow: hidden;
}

/* 左侧装饰区域 */
.forgot-left {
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

/* 右侧表单区域 */
.forgot-right {
  width: 48%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fafbff;
  position: relative;
}
.forgot-right::before {
  content: '';
  position: absolute;
  top: 0; left: 0;
  width: 1px;
  height: 100%;
  background: linear-gradient(to bottom, transparent, rgba(99,102,241,0.2), transparent);
}

.forgot-form-wrapper {
  width: 420px;
  padding: 20px;
}

.form-header {
  margin-bottom: 24px;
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

/* 成功面板 */
.success-panel {
  text-align: center;
  padding: 40px 20px;
}
.success-icon {
  width: 64px; height: 64px;
  line-height: 64px;
  border-radius: 50%;
  background: linear-gradient(135deg, #10b981, #059669);
  color: #fff;
  font-size: 32px;
  font-weight: 700;
  margin: 0 auto 20px;
  box-shadow: 0 4px 16px rgba(16,185,129,0.3);
}
.success-panel h3 {
  font-size: 22px;
  font-weight: 700;
  color: var(--color-text);
  margin-bottom: 12px;
}
.success-panel p {
  font-size: 14px;
  color: var(--color-text-muted);
  line-height: 1.8;
}
.success-hint {
  color: #f59e0b !important;
  font-weight: 500;
}

/* 底部链接 */
.forgot-footer {
  text-align: center;
  margin-top: 20px;
}
.forgot-footer p {
  font-size: 13px;
  color: var(--color-text-muted);
  margin-top: 8px;
}
.forgot-footer a {
  color: var(--color-primary);
  cursor: pointer;
  font-weight: 500;
  text-decoration: none;
}
.forgot-footer a:hover {
  text-decoration: underline;
}

@media (max-width: 900px) {
  .forgot-left { display: none; }
  .forgot-right { width: 100%; }
}
</style>
