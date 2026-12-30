import { reactive } from 'vue'
import api, { TOKEN_KEY } from '../api/http'

const USER_KEY = 'gradeflow_user'

export const auth = reactive({
  token: '',
  user: null,

  bootstrap() {
    this.token = localStorage.getItem(TOKEN_KEY) || ''
    try {
      this.user = JSON.parse(localStorage.getItem(USER_KEY) || 'null')
    } catch {
      this.user = null
    }
    if (!this.token) this.user = null
  },

  get isLoggedIn() {
    return Boolean(this.token && this.user)
  },

  get role() {
    return this.user?.role || ''
  },

  homePath() {
    return { ADMIN: '/admin', TEACHER: '/teacher', STUDENT: '/student' }[this.role] || '/login'
  },

  setSession(token, user) {
    this.token = token
    this.user = user
    localStorage.setItem(TOKEN_KEY, token)
    localStorage.setItem(USER_KEY, JSON.stringify(user))
  },

  setUser(user) {
    this.user = user
    localStorage.setItem(USER_KEY, JSON.stringify(user))
  },

  async login(username, password) {
    const data = await api('/api/auth/login', { method: 'POST', body: { username, password } })
    this.setSession(data.token, data.user)
    return data.user
  },

  clearSession() {
    this.token = ''
    this.user = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  },

  async logout() {
    try {
      await api('/api/auth/logout', { method: 'POST' })
    } catch {
      // 本地会话始终需要清理，即使令牌已过期或网络暂时不可用。
    }
    this.clearSession()
  },

  async refreshMe() {
    const user = await api('/api/auth/me')
    this.setUser(user)
    return user
  },
})

export const ROLE_LABEL = { ADMIN: '教务管理员', TEACHER: '授课教师', STUDENT: '学生' }
