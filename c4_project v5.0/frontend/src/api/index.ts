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

function toPageResponse<T>(raw: any): PageResponse<T> {
  if (raw && Array.isArray(raw.content)) {
    return raw as PageResponse<T>
  }
  if (Array.isArray(raw)) {
    return {
      content: raw,
      totalElements: raw.length,
      totalPages: 1,
      size: raw.length,
      number: 0,
    }
  }
  return {
    content: [],
    totalElements: 0,
    totalPages: 0,
    size: 0,
    number: 0,
  }
}

function normalizeEvidence(e: any): Evidence {
  return {
    id: e?.id || e?.eventId || '',
    eventId: e?.eventId || '',
    transactionId: e?.transactionId || e?.txId || '',
    blockNumber: Number(e?.blockNumber || 0),
    timestamp: e?.timestamp || '',
    hash: e?.hash || e?.evidenceHash || '',
    verified: Boolean(e?.verified ?? e?.exists ?? false),
    data: e?.data,
  }
}

function normalizeAttackReport(r: any): AttackReport {
  return {
    id: r?.id || '',
    name: r?.name || '',
    type: r?.type || 'comprehensive',
    status: r?.status || 'pending',
    startTime: r?.startTime || '',
    endTime: r?.endTime || '',
    results: (r?.results || []).map((x: any) => ({
      id: x?.id || '',
      type: x?.type || '',
      target: x?.target || '',
      payload: x?.payload || '',
      success: Boolean(x?.success),
      blocked: Boolean(x?.blocked),
      responseTime: Number(x?.responseTime ?? x?.responseTimeMs ?? 0),
      timestamp: x?.timestamp || '',
    })),
    summary: {
      total: Number(r?.summary?.total || 0),
      success: Number(r?.summary?.success || 0),
      failed: Number(r?.summary?.failed || 0),
      blocked: Number(r?.summary?.blocked || 0),
    },
  }
}

// 仪表盘 API
export const dashboardApi = {
  getStats(): Promise<DashboardStats> {
    return request.get('/dashboard/stats')
  },

  getAttackTrend(range: string = '7d'): Promise<any[]> {
    return request.get('/dashboard/attack-trend', { params: { range } })
  },
}

// 告警 API
export const alertApi = {
  async getList(params?: {
    level?: string
    status?: string
    page?: number
    size?: number
  }): Promise<PageResponse<Alert>> {
    const res = await request.get('/alerts', { params })
    const page = toPageResponse<any>(res)
    return {
      ...page,
      content: page.content.map((a: any) => ({
        id: a?.id || '',
        level: a?.level || 'low',
        title: a?.title || '',
        message: a?.message || '',
        source: a?.source || a?.sourceIp || '',
        timestamp: a?.timestamp || a?.createdAt || '',
        status: a?.status || 'pending',
        details: a?.details,
      })),
    }
  },

  getDetail(id: string): Promise<Alert> {
    return request.get(`/alerts/${id}`)
  },

  updateStatus(id: string, status: string): Promise<void> {
    return request.patch(`/alerts/${id}/status`, { status })
  },

  batchProcess(ids: string[], action: string): Promise<void> {
    return request.post('/alerts/batch', { ids, action })
  },
}

// 策略 API
export const policyApi = {
  async getList(params?: {
    type?: string
    status?: string
    page?: number
    size?: number
  }): Promise<PageResponse<Policy>> {
    const query = {
      page: params?.page ?? 0,
      size: params?.size ?? 20,
    }
    const res = await request.get('/policies/page', { params: query })
    return toPageResponse<Policy>(res)
  },

  getDetail(id: string): Promise<Policy> {
    return request.get(`/policies/${id}`)
  },

  create(data: Partial<Policy>): Promise<Policy> {
    return request.post('/policies', data)
  },

  update(id: string, data: Partial<Policy>): Promise<Policy> {
    return request.put(`/policies/${id}`, data)
  },

  delete(id: string): Promise<void> {
    return request.delete(`/policies/${id}`)
  },

  getVersions(id: string): Promise<PolicyVersion[]> {
    return request.get(`/policies/${id}/versions`)
  },

  rollback(id: string, version: number): Promise<Policy> {
    return request.post(`/policies/${id}/rollback/${version}`)
  },

  syncToOPA(id: string): Promise<void> {
    return request.post(`/policies/${id}/sync`)
  },
}

// 区块链存证 API
export const evidenceApi = {
  async getList(params?: {
    eventId?: string
    page?: number
    size?: number
  }): Promise<PageResponse<Evidence>> {
    if (params?.eventId && params.eventId.trim()) {
      try {
        const item = await request.get<any>(`/evidence/${params.eventId.trim()}`)
        return toPageResponse<Evidence>(item ? [normalizeEvidence(item)] : [])
      } catch {
        return toPageResponse<Evidence>([])
      }
    }

    const res = await request.get<any[]>('/evidence')
    const list = Array.isArray(res) ? res.map(normalizeEvidence) : []
    return toPageResponse<Evidence>(list)
  },

  async getDetail(eventId: string): Promise<Evidence> {
    const item = await request.get<any>(`/evidence/${eventId}`)
    return normalizeEvidence(item)
  },

  async getByEventId(eventId: string): Promise<Evidence> {
    const item = await request.get<any>(`/evidence/${eventId}`)
    return normalizeEvidence(item)
  },

  verify(hash: string): Promise<{ verified: boolean; message: string }> {
    return request.get('/evidence/verify', { params: { hash } })
  },

  async submit(data: { eventId: string; data: any }): Promise<Evidence> {
    const item = await request.post<any>('/evidence', data)
    return normalizeEvidence(item)
  },
}

// 攻防演练 API
export const attackApi = {
  async getReports(params?: {
    status?: string
    page?: number
    size?: number
  }): Promise<PageResponse<AttackReport>> {
    const res = await request.get('/attacks/reports', { params })
    const page = toPageResponse<any>(res)
    return {
      ...page,
      content: page.content.map(normalizeAttackReport),
    }
  },

  async getReportDetail(id: string): Promise<AttackReport> {
    const item = await request.get<any>(`/attacks/reports/${id}`)
    return normalizeAttackReport(item)
  },

  trigger(data: {
    name: string
    type: string
    targets?: string[]
    intensity?: 'low' | 'medium' | 'high'
    modules?: string[]
    threads?: number
    authorization?: string
    metadata?: Record<string, any>
  }): Promise<{ reportId: string }> {
    return request.post('/attacks/trigger', data)
  },

  stop(id: string): Promise<void> {
    return request.post(`/attacks/reports/${id}/stop`)
  },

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
  login(data: { username: string; password: string }): Promise<{
    token: string
    user: any
  }> {
    return request.post('/auth/login', data)
  },

  logout(): Promise<void> {
    return request.post('/auth/logout')
  },

  getCurrentUser(): Promise<any> {
    return request.get('/auth/user')
  },
}
