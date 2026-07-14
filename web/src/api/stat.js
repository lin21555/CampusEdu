import request from '@/utils/request'

/**
 * 数据看板 API（按当前用户角色返回不同视角）
 */
export const statApi = {
  overview: (days = 7) => request.get('/stat/overview', { params: { days } })
}