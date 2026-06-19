<template>
  <div class="recipient-home">
    <!-- 顶部欢迎区 -->
    <div class="welcome-bar">
      <div class="welcome-deco"></div>
      <div class="welcome-text">
        <div class="welcome-greeting">
          <div class="avatar-circle">{{ (realName || '?').charAt(0) }}</div>
          <div>
            <h2>{{ realName }}，你好！</h2>
            <p class="welcome-sub">欢迎回到快递驿站</p>
          </div>
        </div>
      </div>
      <div class="welcome-stats">
        <div class="mini-stat stat-pending">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" width="16" height="16"><path d="M21 16V8a2 2 0 00-1-1.73l-7-4a2 2 0 00-2 0l-7 4A2 2 0 003 8v8"/><path d="M12 22V12"/></svg>
          <span class="mini-num">{{ pendingCount }}</span>
          <span class="mini-label">待取件</span>
        </div>
        <div class="mini-stat stat-done">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" width="16" height="16"><polyline points="20,6 9,17 4,12"/></svg>
          <span class="mini-num">{{ historyCount }}</span>
          <span class="mini-label">已取件</span>
        </div>
        <div class="mini-stat stat-timeout" v-if="timeoutCount > 0">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" width="16" height="16"><circle cx="12" cy="12" r="10"/><polyline points="12,6 12,12 16,14"/></svg>
          <span class="mini-num">{{ timeoutCount }}</span>
          <span class="mini-label">超时</span>
        </div>
      </div>
    </div>

    <!-- 待取件卡片 -->
    <div v-if="pendingList.length > 0" class="section-header">
      <div class="section-title-row">
        <span class="section-icon"></span>
        <span>我的待取件</span>
      </div>
      <el-button type="primary" text size="small" @click="$router.push('/recipient/pending')">
        查看全部 <b>{{ pendingCount }}</b> 件 →
      </el-button>
    </div>

    <TransitionGroup name="card-list" tag="div" v-if="pendingList.length > 0" class="pickup-cards">
      <div
        v-for="(item, index) in pendingList.slice(0, 4)"
        :key="item.id"
        class="pickup-card"
        :class="{ 'card-warning': isTimeout(item.inboundTime) }"
        :style="{ '--delay': index * 0.06 + 's' }"
        @click="goPickup(item)"
      >
        <!-- 顶部色条 -->
        <div class="card-top-bar" :class="'bar-' + (index % 3)"></div>
        <div class="card-body">
          <div class="card-header-row">
            <span class="company-tag">{{ item.expressCompany }}</span>
            <span class="status-dot" :class="isTimeout(item.inboundTime) ? 'dot-danger' : 'dot-wait'">
              {{ isTimeout(item.inboundTime) ? '已超时' : '待取' }}
            </span>
          </div>

          <div class="code-area">
            <span class="code-label">取件码</span>
            <span class="code-number">{{ item.pickupCode }}</span>
          </div>

          <div class="card-meta">
            <div class="meta-item">
              <meta-icon>📦</meta-icon>{{ item.trackingNumber }}
            </div>
            <div class="meta-item">
              <meta-icon>📍</meta-icon>货架 {{ item.shelfCode || '-' }}
            </div>
            <div class="meta-item">
              <meta-icon>🕐</meta-icon>{{ formatTime(item.inboundTime) }}
            </div>
          </div>

          <div class="card-action">
            <button class="pick-btn" @click.stop="quickPickup(item)">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" width="14" height="14"><polyline points="20,6 9,17 4,12"/></svg>
              立即取件
            </button>
          </div>
        </div>
      </div>
    </TransitionGroup>

    <!-- 空状态 -->
    <div v-if="pendingList.length === 0 && !loadingPending" class="empty-state">
      <div class="empty-illustration">
        <svg viewBox="0 0 120 100" fill="none" xmlns="http://www.w3.org/2000/svg">
          <rect x="15" y="25" width="90" height="60" rx="10" fill="#eef2ff" stroke="#c7d2fe" stroke-width="2"/>
          <path d="M35 45 L55 57 L85 37" stroke="#818cf8" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/>
          <circle cx="95" cy="18" r="12" fill="#fef3c7" stroke="#f59e0b" stroke-width="2"/>
          <path d="M91 18 L94 21 L99 15" stroke="#f59e0b" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
        </svg>
      </div>
      <p class="empty-text">暂无待取快递</p>
      <p class="empty-subtext">有新快递到达时会在这里显示</p>
    </div>

    <!-- 快捷入口 -->
    <div class="section-header"><div class="section-title-row"><span class="section-icon svc"></span><span>快捷服务</span></div></div>
    <div class="quick-grid">
      <router-link to="/recipient/pending" class="quick-item">
        <div class="quick-icon qi-purple">
          <el-icon :size="26"><Box /></el-icon>
        </div>
        <span class="qi-text">待取快递</span>
        <span class="quick-badge" v-if="pendingCount > 0">{{ pendingCount }}</span>
      </router-link>
      <router-link to="/recipient/history" class="quick-item">
        <div class="quick-icon qi-cyan">
          <el-icon :size="26"><Timer /></el-icon>
        </div>
        <span class="qi-text">历史记录</span>
      </router-link>
      <router-link to="/recipient/proxy" class="quick-item">
        <div class="quick-icon qi-green">
          <el-icon :size="26"><Checked /></el-icon>
        </div>
        <span class="qi-text">帮人代取</span>
      </router-link>
      <router-link to="/recipient/profile" class="quick-item">
        <div class="quick-icon qi-amber">
          <el-icon :size="26"><User /></el-icon>
        </div>
        <span class="qi-text">个人中心</span>
      </router-link>
    </div>

    <!-- 最近取件记录 -->
    <div v-if="recentHistory.length > 0" class="section-header">
      <div class="section-title-row"><span class="section-icon hist"></span><span>最近取件记录</span></div>
      <el-button type="primary" text size="small" @click="$router.push('/recipient/history')">查看全部 →</el-button>
    </div>
    <div v-if="recentHistory.length > 0" class="history-list">
      <TransitionGroup name="list-fade" tag="div">
        <div v-for="(item, idx) in recentHistory" :key="item.id" class="history-item" :style="{ '--idx': idx }">
          <div class="history-left">
            <div class="history-company">{{ item.expressCompany }}</div>
            <div class="history-tracking">{{ item.trackingNumber }}</div>
          </div>
          <div class="history-center">
            <span class="hist-badge" :class="item.proxyEmployeeName ? 'badge-proxy' : 'badge-self'">
              {{ item.proxyEmployeeName ? '代取' : '自取' }}
            </span>
          </div>
          <div class="history-right">
            <span class="history-time">{{ formatTime(item.pickupTime) }}</span>
          </div>
        </div>
      </TransitionGroup>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { expressMyPending, expressMyHistory, expressSelfPickup } from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Box, Location, Clock, Timer, Checked, User } from '@element-plus/icons-vue'

