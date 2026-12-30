import { createRouter, createWebHistory } from 'vue-router'
import { auth } from '../stores/auth'
import AppShell from '../layouts/AppShell.vue'
import LoginView from '../views/LoginView.vue'
import RegisterView from '../views/RegisterView.vue'

const routes = [
  { path: '/', redirect: () => auth.isLoggedIn ? auth.homePath() : '/login' },
  { path: '/login', component: LoginView, meta: { public: true, title: '登录' } },
  { path: '/register', component: RegisterView, meta: { public: true, title: '学生注册' } },
  { path: '/admin', redirect: '/admin/dashboard' },
  { path: '/teacher', redirect: '/teacher/dashboard' },
  { path: '/student', redirect: '/student/dashboard' },
  {
    path: '/', component: AppShell, meta: { auth: true },
    children: [
      { path: 'profile', component: () => import('../views/ProfileView.vue'), meta: { title: '个人中心' } },
      { path: 'admin/dashboard', component: () => import('../views/admin/AdminDashboard.vue'), meta: { roles: ['ADMIN'], title: '教务工作台' } },
      { path: 'admin/students', component: () => import('../views/admin/StudentManage.vue'), meta: { roles: ['ADMIN'], title: '学生学籍' } },
      { path: 'admin/teachers', component: () => import('../views/admin/TeacherManage.vue'), meta: { roles: ['ADMIN'], title: '教师档案' } },
      { path: 'admin/academics', component: () => import('../views/admin/AcademicManage.vue'), meta: { roles: ['ADMIN'], title: '教学资源' } },
      { path: 'admin/offerings', component: () => import('../views/admin/OfferingManage.vue'), meta: { roles: ['ADMIN'], title: '教学班与成绩' } },
      { path: 'admin/grades', component: () => import('../views/admin/GradeQuery.vue'), meta: { roles: ['ADMIN'], title: '全校成绩' } },
      { path: 'admin/audit', component: () => import('../views/admin/AuditLogView.vue'), meta: { roles: ['ADMIN'], title: '成绩审计' } },
      { path: 'teacher/dashboard', component: () => import('../views/teacher/TeacherDashboard.vue'), meta: { roles: ['TEACHER'], title: '教师工作台' } },
      { path: 'teacher/grades', component: () => import('../views/teacher/GradeEntry.vue'), meta: { roles: ['TEACHER'], title: '成绩录入' } },
      { path: 'teacher/remedial', component: () => import('../views/teacher/RemedialManage.vue'), meta: { roles: ['TEACHER'], title: '补考重修' } },
      { path: 'student/dashboard', component: () => import('../views/student/StudentDashboard.vue'), meta: { roles: ['STUDENT'], title: '学习概览' } },
      { path: 'student/grades', component: () => import('../views/student/StudentGrades.vue'), meta: { roles: ['STUDENT'], title: '我的成绩单' } }
    ]
  },
  { path: '/:pathMatch(.*)*', component: () => import('../views/NotFoundView.vue'), meta: { public: true } }
]
const router = createRouter({ history: createWebHistory(), routes, scrollBehavior: () => ({ top: 0 }) })
router.beforeEach((to) => {
  document.title = (to.meta.title ? to.meta.title + ' · ' : '') + '大学生成绩管理系统'
  if (to.meta.public) return auth.isLoggedIn && ['/login', '/register'].includes(to.path) ? auth.homePath() : true
  if (!auth.isLoggedIn) return { path: '/login', query: { redirect: to.fullPath } }
  if (to.meta.roles && !to.meta.roles.includes(auth.role)) return auth.homePath()
  return true
})
window.addEventListener('gradeflow:unauthorized', () => { if (router.currentRoute.value.meta.auth) router.replace({ path: '/login', query: { expired: '1' } }) })
export default router
