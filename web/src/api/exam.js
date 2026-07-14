import request from '@/utils/request'

// 教师 - 题库
export const teacherQuestionApi = {
  page: (params) => request.get('/teacher/question', { params }),
  detail: (id) => request.get(`/teacher/question/${id}`),
  save: (data) => request.post('/teacher/question', data),
  remove: (id) => request.delete(`/teacher/question/${id}`)
}

// 教师 - 试卷（章节测试 / 正式考试）
export const teacherPaperApi = {
  page: (params) => request.get('/teacher/paper', { params }),
  detail: (examType, id) => request.get(`/teacher/paper/${examType}/${id}`),
  save: (data) => request.post('/teacher/paper', data),
  remove: (examType, id) => request.delete(`/teacher/paper/${examType}/${id}`)
}

// 教师 - 考试管理（班级成绩 / 批改）
export const teacherExamApi = {
  classRecords: (params) => request.get('/teacher/exam/class-records', { params }),
  record: (recordId) => request.get(`/teacher/exam/record/${recordId}`),
  grade: (recordId, grades) => request.post(`/teacher/exam/record/${recordId}/grade`, grades)
}

// 学生 - 考试
export const studentExamApi = {
  available: () => request.get('/exam/available'),
  start: (examType, examId) => request.post('/exam/start', null, { params: { examType, examId } }),
  paper: (recordId) => request.get(`/exam/record/${recordId}/paper`),
  submit: (recordId, data) => request.post(`/exam/record/${recordId}/submit`, data),
  record: (recordId) => request.get(`/exam/record/${recordId}`),
  records: (params) => request.get('/exam/record', { params }),
  wrongBook: () => request.get('/exam/wrong-book')
}