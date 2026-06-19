<template>
  <div class="dashboard-page">
    <!-- 统计卡片 -->
    <div class="stats-grid">
      <div class="stat-card stat-inbound">
        <div class="stat-icon-wrap">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
            <path d="M21 16V8a2 2 0 00-1-1.73l-7-4a2 2 0 00-2 0l-7 4A2 2 0 003 8v8a2 2 0 001 1.73l7 4a2 2 0 002 0l7-4A2 2 0 0021 16z"/>
            <polyline points="3.27,6.96 12,12.01 20.73,6.96"/>
            <line x1="12" y1="22.08" x2="12" y2="12"/>
          </svg>
        </div>
        <div class="stat-info">
          <span class="stat-number">{{ data.todayInbound || 0 }}</span>
          <span class="stat-label">今日入库</span>
        </div>
        <div class="stat-trend up">
          <span>本月 {{ data.monthInbound || 0 }} 件</span>
        </div>
      </div>

      <div class="stat-card stat-pickup">
        <div class="stat-icon-wrap">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
            <path d="M22 11.08V12a10 10 0 11-5.93-9.14"/>
            <polyline points="22,4 12,14.01 9,11.01"/>
          </svg>
        </div>
        <div class="stat-info">
          <span class="stat-number">{{ data.todayPickup || 0 }}</span>
          <span class="stat-label">今日取件</span>
        </div>
        <div class="stat-trend up">
          <span>本月 {{ data.monthPickup || 0 }} 件</span>
        </div>
      </div>

      <div class="stat-card stat-pending">
        <div class="stat-icon-wrap">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
            <rect x="3" y="3" width="18" height="18" rx="2" ry="2"/>
            <line x1="16" y1="2" x2="16" y2="6"/>
            <line x1="8" y1="2" x2="8" y2="6"/>
            <line x1="3" y1="10" x2="21" y2="10"/>
          </svg>
        </div>
        <div class="stat-info">
          <span class="stat-number">{{ data.totalPending || 0 }}</span>
          <span class="stat-label">待取件数</span>
        </div>
        <div class="stat-trend neutral">
          <span>等待处理</span>
        </div>
      </div>

      <div class="stat-card stat-timeout">
        <div class="stat-icon-wrap">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
            <circle cx="12" cy="12" r="10"/>
            <polyline points="12,6 12,12 16,14"/>
          </svg>
        </div>
        <div class="stat-info">
          <span class="stat-number">{{ data.timeoutCount || 0 }}</span>
          <span class="stat-label">超时件数</span>
        </div>
        <div class="stat-trend danger">
          <span>超时率 {{ ((data.timeoutRate || 0) * 100).toFixed(1) }}%</span>
        </div>
      </div>
    </div>

    <!-- 第二行 -->
    <el-row :gutter="20" style="margin-top: 24px;">
      <!-- 本月数据概览 -->
      <el-col :span="isAdmin ? 12 : 24">
        <el-card class="info-card">
          <template #header>
            <div class="card-title-row">
              <el-icon><DataLine /></el-icon><span>本月数据概览</span>
            </div>
          </template>
          <div class="overview-grid">
            <div class="ov-item">
              <div class="ov-value">{{ data.monthInbound || 0 }}</div>
              <div class="ov-label">本月入库</div>
              <div class="ov-bar"><div class="ov-fill blue" :style="{ width: ovWidth(data.monthInbound) }"></div></div>
            </div>
            <div class="ov-item">
              <div class="ov-value">{{ data.monthPickup || 0 }}</div>
              <div class="ov-label">本月取件</div>
              <div class="ov-bar"><div class="ov-fill green" :style="{ width: ovWidth(data.monthPickup) }"></div></div>
            </div>
            <div class="ov-item">
              <div class="ov-value">{{ ((data.timeoutRate || 0) * 100).toFixed(1) }}%</div>
              <div class="ov-label">超时率</div>
              <div class="ov-bar"><div class="ov-fill orange" :style="{ width: (data.timeoutRate * 300) + '%' }"></div></div>
            </div>
            <div class="ov-item">
              <div class="ov-value">{{ data.totalPending || 0 }}</div>
              <div class="ov-label">待取总数</div>
              <div class="ov-bar"><div class="ov-fill purple" :style="{ width: ovWidth(data.totalPending) }"></div></div>
            </div>
          </div>
        </el-card>
      </el-col>

      <!-- 操作日志 / 快捷操作 -->
      <el-col :span="12" v-if="isAdmin">
        <el-card class="info-card">
          <template #header>
            <div class="card-title-row">
              <el-icon><Document /></el-icon><span>最近操作</span>
            </div>
          </template>
          <div class="log-list">
            <div v-for="(log, idx) in logs.slice(0, 5)" :key="log.id" class="log-item">
              <div class="log-dot" :class="getLogColor(log.operationType)"></div>
              <div class="log-body">
                <div class="log-top">
                  <span class="log-type">{{ log.operationType }}</span>
                  <span class="log-time">{{ formatTime(log.createTime) }}</span>
                </div>
                <p class="log-desc">{{ log.description }}</p>
              </div>
            </div>
            <el-empty v-if="logs.length === 0" description="暂无记录" :image-size="48" />
          </div>
        </el-card>
      </el-col>

      <el-col :span="12" v-else>
        <el-card class="info-card quick-actions">
          <template #header>
            <div class="card-title-row">
              <el-icon><Guide /></el-icon><span>快捷操作</span>
            </div>
          </template>
          <div class="action-grid">
            <router-link to="/inbound" class="action-btn action-blue">
              <el-icon :size="28"><Box /></el-icon>
              <span>快递入库</span>
            </router-link>
            <router-link to="/pickup" class="action-btn action-green">
              <el-icon :size="28"><Checked /></el-icon>
              <span>快递取件</span>
            </router-link>
            <router-link to="/query" class="action-btn action-orange">
              <el-icon :size="28"><Search /></el-icon>
              <span>查询导出</span>
            </router-link>
            <router-link to="/statistics" class="action-btn action-purple">
              <el-icon :size="28"><PieChart /></el-icon>
              <span>数据统计</span>
            </router-link>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getDashboard, getOperationLogs } from '../api'

