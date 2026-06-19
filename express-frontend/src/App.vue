<template>
  <ErrorBoundary>
    <router-view />
  </ErrorBoundary>
</template>

<script setup>
import { defineComponent, h } from 'vue'
import { ElResult, ElButton } from 'element-plus'

// 错误边界组件 — 捕获子组件渲染异常，防止白屏
const ErrorBoundary = defineComponent({
  name: 'ErrorBoundary',
  data() {
    return { hasError: false, error: null }
  },
  errorCaptured(err, instance, info) {
    console.error('[ErrorBoundary]', err, info)
    this.hasError = true
    this.error = err
    return false // 阻止继续向上传播
  },
  render() {
    if (this.hasError) {
      return h('div', {
        style: 'display:flex;align-items:center;justify-content:center;min-height:100vh;background:#f8fafc;'
      }, [
        h(ElResult, {
          icon: 'warning',
          title: '页面加载出错',
          subTitle: this.error?.message || '请刷新页面重试',
        }, {
          extra: () => h(ElButton, {
            type: 'primary',
            onClick: () => window.location.reload()
          }, () => '刷新页面')
        })
      ])
    }
    return this.$slots.default ? this.$slots.default() : null
  }
})
</script>

<style>
/* ========================================
   全局主题：精致暖调极简主义
   主色：深海蓝 #1e293b | 点缀：珊瑚橙 #e8734a
   ======================================== */

/* 字体：优先使用系统字体，避免外部CDN加载失败导致白屏 */
/* Noto Sans SC / DM Sans 回退到系统字体栈 */

:root {
  /* ---- 主色调 ---- */
  --color-primary: #6366f1;
  --color-primary-light: #818cf8;
  --color-primary-dark: #4f46e5;

  /* ---- 功能色 ---- */
  --color-success: #10b981;
  --color-warning: #f59e0b;
  --color-danger: #ef4444;
  --color-info: #06b6d4;

  /* ---- 中性色 ---- */
  --color-bg: #f8fafc;
  --color-bg-warm: #fef7ed;
  --color-surface: #ffffff;
  --color-sidebar: #0f172a;
  --color-sidebar-hover: #1e293b;
  --color-sidebar-active: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
  --color-border: #e2e8f0;
  --color-text: #1e293b;
  --color-text-secondary: #64748b;
  --color-text-muted: #94a3b8;

  /* ---- 阴影 ---- */
  --shadow-sm: 0 1px 3px rgba(0,0,0,0.04);
  --shadow-md: 0 4px 12px rgba(0,0,0,0.06);
  --shadow-lg: 0 10px 30px rgba(0,0,0,0.08);
  --shadow-glow: 0 0 20px rgba(99,102,241,0.15);

  /* ---- 圆角 ---- */
  --radius-sm: 8px;
  --radius-md: 12px;
  --radius-lg: 16px;
  --radius-xl: 20px;

  /* ---- 过渡 ---- */
  --transition-fast: 0.15s ease;
  --transition-normal: 0.25s ease;
  --transition-slow: 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}

/* ---- 全局重置 ---- */
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, "Noto Sans SC", "PingFang SC", "Microsoft YaHei", sans-serif;
  color: var(--color-text);
  background: var(--color-bg);
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  line-height: 1.6;
}

/* ---- Element Plus 覆盖 ---- */

/* 卡片统一风格 */
.el-card {
  border-radius: var(--radius-md) !important;
  border: 1px solid var(--color-border) !important;
  box-shadow: var(--shadow-sm) !important;
  transition: box-shadow var(--transition-normal), transform var(--transition-normal) !important;
}
.el-card:hover {
  box-shadow: var(--shadow-md) !important;
}

.el-card__header {
  border-bottom: 1px solid var(--color-border) !important;
  padding: 14px 20px !important;
  font-weight: 600 !important;
  font-size: 14px !important;
  color: var(--color-text) !important;
  letter-spacing: 0.3px;
}

/* 表格优化 */
.el-table {
  border-radius: var(--radius-sm) !important;
  overflow: hidden;
}
.el-table th.el-table__cell {
  background: #f8fafc !important;
  color: var(--color-text-secondary) !important;
  font-weight: 600 !important;
  font-size: 13px !important;
  letter-spacing: 0.5px;
  text-transform: uppercase;
}
.el-table .el-table__row:hover > td {
  background: #f1f5f9 !important;
}

