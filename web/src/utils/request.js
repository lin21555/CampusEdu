import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import router from '@/router'

// 创建 axios 实例
const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || '/api',
  timeout: 15000
})

// ========== 请求拦截器 ==========
request.interceptors.request.use(
  (config) => {
    const userStore = useUserStore()
    if (userStore.token) {
      config.headers.Authorization = `Bearer ${userStore.token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// ========== 响应拦截器 ==========
request.interceptors.response.use(
  (response) => {
    const { code, message, data } = response.data || {}
    // 业务码 200 → 成功
    if (code === 200) {
      return data
    }
    // 401 → 跳登录
    if (code === 401) {
      ElMessage.warning('登录已失效，请重新登录')
      const userStore = useUserStore()
      userStore.clear()
      router.push({ name: 'Login' })
      return Promise.reject(new Error(message || '未登录'))
    }
    // 403 → 跳无权限
    if (code === 403) {
      ElMessage.error(message || '无权限')
      router.push({ name: 'Forbidden' })
      return Promise.reject(new Error(message || '无权限'))
    }
    // 其它业务错误
    ElMessage.error(message || '请求失败')
    return Promise.reject(new Error(message || '请求失败'))
  },
  (error) => {
    // 网络错误 / HTTP 错误
    const status = error.response?.status
    if (status === 401) {
      ElMessage.warning('登录已失效，请重新登录')
      const userStore = useUserStore()
      userStore.clear()
      router.push({ name: 'Login' })
    } else if (status === 403) {
      ElMessage.error('无权限')
    } else {
      ElMessage.error(error.message || '网络异常')
    }
    return Promise.reject(error)
  }
)

export default request
