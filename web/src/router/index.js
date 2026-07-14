import { createRouter, createWebHashHistory } from 'vue-router'
import { useUserStore } from '@/store/user'

// 路由表：所有 view 懒加载
const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/Index.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/login/Register.vue'),
    meta: { public: true, title: '注册' }
  },
  {
    path: '/403',
    name: 'Forbidden',
    component: () => import('@/views/error/403.vue'),
    meta: { public: true, title: '无权限' }
  },
  {
    path: '/',
    component: () => import('@/layouts/AppLayout.vue'),
    redirect: '/home',
    children: [
      // === 管理员后台 ===
      {
        path: 'admin/dashboard',
        name: 'AdminDashboard',
        component: () => import('@/views/admin/Dashboard.vue'),
        meta: { roles: ['ADMIN'], title: '管理员仪表盘' }
      },
      {
        path: 'admin/category',
        name: 'AdminCategory',
        component: () => import('@/views/admin/Category.vue'),
        meta: { roles: ['ADMIN'], title: '课程分类' }
      },
      {
        path: 'admin/courses',
        name: 'AdminCourses',
        component: () => import('@/views/teacher/Course.vue'),
        meta: { roles: ['ADMIN'], title: '课程管理（管理端）' }
      },
      // === 教师后台 ===
      {
        path: 'teacher/dashboard',
        name: 'TeacherDashboard',
        component: () => import('@/views/teacher/Dashboard.vue'),
        meta: { roles: ['TEACHER'], title: '教师仪表盘' }
      },
      {
        path: 'teacher/courses',
        name: 'TeacherCourses',
        component: () => import('@/views/teacher/Course.vue'),
        meta: { roles: ['TEACHER', 'ADMIN'], title: '课程管理' }
      },
      {
        path: 'teacher/course/:id',
        name: 'TeacherCourseDetail',
        component: () => import('@/views/teacher/CourseDetail.vue'),
        meta: { roles: ['TEACHER', 'ADMIN'], title: '课程详情' }
      },
      {
        path: 'teacher/chapter',
        name: 'TeacherChapter',
        component: () => import('@/views/teacher/Chapter.vue'),
        meta: { roles: ['TEACHER', 'ADMIN'], title: '章节管理' }
      },
      {
        path: 'teacher/question',
        name: 'TeacherQuestion',
        component: () => import('@/views/teacher/QuestionBank.vue'),
        meta: { roles: ['TEACHER', 'ADMIN'], title: '题库管理' }
      },
      {
        path: 'teacher/paper',
        name: 'TeacherPaper',
        component: () => import('@/views/teacher/Paper.vue'),
        meta: { roles: ['TEACHER', 'ADMIN'], title: '试卷管理' }
      },
      {
        path: 'teacher/exam',
        name: 'TeacherExam',
        component: () => import('@/views/teacher/Exam.vue'),
        meta: { roles: ['TEACHER', 'ADMIN'], title: '考试管理' }
      },
      {
        path: 'teacher/messages',
        name: 'TeacherMessages',
        component: () => import('@/views/message/Index.vue'),
        meta: { roles: ['TEACHER', 'ADMIN'], title: '留言中心' }
      },
      // === 学生前台 ===
      {
        path: 'home',
        name: 'Home',
        component: () => import('@/views/student/Dashboard.vue'),
        meta: { roles: ['STUDENT'], title: '首页' }
      },
      {
        path: 'courses',
        name: 'StudentCourses',
        component: () => import('@/views/student/Courses.vue'),
        meta: { roles: ['STUDENT'], title: '课程中心' }
      },
      {
        path: 'course/:id',
        name: 'StudentCourseDetail',
        component: () => import('@/views/student/CourseDetail.vue'),
        meta: { roles: ['STUDENT'], title: '课程详情' }
      },
      {
        path: 'my-courses',
        name: 'StudentMyCourses',
        component: () => import('@/views/student/MyCourses.vue'),
        meta: { roles: ['STUDENT'], title: '我的学习' }
      },
      {
        path: 'notes',
        name: 'StudentNotes',
        component: () => import('@/views/student/Notes.vue'),
        meta: { roles: ['STUDENT'], title: '我的笔记' }
      },
      {
        path: 'exam',
        name: 'StudentExam',
        component: () => import('@/views/student/Exam.vue'),
        meta: { roles: ['STUDENT'], title: '考试中心' }
      },
      {
        path: 'exam/take/:recordId',
        name: 'StudentExamTake',
        component: () => import('@/views/student/ExamTake.vue'),
        meta: { roles: ['STUDENT'], title: '正在答题' }
      },
      {
        path: 'exam/records',
        name: 'StudentExamRecords',
        component: () => import('@/views/student/ExamRecords.vue'),
        meta: { roles: ['STUDENT'], title: '我的成绩' }
      },
      {
        path: 'wrong-book',
        name: 'StudentWrongBook',
        component: () => import('@/views/student/WrongBook.vue'),
        meta: { roles: ['STUDENT'], title: '错题本' }
      },
      {
        path: 'messages',
        name: 'StudentMessages',
        component: () => import('@/views/message/Index.vue'),
        meta: { roles: ['STUDENT', 'ADMIN'], title: '留言中心' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/error/404.vue'),
    meta: { public: true, title: '页面不存在' }
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

// ========== 路由守卫 ==========
router.beforeEach(async (to) => {
  const userStore = useUserStore()
  // 公开页直接放行
  if (to.meta.public) return true

  // 未登录 → 跳登录
  if (!userStore.isLoggedIn) {
    return { name: 'Login', query: { redirect: to.fullPath } }
  }

  // 角色不匹配 → 跳 403
  const allowRoles = to.meta.roles
  if (allowRoles && allowRoles.length > 0 && !allowRoles.includes(userStore.role)) {
    return { name: 'Forbidden' }
  }

  // 已有 token 但 store 没 userInfo（刷新页面）→ 拉一次 /me
  if (userStore.token && !userStore.userInfo) {
    try {
      await userStore.fetchMe()
    } catch (e) {
      userStore.clear()
      return { name: 'Login' }
    }
  }

  return true
})

router.afterEach((to) => {
  if (to.meta.title) {
    document.title = `${to.meta.title} - 在线课程学习平台`
  }
})

export default router
