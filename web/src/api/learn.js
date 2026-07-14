import request from '@/utils/request'

/**
 * 学习域 API
 * - 选课 / 我的学习
 * - 进度上报
 * - 笔记 CRUD
 */
export const learnApi = {
  // ===== 选课 =====
  enroll: (courseId) => request.post('/learn/enroll', null, { params: { courseId } }),
  unenroll: (courseId) => request.delete(`/learn/enroll/${courseId}`),
  isEnrolled: (courseId) => request.get(`/learn/enrolled/${courseId}`),
  myCourses: () => request.get('/learn/my-courses'),

  // ===== 学习进度 =====
  reportProgress: (data) => request.post('/learn/progress', data),
  getProgress: (videoId) => request.get(`/learn/progress/${videoId}`),
  flushProgress: (videoId, watchedSec, durationSec) =>
    request.post('/learn/progress/flush', null, {
      params: { videoId, watchedSec, durationSec }
    }),

  // ===== 笔记 =====
  saveNote: (data) => request.post('/learn/note', data),
  deleteNote: (id) => request.delete(`/learn/note/${id}`),
  noteDetail: (id) => request.get(`/learn/note/${id}`),
  notePage: (params) => request.get('/learn/note', { params })
}