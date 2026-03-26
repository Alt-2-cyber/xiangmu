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
      { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/Dashboard.vue'), meta: { title: '仪表盘', icon: 'Odometer' } },
      { path: 'alerts', name: 'Alerts', component: () => import('@/views/Alerts.vue'), meta: { title: '事件监控', icon: 'Bell' } },
      { path: 'policies', name: 'Policies', component: () => import('@/views/Policies.vue'), meta: { title: '策略管理', icon: 'Document' } },
      { path: 'evidences', name: 'Evidences', component: () => import('@/views/Evidences.vue'), meta: { title: '区块链存证', icon: 'Link' } },
      { path: 'attacks', name: 'Attacks', component: () => import('@/views/Attacks.vue'), meta: { title: '攻防演练', icon: 'Aim' } },
      { path: 'ai-pentest', name: 'AIPentest', component: () => import('@/views/AIPentest.vue'), meta: { title: 'AI自动化渗透', icon: 'Cpu' } },

      { path: 'threat-intel', name: 'ThreatIntel', component: () => import('@/views/ThreatIntel.vue'), meta: { title: '威胁情报', icon: 'DataLine' } },
      { path: 'siem', name: 'SIEM', component: () => import('@/views/SIEM.vue'), meta: { title: 'SIEM事件流', icon: 'Histogram' } },
      { path: 'forensics', name: 'Forensics', component: () => import('@/views/Forensics.vue'), meta: { title: '数字取证', icon: 'DocumentCopy' } },
      { path: 'playbooks', name: 'Playbooks', component: () => import('@/views/Playbooks.vue'), meta: { title: '响应编排', icon: 'Operation' } },
      { path: 'risk-center', name: 'RiskCenter', component: () => import('@/views/RiskCenter.vue'), meta: { title: '风险中心', icon: 'Warning' } },
      { path: 'asset-inventory', name: 'AssetInventory', component: () => import('@/views/AssetInventory.vue'), meta: { title: '资产台账', icon: 'Grid' } },
      { path: 'compliance', name: 'Compliance', component: () => import('@/views/Compliance.vue'), meta: { title: '合规中心', icon: 'Checked' } },
      { path: 'audit-center', name: 'AuditCenter', component: () => import('@/views/AuditCenter.vue'), meta: { title: '审计中心', icon: 'Tickets' } },
      { path: 'reports', name: 'Reports', component: () => import('@/views/Reports.vue'), meta: { title: '报表中心', icon: 'PieChart' } },
      { path: 'incident-center', name: 'IncidentCenter', component: () => import('@/views/IncidentCenter.vue'), meta: { title: '事件中心', icon: 'WarningFilled' } },
      { path: 'system-settings', name: 'SystemSettings', component: () => import('@/views/SystemSettings.vue'), meta: { title: '系统设置', icon: 'Setting' } },
      { path: 'users', name: 'UserManagement', component: () => import('@/views/UserManagement.vue'), meta: { title: '用户权限', icon: 'User' } },
      { path: 'api-keys', name: 'ApiKeys', component: () => import('@/views/ApiKeys.vue'), meta: { title: 'API密钥', icon: 'Key' } },
      { path: 'integrations', name: 'Integrations', component: () => import('@/views/Integrations.vue'), meta: { title: '集成中心', icon: 'Connection' } },
      { path: 'health-checks', name: 'HealthChecks', component: () => import('@/views/HealthChecks.vue'), meta: { title: '健康检查', icon: 'Monitor' } },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((_to, _from, next) => {
  next()
})

export default router
