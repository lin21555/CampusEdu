import request from '@/utils/request'

// 认证相关 API
export const authApi = {
  /** 登录 */
  login: (data) => request.post('/auth/login', data),

  /** 学生自助注册 */
  register: (data) => request.post('/auth/register', data),

  /** 获取当前登录用户信息 */
  me: () => request.get('/auth/me')
}