const router = useRouter()
const realName = ref('')
const pendingList = ref([])
const recentHistory = ref([])
const pendingCount = ref(0)
const historyCount = ref(0)
const timeoutCount = ref(0)
const loadingPending = ref(false)

const isTimeout = (inboundTime) => {
  if (!inboundTime) return false
  const now = new Date()
  const inbound = new Date(inboundTime)
  return (now - inbound) > 7 * 24 * 60 * 60 * 1000
}

const formatTime = (timeStr) => {
  if (!timeStr) return '-'
  const d = new Date(timeStr)
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const h = String(d.getHours()).padStart(2, '0')
  const min = String(d.getMinutes()).padStart(2, '0')
  return `${m}-${day} ${h}:${min}`
}

const goPickup = (item) => {
  router.push('/recipient/pending')
}

const quickPickup = async (item) => {
  try {
    await ElMessageBox.confirm(
      `确认取件：${item.expressCompany} - ${item.trackingNumber}\n取件码：${item.pickupCode}`,
      '确认取件',
      { confirmButtonText: '确认取件', cancelButtonText: '取消', type: 'info' }
    )
  } catch { return }
  try {
    await expressSelfPickup(item.trackingNumber)
    ElMessage.success('取件成功！')
    pendingList.value = pendingList.value.filter(i => i.id !== item.id)
    pendingCount.value = pendingList.value.length
    loadHistory()
  } catch (e) { /* handled by interceptor */ }
}

