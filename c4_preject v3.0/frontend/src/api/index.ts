import { request } from '@/utils/request'
import type {
  DashboardStats,
  Alert,
  Policy,
  PolicyVersion,
  Evidence,
  AttackReport,
  PageResponse,
} from '@/types'

// 仪表盘 API
export const dashboardApi = {
  // 获取统计数据
  getStats(): Promise<DashboardStats> {
    return request.get('/dashboard/stats')
  },

  // 获取攻击趋势
  getAttackTrend(range: string = '7d'): Promise<any[]> {
    return request.get('/dashboard/attack-trend', { params: { range } })
  },
}

// 告警 API
export const alertApi = {
  // 获取告警列表
  getList(params?: {
    level?: string
    status?: string
    page?: number
    size?: number
  }): Promise<PageResponse<Alert>> {
    return request.get('/alerts', { params })
  },

  // 获取告警详情
  getDetail(id: string): Promise<Alert> {
    return request.get(`/alerts/${id}`)
  },

  // 更新告警状态
  updateStatus(id: string, status: string): Promise<void> {
    return request.patch(`/alerts/${id}/status`, { status })
  },

  // 批量处理告警
  batchProcess(ids: string[], action: string): Promise<void> {
    return request.post('/alerts/batch', { ids, action })
  },
}

// 策略 API
export const policyApi = {
  // 获取策略列表
  getList(params?: {
    type?: string
    status?: string
    page?: number
    size?: number
  }): Promise<PageResponse<Policy>> {
    return request.get('/policies', { params })
  },

  // 获取策略详情
  getDetail(id: string): Promise<Policy> {
    return request.get(`/policies/${id}`)
  },

  // 创建策略
  create(data: Partial<Policy>): Promise<Policy> {
    return request.post('/policies', data)
  },

  // 更新策略
  update(id: string, data: Partial<Policy>): Promise<Policy> {
    return request.put(`/policies/${id}`, data)
  },

  // 删除策略
  delete(id: string): Promise<void> {
    return request.delete(`/policies/${id}`)
  },

  // 获取策略版本历史
  getVersions(id: string): Promise<PolicyVersion[]> {
    return request.get(`/policies/${id}/versions`)
  },

  // 回滚到指定版本
  rollback(id: string, version: number): Promise<Policy> {
    return request.post(`/policies/${id}/rollback`, { version })
  },

  // 同步策略到 OPA
  syncToOPA(id: string): Promise<void> {
    return request.post(`/policies/${id}/sync`)
  },
}

// 区块链存证 API
export const evidenceApi = {
  // 查询存证列表
  getList(params?: {
    eventId?: string
    page?: number
    size?: number
  }): Promise<PageResponse<Evidence>> {
    return request.get('/evidences', { params })
  },

  // 查询存证详情
  getDetail(id: string): Promise<Evidence> {
    return request.get(`/evidences/${id}`)
  },

  // 根据事件 ID 查询存证
  getByEventId(eventId: string): Promise<Evidence> {
    return request.get(`/evidences/event/${eventId}`)
  },

  // 验证存证
  verify(id: string): Promise<{ verified: boolean; message: string }> {
    return request.post(`/evidences/${id}/verify`)
  },

  // 提交新存证
  submit(data: { eventId: string; data: any }): Promise<Evidence> {
    return request.post('/evidences', data)
  },
}

// 攻防演练 API
export const attackApi = {
  // 获取演练报告列表
  getReports(params?: {
    status?: string
    page?: number
    size?: number
  }): Promise<PageResponse<AttackReport>> {
    return request.get('/attacks/reports', { params })
  },

  // 获取演练报告详情
  getReportDetail(id: string): Promise<AttackReport> {
    return request.get(`/attacks/reports/${id}`)
  },

  // 触发演练
  trigger(data: {
    name: string
    type: string
    targets?: string[]
  }): Promise<{ reportId: string }> {
    return request.post('/attacks/trigger', data)
  },

  // 停止演练
  stop(id: string): Promise<void> {
    return request.post(`/attacks/reports/${id}/stop`)
  },

  // 获取演练进度
  getProgress(id: string): Promise<{
    status: string
    progress: number
    currentStep: string
  }> {
    return request.get(`/attacks/reports/${id}/progress`)
  },
}

// 认证 API
export const authApi = {
  // 登录
  login(data: { username: string; password: string }): Promise<{
    token: string
    user: any
  }> {
    return request.post('/auth/login', data)
  },

  // 登出
  logout(): Promise<void> {
    return request.post('/auth/logout')
  },

  // 获取当前用户信息
  getCurrentUser(): Promise<any> {
    return request.get('/auth/user')
  },
}
