import request from '@/utils/request'

// 课程分类 API
export const categoryApi = {
  tree: () => request.get('/course/category/tree'),
  add: (data) => request.post('/course/category', data),
  update: (data) => request.put('/course/category', data),
  remove: (id) => request.delete(`/course/category/${id}`),
  toggleStatus: (id, status) => request.put(`/course/category/${id}/status`, null, { params: { status } })
}

// 课程 API
export const courseApi = {
  page: (params) => request.get('/course', { params }),
  detail: (id) => request.get(`/course/${id}`),
  add: (data) => request.post('/course', data),
  update: (data) => request.put('/course', data),
  remove: (id) => request.delete(`/course/${id}`),
  changeStatus: (id, status) => request.put(`/course/${id}/status`, null, { params: { status } }),
  myCourses: () => request.get('/course/mine'),
  chapterTree: (id) => request.get(`/course/${id}/chapters`),
  saveChapter: (data) => request.post('/course/chapter', data),
  deleteChapter: (id) => request.delete(`/course/chapter/${id}`)
}

// 视频 / 课件 API
export const courseFileApi = {
  uploadVideo: (formData) => request.post('/course/video/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  }),
  uploadFile: (formData) => request.post('/course/file/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  }),
  videoList: (courseId) => request.get(`/course/${courseId}/videos`),
  fileList: (courseId) => request.get(`/course/${courseId}/files`),
  deleteVideo: (id) => request.delete(`/course/video/${id}`),
  deleteFile: (id) => request.delete(`/course/file/${id}`),
  incFileDownload: (id) => request.post(`/course/file/${id}/download`)
}