const loadHistory = async () => {
  try {
    const res = await expressMyHistory()
    historyCount.value = res.data.length
    recentHistory.value = res.data.slice(0, 5)
  } catch (e) { /* ignore */ }
}

onMounted(async () => {
  const user = JSON.parse(localStorage.getItem('user') || '{}')
  realName.value = user.realName || ''
  loadingPending.value = true
  try {
    const res1 = await expressMyPending()
    pendingList.value = res1.data || []
    pendingCount.value = pendingList.value.length
    timeoutCount.value = pendingList.value.filter(item => isTimeout(item.inboundTime)).length
  } catch (e) { /* ignore */ }
  loadingPending.value = false
  loadHistory()
})
</script>

<style scoped>
.recipient-home {
  max-width: 840px;
  margin: 0 auto;
  animation: pageIn 0.5s ease both;
}
@keyframes pageIn {
  from { opacity: 0; transform: translateY(16px); }
  to { opacity: 1; transform: translateY(0); }
}

/* ====== 欢迎栏 ====== */
.welcome-bar {
  background: linear-gradient(135deg, #4338ca 0%, #6366f1 35%, #7c3aed 70%, #a78bfa 100%);
  border-radius: var(--radius-xl);
  padding: 28px 30px 24px;
  color: #fff;
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 28px;
  position: relative;
  overflow: hidden;
}
.welcome-deco {
  position: absolute; top: -50px; right: -30px;
  width: 180px; height: 180px; border-radius: 50%;
  background: rgba(255,255,255,0.07);
}
.welcome-deco::after {
  content: ''; position: absolute; bottom: -30px; left: 40px;
  width: 80px; height: 80px; border-radius: 50%;
  background: rgba(255,255,255,0.04);
}
.welcome-greeting { display: flex; align-items: center; gap: 14px; z-index: 1; position: relative; }
.avatar-circle {
  width: 48px; height: 48px; border-radius: 50%;
  background: rgba(255,255,255,0.2);
  backdrop-filter: blur(4px);
  display: flex; align-items: center; justify-content: center;
  font-size: 20px; font-weight: 700; flex-shrink: 0;
  border: 2px solid rgba(255,255,255,0.25);
}
.welcome-text h2 { margin: 0 0 3px; font-size: 22px; font-weight: 700; letter-spacing: 0.3px; }
.welcome-sub { margin: 0; opacity: 0.75; font-size: 13px; }

/* 统计数字 */
.welcome-stats { display: flex; gap: 12px; z-index: 1; position: relative; }
.mini-stat {
  display: flex; align-items: center; gap: 7px;
  background: rgba(255,255,255,0.13);
  backdrop-filter: blur(8px);
  border-radius: var(--radius-md);
  padding: 9px 14px;
  min-width: 72px;
  transition: all var(--transition-normal);
  border: 1px solid rgba(255,255,255,0.08);
}
.mini-stat:hover { background: rgba(255,255,255,0.2); transform: translateY(-1px); }
.mini-stat svg { flex-shrink: 0; opacity: 0.85; }
.mini-num { font-size: 22px; font-weight: 800; line-height: 1; }
.mini-label { font-size: 11px; opacity: 0.8; white-space: nowrap; }
.stat-pending .mini-num { color: #fde68a; }
.stat-done .mini-num { color: #86efac; }
.stat-timeout .mini-num { color: #fca5a5; }

/* ====== 区块标题 ====== */
.section-header {
  display: flex; justify-content: space-between; align-items: center;
  margin: 30px 0 16px;
}
.section-title-row {
  display: flex; align-items: center; gap: 10px;
  font-size: 17px; font-weight: 700; color: var(--color-text);
}
.section-icon {
  width: 4px; height: 18px; border-radius: 2px;
  background: linear-gradient(180deg, #6366f1, #a78bfa);
}
.section-icon.svc { background: linear-gradient(180deg, #06b6d4, #22d3ee); }
.section-icon.hist { background: linear-gradient(180deg, #f59e0b, #fbbf24); }

/* ====== 待取件卡片 ====== */
.pickup-cards {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}
@media (max-width: 650px) { .pickup-cards { grid-template-columns: 1fr; } }

.pickup-card {
  background: #fff;
  border-radius: var(--radius-lg);
  overflow: hidden;
  cursor: pointer;
  transition: all 0.35s cubic-bezier(0.4, 0, 0.2, 1);
  border: 1px solid var(--color-border);
  box-shadow: var(--shadow-sm);
  animation: cardSlideIn 0.4s ease both;
  animation-delay: var(--delay);
}
@keyframes cardSlideIn {
  from { opacity: 0; transform: translateY(16px) scale(0.97); }
  to { opacity: 1; transform: translateY(0) scale(1); }
}
.card-list-enter-active { transition: all 0.35s ease; }
.card-list-leave-active { transition: all 0.2s ease; position: absolute; }
.card-list-enter-from { opacity: 0; transform: translateY(16px) scale(0.97); }
.card-list-leave-to { opacity: 0; transform: scale(0.95); }

.pickup-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 32px rgba(99,102,241,0.12);
  border-color: #c7d2fe;
}
.card-top-bar {
  height: 4px; width: 100%;
}
.bar-0 { background: linear-gradient(90deg, #6366f1, #a78bfa); }
.bar-1 { background: linear-gradient(90deg, #06b6d4, #22d3ee); }
.bar-2 { background: linear-gradient(90deg, #10b981, #34d399); }

.card-body { padding: 16px 18px 14px; }

.card-header-row {
  display: flex; justify-content: space-between; align-items: center;
  margin-bottom: 10px;
}
.company-tag {
  font-weight: 700; font-size: 14px;
  color: var(--color-text); letter-spacing: 0.3px;
}
.status-dot {
  font-size: 11px; font-weight: 600; padding: 2px 8px;
  border-radius: 10px; letter-spacing: 0.5px;
}
.dot-wait { background: #fef3c7; color: #d97706; }
.dot-danger { background: #fee2e2; color: #dc2626; }

.code-area {
  text-align: center; padding: 14px 0 12px;
  background: linear-gradient(135deg, #f8fafc, #eef2ff);
  border-radius: var(--radius-sm);
  margin-bottom: 12px;
  border: 1px solid #e0e7ff;
}
.code-label {
  display: block; font-size: 11px; color: var(--color-text-muted);
  text-transform: uppercase; letter-spacing: 1.5px; margin-bottom: 4px;
}
.code-number {
  display: block; font-size: 30px; font-weight: 800;
  letter-spacing: 5px; color: #4f46e5;
  font-family: 'SF Mono', 'Courier New', monospace;
  text-shadow: 0 1px 2px rgba(79,70,229,0.15);
}

.card-meta { margin-bottom: 12px; }
.meta-item {
  display: flex; align-items: center; gap: 6px;
  font-size: 12px; color: var(--color-text-secondary);
  margin-bottom: 4px;
}
meta-icon { font-style: normal; font-size: 13px; }
.meta-item span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.card-action { text-align: right; }
.pick-btn {
  display: inline-flex; align-items: center; gap: 5px;
  padding: 6px 18px; border: none; border-radius: 20px;
  background: linear-gradient(135deg, #10b981, #34d399);
  color: #fff; font-size: 13px; font-weight: 600;
  cursor: pointer; transition: all var(--transition-fast);
  box-shadow: 0 2px 8px rgba(16,185,129,0.25);
}
.pick-btn:hover {
  transform: translateY(-1px); box-shadow: 0 4px 14px rgba(16,185,129,0.35);
}
.pick-btn:active { transform: scale(0.96); }

.pickup-card.card-warning { border-color: #fecaca; }
.pickup-card.card-warning:hover { border-color: #fca5a5; }
.pickup-card.card-warning .card-top-bar { background: linear-gradient(90deg, #ef4444, #f87171); }

/* ====== 空状态 ====== */
.empty-state {
  text-align: center; padding: 48px 20px 36px;
  background: #fff; border-radius: var(--radius-lg);
  border: 1px dashed var(--color-border); margin-bottom: 28px;
}
.empty-illustration svg { width: 120px; height: 100px; margin-bottom: 16px; }
.empty-text { font-size: 16px; font-weight: 600; color: var(--color-text); margin-bottom: 4px; }
.empty-subtext { font-size: 13px; color: var(--color-text-muted); }

/* ====== 快捷入口 ====== */
.quick-grid {
  display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px;
  margin-bottom: 8px;
}
@media (max-width: 650px) { .quick-grid { grid-template-columns: repeat(2, 1fr); } }

.quick-item {
  display: flex; flex-direction: column; align-items: center; gap: 9px;
  cursor: pointer; padding: 20px 10px 16px;
  border-radius: var(--radius-lg);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  position: relative; text-decoration: none;
  border: 1px solid transparent;
}
.quick-item:hover {
  background: #fff; transform: translateY(-3px);
  box-shadow: 0 8px 24px rgba(0,0,0,0.06);
  border-color: var(--color-border);
}
.quick-icon {
  width: 52px; height: 52px; border-radius: 16px;
  display: flex; align-items: center; justify-content: center;
  color: #fff; transition: transform 0.3s ease;
}
.quick-item:hover .quick-icon { transform: scale(1.08) rotate(-3deg); }
.qi-purple { background: linear-gradient(135deg, #6366f1, #8b5cf6); box-shadow: 0 4px 12px rgba(99,102,241,0.3); }
.qi-cyan { background: linear-gradient(135deg, #06b6d4, #22d3ee); box-shadow: 0 4px 12px rgba(6,182,212,0.3); }
.qi-green { background: linear-gradient(135deg, #10b981, #34d399); box-shadow: 0 4px 12px rgba(16,185,129,0.3); }
.qi-amber { background: linear-gradient(135deg, #f59e0b, #fbbf24); box-shadow: 0 4px 12px rgba(245,158,11,0.3); }

.qi-text { font-size: 13px; font-weight: 600; color: var(--color-text); }
.quick-badge {
  position: absolute; top: 12px; right: 14px;
  background: linear-gradient(135deg, #ef4444, #f87171);
  color: #fff; font-size: 11px; font-weight: 700;
  min-width: 20px; height: 20px; line-height: 20px;
  border-radius: 10px; text-align: center; padding: 0 6px;
  box-shadow: 0 2px 6px rgba(239,68,68,0.35);
}

/* ====== 历史记录 ====== */
.history-list {
  background: #fff; border-radius: var(--radius-lg);
  overflow: hidden; box-shadow: var(--shadow-sm);
  border: 1px solid var(--color-border);
}
.history-item {
  display: flex; align-items: center; padding: 13px 20px;
  border-bottom: 1px solid #f1f5f9;
  transition: all 0.2s ease;
  animation: listIn 0.3s ease both;
  animation-delay: calc(var(--idx) * 0.05s);
}
@keyframes listIn {
  from { opacity: 0; transform: translateX(-8px); }
  to { opacity: 1; transform: translateX(0); }
}
.list-fade-enter-active { transition: all 0.3s ease; }
.list-fade-leave-active { transition: all 0.15s ease; }
.list-fade-enter-from { opacity: 0; transform: translateX(-8px); }
.history-item:last-child { border-bottom: none; }
.history-item:hover { background: #fafbff; }
.history-left { flex: 1; min-width: 0; }
.history-company {
  font-size: 13px; font-weight: 600; color: #6366f1; margin-bottom: 2px;
}
.history-tracking {
  font-size: 12px; color: var(--color-text-muted);
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.history-center { margin: 0 16px; }
.hist-badge {
  font-size: 11px; font-weight: 700; padding: 3px 10px;
  border-radius: 10px; letter-spacing: 0.5px;
}
.badge-self { background: #ecfdf5; color: #059669; }
.badge-proxy { background: #fffbeb; color: #d97706; }
.history-right { text-align: right; white-space: nowrap; }
.history-time { font-size: 12px; color: var(--color-text-muted); }
</style>
