import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue'),
    meta: { noAuth: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('../views/Register.vue'),
    meta: { noAuth: true }
  },
  {
    path: '/forgot-password',
    name: 'ForgotPassword',
    component: () => import('../views/ForgotPassword.vue'),
    meta: { noAuth: true }
  },
  // 管理员/员工主布局
  {
    path: '/',
    component: () => import('../layout/MainLayout.vue'),
    redirect: '/dashboard',
    meta: { roles: ['ADMIN', 'STAFF'] },
    children: [
      {
        path: '/dashboard',
        name: 'Dashboard',
        component: () => import('../views/Dashboard.vue'),
        meta: { title: '首页' }
      },
      {
        path: '/employee',
        name: 'Employee',
        component: () => import('../views/Employee.vue'),
        meta: { title: '员工管理', role: 'ADMIN' }
      },
      {
        path: '/recipient-mgmt',
        name: 'RecipientMgmt',
        component: () => import('../views/RecipientMgmt.vue'),
        meta: { title: '取件人管理', role: 'ADMIN' }
      },
      {
        path: '/inbound',
        name: 'Inbound',
        component: () => import('../views/Inbound.vue'),
        meta: { title: '快递入库' }
      },
      {
        path: '/pickup',
        name: 'Pickup',
        component: () => import('../views/Pickup.vue'),
        meta: { title: '快递取件' }
      },
      {
        path: '/query',
        name: 'Query',
        component: () => import('../views/Query.vue'),
        meta: { title: '查询导出' }
      },
      {
        path: '/statistics',
        name: 'Statistics',
        component: () => import('../views/Statistics.vue'),
        meta: { title: '数据统计' }
      },
      {
        path: '/config',
        name: 'Config',
        component: () => import('../views/Config.vue'),
        meta: { title: '系统配置', role: 'ADMIN' }
      },
      {
        path: '/employee-profile',
        name: 'EmployeeProfile',
        component: () => import('../views/EmployeeProfile.vue'),
        meta: { title: '个人信息' }
      }
    ]
  },
  // 取件人布局
  {
    path: '/recipient',
    component: () => import('../layout/RecipientLayout.vue'),
    redirect: '/recipient/dashboard',
    meta: { roles: ['PICKUP_USER'] },
    children: [
      {
        path: '/recipient/dashboard',
        name: 'RecipientDashboard',
        component: () => import('../views/RecipientDashboard.vue'),
        meta: { title: '取件人首页' }
      },
      {
        path: '/recipient/pending',
        name: 'RecipientPending',
        component: () => import('../views/RecipientPending.vue'),
        meta: { title: '我的待取件' }
      },
      {
        path: '/recipient/history',
        name: 'RecipientHistory',
        component: () => import('../views/RecipientHistory.vue'),
        meta: { title: '历史取件' }
      },
      {
        path: '/recipient/profile',
        name: 'RecipientProfile',
        component: () => import('../views/RecipientProfile.vue'),
        meta: { title: '个人信息' }
      },
      {
        path: '/recipient/proxy',
        name: 'RecipientProxy',
        component: () => import('../views/RecipientProxy.vue'),
        meta: { title: '帮人代取' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  const user = JSON.parse(localStorage.getItem('user') || '{}')

  // 兼容：旧缓存中可能存的是 SUPER_ADMIN，统一视为 ADMIN
  const effectiveRole = (user.role === 'SUPER_ADMIN') ? 'ADMIN' : (user.role || 'STAFF')

  // 角色为空或异常时，默认视为员工（防止白屏）
  if (!effectiveRole) {
    localStorage.removeItem('token')
    localStorage.removeItem('user')
    next('/login')
    return
  }

  if (to.meta.noAuth) {
    if (token) {
      if (effectiveRole === 'PICKUP_USER') {
        next('/recipient/dashboard')
      } else {
        next('/dashboard')
      }
    } else {
      next()
    }
    return
  }

  if (!token) {
    next('/login')
    return
  }

  // 角色路由保护
  if (to.meta.roles) {
    if (!to.meta.roles.includes(effectiveRole)) {
      if (effectiveRole === 'PICKUP_USER') {
        next('/recipient/dashboard')
      } else {
        next('/dashboard')
      }
      return
    }
  }

  // 角色路由保护（管理员页面：仅ADMIN可访问）
  if (to.meta.role && to.meta.role === 'ADMIN') {
    if (effectiveRole !== 'ADMIN') {
      next('/dashboard')
      return
    }
  }

  next()
})

export default router