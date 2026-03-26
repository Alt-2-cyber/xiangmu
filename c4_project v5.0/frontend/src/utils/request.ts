import axios, { AxiosInstance, AxiosRequestConfig, AxiosResponse } from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

export interface TraceRecord {
  traceId: string
  method: string
  url: string
  status: number
  at: string
}

const traceRecords: TraceRecord[] = []

export const getTraceRecords = () => traceRecords.slice(0, 30)

// 创建 axios 实例
const service: AxiosInstance = axios.create({
  baseURL: '/api/v1',
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json',
  },
})

// 请求拦截器
service.interceptors.request.use(
  (config) => {
    const userStore = useUserStore()
    if (userStore.token) {
      config.headers.Authorization = `Bearer ${userStore.token}`
    }
    return config
  },
  (error) => {
    console.error('Request error:', error)
    return Promise.reject(error)
  }
)

// 响应拦截器
service.interceptors.response.use(
  (response: AxiosResponse) => {
    const res = response.data
    const traceId = response.headers?.['x-trace-id'] || res?.traceId || ''
    traceRecords.unshift({
      traceId,
      method: (response.config.method || 'get').toUpperCase(),
      url: response.config.url || '',
      status: response.status,
      at: new Date().toISOString(),
    })
    if (traceRecords.length > 30) traceRecords.length = 30

    // 统一响应结构：{ code, message, data }
    if (res && typeof res === 'object' && 'code' in res) {
      // 兼容两种成功码：0（规范）和 200（历史实现）
      if (res.code !== 0 && res.code !== 200) {
        ElMessage.error(res.message || '请求失败')
        return Promise.reject(new Error(res.message || '请求失败'))
      }
      return res.data
    }

    // 兼容旧结构：直接返回业务数据
    return res
  },
  (error) => {
    console.error('Response error:', error)
    if (error.response) {
      switch (error.response.status) {
        case 401:
          // 暂时禁用 401 跳转,避免循环
          // ElMessage.error('未授权，请重新登录')
          // const userStore = useUserStore()
          // userStore.logout()
          // window.location.href = '/login'
          console.warn('401 error, but login check is disabled')
          break
        case 403:
          ElMessage.error('拒绝访问')
          break
        case 404:
          // 404 错误不显示提示,让调用方处理
          console.warn('Resource not found:', error.config?.url)
          break
        case 500:
          // 500 错误不显示提示,让调用方处理
          console.error('Server error:', error.response.data)
          break
        case 503:
          // 503 错误不显示提示,让调用方处理
          console.warn('Service unavailable:', error.config?.url)
          break
        default:
          ElMessage.error(error.response.data?.message || '请求失败')
      }
    } else {
      // 网络错误不显示提示,让调用方处理
      console.error('Network error:', error.message)
    }
    return Promise.reject(error)
  }
)

// 封装请求方法
export const request = {
  get<T = any>(url: string, config?: AxiosRequestConfig): Promise<T> {
    return service.get(url, config)
  },

  post<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> {
    return service.post(url, data, config)
  },

  put<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> {
    return service.put(url, data, config)
  },

  delete<T = any>(url: string, config?: AxiosRequestConfig): Promise<T> {
    return service.delete(url, config)
  },

  patch<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> {
    return service.patch(url, data, config)
  },
}

export default service
