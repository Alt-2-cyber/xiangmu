import axios, { AxiosInstance, AxiosRequestConfig, AxiosResponse } from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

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
    if (res.code && res.code !== 200) {
      ElMessage.error(res.message || '请求失败')
      return Promise.reject(new Error(res.message || '请求失败'))
    }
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
