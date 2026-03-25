// 用户相关类型
export interface User {
  id: string
  username: string
  role: string
  token: string
}

// 告警相关类型
export interface Alert {
  id: string
  level: 'critical' | 'high' | 'medium' | 'low'
  title: string
  message: string
  source: string
  timestamp: string
  status: 'pending' | 'processing' | 'resolved'
  eventId?: string
  traceId?: string
  aggregated?: boolean
  aggregationCount?: number
  details?: Record<string, any>
}

// 策略相关类型
export interface Policy {
  id: string
  name: string
  type: 'access_control' | 'data_protection' | 'threat_detection' | 'compliance'
  description: string
  content: string
  status: 'active' | 'inactive' | 'draft'
  version: number
  createdAt: string
  updatedAt: string
  createdBy: string
}

export interface PolicyVersion {
  version: number
  content: string
  createdAt: string
  createdBy: string
  changeReason: string
}

// 区块链存证相关类型
export interface Evidence {
  id: string
  eventId: string
  transactionId: string
  blockNumber: number
  timestamp: string
  hash: string
  verified: boolean
  data?: Record<string, any>
}

// 攻防演练相关类型
export interface AttackReport {
  id: string
  name: string
  type: string
  status: 'pending' | 'running' | 'completed' | 'failed'
  startTime: string
  endTime?: string
  results: AttackResult[]
  summary: {
    total: number
    success: number
    failed: number
    blocked: number
  }
}

export interface AttackResult {
  id: string
  type: string
  target: string
  payload: string
  success: boolean
  blocked: boolean
  responseTime: number
  timestamp: string
}

// 仪表盘统计类型
export interface DashboardStats {
  totalAttacks: number
  blockedAttacks: number
  blockRate: number
  activeAlerts: number
  activePolicies: number
  attackTrend: TrendData[]
  alertDistribution: DistributionData[]
  topAttackTypes: DistributionData[]
}

export interface TrendData {
  time: string
  value: number
}

export interface DistributionData {
  name: string
  value: number
}

// API 响应类型
export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
  traceId: string
  timestamp: number
}

export interface PageResponse<T> {
  content: T[]
  totalElements: number
  totalPages: number
  size: number
  number: number
}
