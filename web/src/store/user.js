import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi } from '@/api/auth'

/**
 * 用户 Store
 * - 登录态 / token / 用户基本信息
 * - localStorage 持久化（刷新页面不丢）
 */
export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || 'null'))

  const isLoggedIn = computed(() => !!token.value)
  const role = computed(() => userInfo.value?.role || '')

  /** 登录：写 token + userInfo + 持久化 */
  async function login(form) {
    const data = await authApi.login(form)
    token.value = data.token
    userInfo.value = data.userInfo
    localStorage.setItem('token', data.token)
    localStorage.setItem('userInfo', JSON.stringify(data.userInfo))
    return data
  }

  /** 注册 */
  async function register(form) {
    return authApi.register(form)
  }

  /** 拉取 /me，更新 userInfo */
  async function fetchMe() {
    const data = await authApi.me()
    userInfo.value = data
    localStorage.setItem('userInfo', JSON.stringify(data))
    return data
  }

  /** 清空登录态（退出登录 / 401） */
  function clear() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  return {
    token,
    userInfo,
    isLoggedIn,
    role,
    login,
    register,
    fetchMe,
    clear
  }
})
