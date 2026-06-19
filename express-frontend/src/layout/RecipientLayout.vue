<template>
  <el-container class="layout-container">
    <el-aside :width="isCollapse ? '68px' : '220px'" class="sidebar">
      <div class="logo-area">
        <div class="logo-icon">
          <svg viewBox="0 0 40 40" fill="none" xmlns="http://www.w3.org/2000/svg">
            <rect x="2" y="8" width="36" height="26" rx="4" stroke="#a5b4fc" stroke-width="2"/>
            <path d="M20 16L12 21H28L20 16Z" stroke="#c7d2fe" stroke-width="1.8"/>
            <path d="M12 21V30H28V21" stroke="#c7d2fe" stroke-width="1.8"/>
          </svg>
        </div>
        <transition name="fade"><span v-if="!isCollapse" class="logo-text">取件人中心</span></transition>
      </div>

      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        router
        background-color="transparent"
        text-color="#94a3b8"
        active-text-color="#fff"
      >
        <el-menu-item index="/recipient/dashboard">
          <el-icon><HomeFilled /></el-icon>
          <template #title>我的首页</template>
        </el-menu-item>
        <el-menu-item index="/recipient/pending">
          <el-icon><Box /></el-icon>
          <template #title>待取快递</template>
        </el-menu-item>
        <el-menu-item index="/recipient/history">
          <el-icon><Timer /></el-icon>
          <template #title>历史记录</template>
        </el-menu-item>
        <el-menu-item index="/recipient/proxy">
          <el-icon><Checked /></el-icon>
          <template #title>帮人代取</template>
        </el-menu-item>

        <div style="flex:1"></div>

        <el-menu-item index="/recipient/profile">
          <el-icon><UserFilled /></el-icon>
          <template #title>个人信息</template>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container class="main-area">
      <el-header class="topbar">
        <div class="topbar-left">
          <button class="collapse-toggle" @click="isCollapse = !isCollapse">
            <Fold v-if="!isCollapse" /><Expand v-else />
          </button>
          <span class="page-title">{{ pageTitles[route.path] || '' }}</span>
        </div>
        <div class="topbar-right">
          <div class="user-avatar-section">
            <div class="avatar-ring">{{ (realName || '?').charAt(0) }}</div>
            <div class="user-meta">
              <span class="user-name">{{ realName }}</span>
              <span class="user-role">取件人</span>
            </div>
          </div>
          <el-button type="danger" size="small" plain round @click="handleLogout">退出</el-button>
        </div>
      </el-header>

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
const realName = ref('')
const user = JSON.parse(localStorage.getItem('user') || '{}')
realName.value = user.realName || ''
const activeMenu = computed(() => route.path)

const pageTitles = {
  '/recipient/dashboard': '我的首页',
  '/recipient/pending': '待取快递',
  '/recipient/history': '历史记录',
  '/recipient/proxy': '帮人代取',
  '/recipient/profile': '个人信息'
}

const handleLogout = () => {
  ElMessageBox.confirm('确认退出登录？', '提示', { type: 'warning' })
    .then(() => {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      router.push('/login')
    }).catch(() => {})
}
</script>

<style scoped>
.layout-container { height: 100vh; }
.sidebar {
  background: linear-gradient(180deg, #0f172a 0%, #1e293b 100%);
  overflow: hidden;
  transition: width var(--transition-slow);
  display: flex;
  flex-direction: column;
}
.logo-area {
  height: 70px; display: flex; align-items: center; justify-content: center; gap: 10px;
  padding: 0 14px; border-bottom: 1px solid rgba(148,163,184,0.08); flex-shrink: 0;
}
.logo-icon { width: 34px; height: 34px; flex-shrink: 0; }
.logo-icon svg { width: 100%; height: 100%; }
.logo-text { font-size: 17px; font-weight: 700; color: #e2e8f0; white-space: nowrap; letter-spacing: 0.5px; }
.sidebar .el-menu { border-right: none; padding: 10px 0; flex: 1; display: flex; flex-direction: column; }

.topbar {
  background: rgba(255,255,255,0.85);
  backdrop-filter: blur(12px); -webkit-backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(226,232,240,0.6);
  display: flex; align-items: center; justify-content: space-between;
  padding: 0 24px; height: 60px; position: sticky; top: 0; z-index: 10;
}
.collapse-toggle {
  width: 36px; height: 36px; border: none; background: transparent;
  color: var(--color-text-secondary); cursor: pointer; border-radius: var(--radius-sm);
  display: flex; align-items: center; justify-content: center; margin-right: 12px;
}
.collapse-toggle:hover { background: #f1f5f9; color: var(--color-primary); }
.page-title { font-size: 18px; font-weight: 600; color: var(--color-text); }

.topbar-right { display: flex; align-items: center; gap: 18px; }
.user-avatar-section { display: flex; align-items: center; gap: 10px; }
.avatar-ring {
  width: 38px; height: 38px; border-radius: 50%;
  background: linear-gradient(135deg, #6366f1, #8b5cf6); color: #fff;
  display: flex; align-items: center; justify-content: center;
  font-weight: 700; font-size: 15px; box-shadow: 0 2px 8px rgba(99,102,241,0.3);
}
.user-meta { display: flex; flex-direction: column; line-height: 1.3; }
.user-name { font-size: 13px; font-weight: 600; color: var(--color-text); }
.user-role { font-size: 11px; color: var(--color-text-muted); }

.content-area { background: var(--color-bg); padding: 24px; overflow-y: auto; }

.fade-slide-enter-active { transition: all 0.25s ease-out; }
.fade-slide-leave-active { transition: all 0.2s ease-in; }
.fade-slide-enter-from { opacity: 0; transform: translateY(12px); }
.fade-slide-leave-to { opacity: 0; transform: translateY(-8px); }
.fade-enter-active,.fade-leave-active { transition: opacity 0.2s ease; }
.fade-enter-from,.fade-leave-to { opacity: 0; }
</style>
