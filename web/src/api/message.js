import request from '@/utils/request'

/**
 * 留言模块 API（学生 ↔ 教师，ADMIN 也可参与）
 */
export const messageApi = {
  // 会话列表（左侧）
  conversations: () => request.get('/message/conversations'),
  // 单个会话（树形）
  thread: (peerId, courseId) =>
    request.get('/message/thread', { params: { peerId, courseId } }),
  // 发送 / 回复
  send: (data) => request.post('/message', data),
  // 标记已读
  markRead: (peerId, courseId) =>
    request.post('/message/read', null, { params: { peerId, courseId } }),
  // 未读总数
  unreadCount: () => request.get('/message/unread-count'),
  // 可选收件人列表
  peers: () => request.get('/message/peers')
}