<template>
  <el-container class="layout-container">
    <!-- 侧栏 -->
    <el-aside :width="isCollapse ? '68px' : '220px'" class="sidebar" :class="{ collapsed: isCollapse }">
      <div class="logo-area">
        <div class="logo-icon">
          <svg viewBox="0 0 40 40" fill="none" xmlns="http://www.w3.org/2000/svg">
            <rect x="2" y="8" width="36" height="26" rx="4" stroke="#a5b4fc" stroke-width="2"/>
            <path d="M20 16L12 21H28L20 16Z" stroke="#c7d2fe" stroke-width="1.8" stroke-linejoin="round"/>
            <path d="M12 21V30H28V21" stroke="#c7d2fe" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/>
          </svg>
        </div>
        <transition name="fade">
          <span v-if="!isCollapse" class="logo-text">Express Station</span>
        </transition>
      </div>

      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        router
        background-color="transparent"
        text-color="#94a3b8"
        active-text-color="#fff"
      >
        <el-menu-item index="/dashboard">
          <el-icon><DataAnalysis /></el-icon>
          <template #title>数据概览</template>
        </el-menu-item>

        <template v-if="role === 'ADMIN'">
          <el-menu-item index="/employee">
            <el-icon><User /></el-icon>
            <template #title>员工管理</template>
          </el-menu-item>
          <el-menu-item index="/recipient-mgmt">
            <el-icon><Avatar /></el-icon>
            <template #title>取件人管理</template>
          </el-menu-item>
        </template>

        <el-menu-item index="/inbound">
          <el-icon><Box /></el-icon>
          <template #title>快递入库</template>
        </el-menu-item>
        <el-menu-item index="/pickup">
          <el-icon><Checked /></el-icon>
          <template #title>快递取件</template>
        </el-menu-item>
        <el-menu-item index="/query">
          <el-icon><Search /></el-icon>
          <template #title>查询导出</template>
        </el-menu-item>
        <el-menu-item index="/statistics">
          <el-icon><PieChart /></el-icon>
          <template #title>数据统计</template>
        </el-menu-item>

        <el-menu-item v-if="role === 'ADMIN'" index="/config">
          <el-icon><Setting /></el-icon>
          <template #title>系统配置</template>
        </el-menu-item>

        <div style="flex:1"></div>

        <el-menu-item index="/employee-profile">
          <el-icon><UserFilled /></el-icon>
          <template #title>个人信息</template>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <!-- 主区域 -->
    <el-container class="main-area">
      <!-- 顶栏 -->
      <el-header class="topbar">
        <div class="topbar-left">
          <button class="collapse-toggle" @click="isCollapse = !isCollapse">
            <Fold v-if="!isCollapse" />
            <Expand v-else />
          </button>
          <div class="breadcrumb">
            <span class="page-title">{{ currentPageTitle }}</span>
          </div>
        </div>
        <div class="topbar-right">
          <div class="user-avatar-section">
            <div class="avatar-ring">
              {{ (realName || '?').charAt(0) }}
            </div>
            <div class="user-meta">
              <span class="user-name">{{ realName }}</span>
              <span class="user-role">{{ roleLabel(role) }}</span>
            </div>
          </div>
          <el-button type="danger" size="small" plain round @click="handleLogout">退出</el-button>
        </div>
      </el-header>

      <!-- 内容区 -->
      <el-main class="content-area">
        <router-view v-slot="{ Component }">
          <transition name="fade-slide" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessageBox } from 'element-plus'

const router = useRouter()
const route = useRoute()
const isCollapse = ref(false)
const role = ref('')
const realName = ref('')

const user = JSON.parse(localStorage.getItem('user') || '{}')
role.value = user.role || ''
realName.value = user.realName || ''

const roleLabel = (r) => {
    const map = { 'ADMIN': '管理员', 'STAFF': '驿站员工' }
    return map[r] || r
  }

const activeMenu = computed(() => route.path)

const pageTitles = {
  '/dashboard': '数据概览',
  '/employee': '员工管理',
  '/recipient-mgmt': '取件人管理',
  '/inbound': '快递入库',
  '/pickup': '快递取件',
  '/query': '查询导出',
  '/statistics': '数据统计',
  '/config': '系统配置',
  '/employee-profile': '个人信息'
}
const currentPageTitle = computed(() => pageTitles[route.path] || '')

const handleLogout = () => {
  ElMessageBox.confirm('确认退出登录？', '提示', { type: 'warning', confirmButtonText: '确认', cancelButtonText: '取消' })
    .then(() => {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      router.push('/login')
    }).catch(() => {})
}
</script>

<style scoped>
.layout-container { height: 100vh; }

/* ====== 侧栏 ====== */
.sidebar {
  background: linear-gradient(180deg, #0f172a 0%, #1e293b 100%);
  overflow: hidden;
  transition: width var(--transition-slow);
  display: flex;
  flex-direction: column;
  border-right: none;
}

.logo-area {
  height: 70px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 0 14px;
  border-bottom: 1px solid rgba(148,163,184,0.08);
  flex-shrink: 0;
}

.logo-icon {
  width: 34px; height: 34px;
  flex-shrink: 0;
}
.logo-icon svg { width: 100%; height: 100%; }

.logo-text {
  font-size: 17px;
  font-weight: 700;
  color: #e2e8f0;
  white-space: nowrap;
  letter-spacing: 0.5px;
}

.sidebar .el-menu {
  border-right: none;
  padding: 10px 0;
  flex: 1;
  display: flex;
  flex-direction: column;
}

/* ====== 顶栏 ====== */
.topbar {
  background: rgba(255,255,255,0.85);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(226,232,240,0.6);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  height: 60px;
  position: sticky;
  top: 0;
  z-index: 10;
}

.collapse-toggle {
  width: 36px; height: 36px;
  border: none;
  background: transparent;
  color: var(--color-text-secondary);
  cursor: pointer;
  border-radius: var(--radius-sm);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all var(--transition-fast);
  margin-right: 12px;
}
.collapse-toggle:hover {
  background: #f1f5f9;
  color: var(--color-primary);
}

.breadcrumb .page-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--color-text);
  letter-spacing: 0.3px;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 18px;
}

.user-avatar-section {
  display: flex;
  align-items: center;
  gap: 10px;
}

.avatar-ring {
  width: 38px; height: 38px;
  border-radius: 50%;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 15px;
  box-shadow: 0 2px 8px rgba(99,102,241,0.3);
}

.user-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}
.user-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text);
}
.user-role {
  font-size: 11px;
  color: var(--color-text-muted);
}

/* ====== 内容区 ====== */
.content-area {
  background: var(--color-bg);
  padding: 24px;
  position: relative;
  overflow-y: auto;
}

/* 页面切换动画 */
.fade-slide-enter-active {
  transition: all 0.25s ease-out;
}
.fade-slide-leave-active {
  transition: all 0.2s ease-in;
}
.fade-slide-enter-from {
  opacity: 0;
  transform: translateY(12px);
}
.fade-slide-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to { opacity: 0; }
</style>
