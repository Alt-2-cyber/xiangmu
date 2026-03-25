import { createRouter, createWebHistory, RouteRecordRaw } from 'vue-router'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { requiresAuth: false },
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    redirect: '/dashboard',
    meta: { requiresAuth: true },
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '仪表盘', icon: 'Odometer' },
      },
      {
        path: 'alerts',
        name: 'Alerts',
        component: () => import('@/views/Alerts.vue'),
        meta: { title: '事件监控', icon: 'Bell' },
      },
      {
        path: 'policies',
        name: 'Policies',
        component: () => import('@/views/Policies.vue'),
        meta: { title: '策略管理', icon: 'Document' },
      },
      {
        path: 'evidences',
        name: 'Evidences',
        component: () => import('@/views/Evidences.vue'),
        meta: { title: '区块链存证', icon: 'Link' },
      },
      {
        path: 'attacks',
        name: 'Attacks',
        component: () => import('@/views/Attacks.vue'),
        meta: { title: '攻防演练', icon: 'Aim' },
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

// 路由守卫 - 暂时禁用登录验证
router.beforeEach((_to, _from, next) => {
  // 直接放行,不检查登录状态
  next()
})

export default router
