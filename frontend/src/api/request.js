import { showSuccess, showError, showWarning, showInfo } from '@/utils/message'
import axios from 'axios'


const request = axios.create({
  baseURL: '/api',
  timeout: 20000
})

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('fe_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body.code === 'number' && body.code !== 200) {
      showError(body.message || '操作失败')
      return Promise.reject(new Error(body.message || '操作失败'))
    }
    return body.data
  },
  (error) => {
    const status = error.response?.status
    const message = error.response?.data?.message
    if (status === 401) {
      localStorage.removeItem('fe_token')
      localStorage.removeItem('fe_user')
      showError(message || '登录已过期，请重新登录')
      if (!location.pathname.startsWith('/login')) {
        location.href = `/login?redirect=${encodeURIComponent(location.pathname + location.search)}`
      }
    } else if (status === 403) {
      showError(message || '没有操作权限')
    } else {
      showError(message || '网络异常，请稍后重试')
    }
    return Promise.reject(error)
  }
)

export default request