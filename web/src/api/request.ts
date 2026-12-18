import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

const instance = axios.create({
  baseURL: '/api/v1',
  timeout: 20000
})

instance.interceptors.request.use((config) => {
  const token = localStorage.getItem('agri_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

instance.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 0) return body.data
      ElMessage.error(body.message || '请求失败')
      if (body.code === 401) {
        localStorage.removeItem('agri_token')
        localStorage.removeItem('agri_profile')
        router.push('/login')
      }
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body
  },
  (error) => {
    const status = error?.response?.status
    if (status === 401) {
      localStorage.removeItem('agri_token')
      localStorage.removeItem('agri_profile')
      router.push('/login')
    }
    ElMessage.error(error?.response?.data?.message || error.message || '网络异常')
    return Promise.reject(error)
  }
)

const http = {
  get<T>(url: string, config?: any): Promise<T> {
    return instance.get(url, config) as unknown as Promise<T>
  },
  post<T>(url: string, data?: any, config?: any): Promise<T> {
    return instance.post(url, data, config) as unknown as Promise<T>
  },
  put<T>(url: string, data?: any, config?: any): Promise<T> {
    return instance.put(url, data, config) as unknown as Promise<T>
  }
}

export default http
