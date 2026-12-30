export function formatNumber(value, digits = 0) {
  if (value === null || value === undefined || value === '') return '—'
  const number = Number(value)
  if (Number.isNaN(number)) return '—'
  return number.toFixed(digits)
}

export function formatScore(value) {
  if (value === null || value === undefined || value === '') return '—'
  const number = Number(value)
  return Number.isInteger(number) ? String(number) : number.toFixed(1)
}

export function formatDate(value, withTime = false) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value).replace('T', ' ')
  const pad = (n) => String(n).padStart(2, '0')
  const base = `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
  return withTime ? `${base} ${pad(date.getHours())}:${pad(date.getMinutes())}` : base
}

export function formatShortDate(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)
  return `${String(date.getMonth() + 1).padStart(2, '0')}/${String(date.getDate()).padStart(2, '0')}`
}

export function initials(name = '') {
  return String(name).trim().slice(0, 1) || '成'
}

export function scoreClass(score) {
  if (score === null || score === undefined || score === '') return 'neutral'
  const value = Number(score)
  if (value >= 90) return 'excellent'
  if (value >= 80) return 'good'
  if (value >= 70) return 'medium'
  if (value >= 60) return 'pass'
  return 'fail'
}

export function levelOf(score) {
  if (score === null || score === undefined || score === '' || Number.isNaN(Number(score))) return '—'
  const value = Number(score)
  if (value >= 90) return '优秀'
  if (value >= 80) return '良好'
  if (value >= 70) return '中等'
  if (value >= 60) return '及格'
  return '不及格'
}

export const STATUS_LABEL = {
  ACTIVE: '在籍',
  INACTIVE: '停用',
  PENDING: '待审核',
  DRAFT: '草稿',
  PUBLISHED: '已发布',
}

export const ROLE_LABEL = { ADMIN: '教务管理员', TEACHER: '授课教师', STUDENT: '学生' }

export function greeting() {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 11) return '上午好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
}