const data = ref({})
const logs = ref([])
const isAdmin = ref(false)

onMounted(async () => {
  const user = JSON.parse(localStorage.getItem('user') || '{}')
  isAdmin.value = user.role === 'ADMIN'

  const res = await getDashboard()
  data.value = res.data

  if (isAdmin.value) {
    const logRes = await getOperationLogs(20)
    logs.value = logRes.data
  }
})

const ovWidth = (val) => Math.min((val || 0) / 2, 100) + '%'
const formatTime = (t) => t ? t.substring(5, 16) : ''
const getLogColor = (type) => {
  if (type.includes('取件')) return 'green'
  if (type.includes('异常') || type.includes('退回')) return 'red'
  return 'blue'
}
</script>

<style scoped>
.dashboard-page { animation: fadeInUp 0.5s ease; }

@keyframes fadeInUp {
  from { opacity: 0; transform: translateY(16px); }
  to { opacity: 1; transform: translateY(0); }
}

/* ====== 统计卡片 ====== */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}

.stat-card {
  background: #fff;
  border-radius: var(--radius-md);
  padding: 24px;
  position: relative;
  overflow: hidden;
  box-shadow: var(--shadow-sm);
  transition: all var(--transition-normal);
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.stat-card:hover {
  box-shadow: var(--shadow-lg);
  transform: translateY(-3px);
}

.stat-card::before {
  content: '';
  position: absolute;
  top: 0; left: 0; right: 0; height: 4px;
}

.stat-inbound::before { background: linear-gradient(90deg, #6366f1, #8b5cf6); }
.stat-pickup::before { background: linear-gradient(90deg, #10b981, #34d399); }
.stat-pending::before { background: linear-gradient(90deg, #f59e0b, #fbbf24); }
.stat-timeout::before { background: linear-gradient(90deg, #ef4444, #f87171); }

.stat-icon-wrap {
  width: 48px; height: 48px;
  border-radius: var(--radius-md);
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0;
}
.stat-icon-wrap svg { width: 24px; height: 24px; }
.stat-inbound .stat-icon-wrap { background: #eef2ff; color: #6366f1; }
.stat-pickup .stat-icon-wrap { background: #ecfdf5; color: #10b981; }
.stat-pending .stat-icon-wrap { background: #fffbeb; color: #f59e0b; }
.stat-timeout .stat-icon-wrap { background: #fef2f2; color: #ef4444; }

.stat-info { display: flex; flex-direction: column; gap: 2px; }
.stat-number {
  font-size: 32px;
  font-weight: 800;
  line-height: 1.1;
  letter-spacing: -0.5px;
}
.stat-inbound .stat-number { color: #4f46e5; }
.stat-pickup .stat-number { color: #059669; }
.stat-pending .stat-number { color: #d97706; }
.stat-timeout .stat-number { color: #dc2626; }

.stat-label {
  font-size: 13px;
  color: var(--color-text-muted);
  font-weight: 500;
}

.stat-trend {
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 20px;
  align-self: flex-start;
  font-weight: 500;
}
.stat-trend.up { background: #ecfdf5; color: #059669; }
.stat-trend.neutral { background: #f1f5f9; color: #64748b; }
.stat-trend.danger { background: #fef2f2; color: #dc2626; }

/* ====== 卡片标题行 ====== */
.card-title-row {
  display: flex; align-items: center; gap: 8px;
  font-weight: 600; font-size: 15px; color: var(--color-text);
}
.info-card { height: 100%; }

/* ====== 概览网格 ====== */
.overview-grid {
  display: grid; grid-template-columns: 1fr 1fr; gap: 20px;
}
.ov-item { text-align: center; padding: 12px 0; }
.ov-value {
  font-size: 28px; font-weight: 800; color: var(--color-text);
  margin-bottom: 4px;
}
.ov-label { font-size: 13px; color: var(--color-text-muted); margin-bottom: 8px; }
.ov-bar {
  height: 4px; background: #f1f5f9; border-radius: 2px; overflow: hidden;
}
.ov-fill { height: 100%; border-radius: 2px; transition: width 0.8s ease; }
.ov-fill.blue { background: linear-gradient(90deg, #6366f1, #a78bfa); }
.ov-fill.green { background: linear-gradient(90deg, #10b981, #6ee7b7); }
.ov-fill.orange { background: linear-gradient(90deg, #f59e0b, #fcd34d); }
.ov-fill.purple { background: linear-gradient(90deg, #8b5cf6, #c4b5fd); }

/* ====== 操作日志 ====== */
.log-list { max-height: 280px; overflow-y: auto; }
.log-item {
  display: flex; gap: 12px; padding: 10px 0;
  border-bottom: 1px solid #f1f5f9;
  transition: background var(--transition-fast);
}
.log-item:last-child { border-bottom: none; }
.log-item:hover { background: #fafbff; border-radius: var(--radius-sm); }

.log-dot {
  width: 8px; height: 8px; border-radius: 50%;
  margin-top: 6px; flex-shrink: 0;
}
.log-dot.blue { background: #6366f1; }
.log-dot.green { background: #10b981; }
.log-dot.red { background: #ef4444; }

.log-body { flex: 1; min-width: 0; }
.log-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 2px; }
.log-type { font-weight: 600; font-size: 13px; color: var(--color-text); }
.log-time { font-size: 11px; color: var(--color-text-muted); }
.log-desc { font-size: 12px; color: var(--color-text-secondary); margin: 0; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

/* ====== 快捷操作 ====== */
.action-grid {
  display: grid; grid-template-columns: 1fr 1fr; gap: 14px; padding: 10px 0;
}
.action-btn {
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  gap: 10px; padding: 22px 16px; border-radius: var(--radius-md);
  text-decoration: none; transition: all var(--transition-normal);
  cursor: pointer;
}
.action-btn span { font-weight: 600; font-size: 13px; }
.action-btn:hover { transform: translateY(-3px); box-shadow: var(--shadow-lg); }
.action-blue { background: #eef2ff; color: #4f46e5; }
.action-blue:hover { background: #6366f1; color: #fff; }
.action-green { background: #ecfdf5; color: #059669; }
.action-green:hover { background: #10b981; color: #fff; }
.action-orange { background: #fffbeb; color: #d97706; }
.action-orange:hover { background: #f59e0b; color: #fff; }
.action-purple { background: #f5f3ff; color: #7c3aed; }
.action-purple:hover { background: #8b5cf6; color: #fff; }

/* 响应式 */
@media (max-width: 1200px) {
  .stats-grid { grid-template-columns: repeat(2, 1fr); }
}
</style>