/* 表格列对齐 — 数字/日期/手机号右对齐 */
.el-table .el-table__cell {
  text-align: left !important;
}
.el-table th.el-table__cell.is-center,
.el-table td.el-table__cell.is-center {
  text-align: center !important;
}
.el-table th.el-table__cell.is-right,
.el-table td.el-table__cell.is-right {
  text-align: right !important;
}

/* 按钮优化 — 全部白字 */
.el-button {
  border-radius: var(--radius-sm) !important;
  font-weight: 500 !important;
  transition: all var(--transition-fast) !important;
}
.el-button--primary {
  background: linear-gradient(135deg, #6366f1, #8b5cf6) !important;
  border: none !important;
  color: #fff !important;
  box-shadow: 0 2px 8px rgba(99,102,241,0.25) !important;
}
.el-button--primary:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(99,102,241,0.35) !important;
}
.el-button--success {
  background: linear-gradient(135deg, #10b981, #34d399) !important;
  border: none !important;
  color: #fff !important;
}
.el-button--warning {
  background: linear-gradient(135deg, #f59e0b, #fbbf24) !important;
  border: none !important;
  color: #fff !important;
}
.el-button--danger {
  background: linear-gradient(135deg, #ef4444, #f87171) !important;
  border: none !important;
  color: #fff !important;
}
.el-button--info {
  background: linear-gradient(135deg, #64748b, #94a3b8) !important;
  border: none !important;
  color: #fff !important;
}

/* 输入框 */
.el-input__wrapper {
  border-radius: var(--radius-sm) !important;
  box-shadow: 0 0 0 1px var(--color-border) inset !important;
  transition: box-shadow var(--transition-fast) !important;
}
.el-input__wrapper:focus-within {
  box-shadow: 0 0 0 2px rgba(99,102,241,0.2) inset !important;
}

/* 选择器 */
.el-select .el-input__wrapper {
  border-radius: var(--radius-sm) !important;
}

/* 标签/Tag */
.el-tag {
  border-radius: 6px !important;
  font-weight: 500 !important;
  letter-spacing: 0.3px;
}

/* 分页 */
.el-pagination {
  gap: 4px;
}
.el-pagination .btn-prev,
.el-pagination .btn-next,
.el-pagination .el-pager li {
  border-radius: var(--radius-sm) !important;
  font-weight: 500;
}

/* 对话框 */
.el-dialog {
  border-radius: var(--radius-lg) !important;
  overflow: hidden;
}
.el-dialog__header {
  background: linear-gradient(135deg, #f8fafc, #f1f5f9);
  padding: 18px 24px !important;
  font-weight: 700 !important;
  font-size: 16px !important;
}
.el-dialog__body {
  padding: 24px !important;
}
.el-dialog__footer {
  padding: 16px 24px !important;
  border-top: 1px solid var(--color-border);
}

/* 描述列表 */
.el-descriptions__label {
  font-weight: 600 !important;
  color: var(--color-text-secondary) !important;
  background: #f8fafc !important;
}

/* 消息提示 */
.el-message {
  border-radius: var(--radius-sm) !important;
  box-shadow: var(--shadow-lg) !important;
  border: none !important;
}

/* 确认弹窗 */
.el-message-box {
  border-radius: var(--radius-lg) !important;
  overflow: hidden;
}

/* 表单 */
.el-form-item__label {
  font-weight: 500 !important;
  color: var(--color-text-secondary) !important;
}

/* 菜单 */
.el-menu-item {
  border-radius: var(--radius-sm) !important;
  margin: 2px 8px !important;
  height: 44px !important;
  line-height: 44px !important;
  transition: all var(--transition-fast) !important;
}
.el-menu-item.is-active {
  background: var(--color-sidebar-active) !important;
  color: #fff !important;
  box-shadow: var(--shadow-glow);
}
.el-menu-item:hover:not(.is-active) {
  background: var(--color-sidebar-hover) !important;
}

/* 时间线 */
.el-timeline-item__tail {
  border-left-color: var(--color-border);
}
.el-timeline-item__node {
  border-color: var(--color-primary-light);
}

/* 结果组件 */
.el-result__title {
  font-weight: 700 !important;
  color: var(--color-text) !important;
}

/* 滚动条美化 */
::-webkit-scrollbar { width: 6px; height: 6px; }
::-webkit-scrollbar-track { background: transparent; }
::-webkit-scrollbar-thumb {
  background: #cbd5e1;
  border-radius: 3px;
}
::-webkit-scrollbar-thumb:hover { background: #94a3b8; }

/* 页面切换动画 */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
