export const TOKEN_KEY = 'gradeflow_token'

export class ApiError extends Error {
  constructor(message, status = 0) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || ''
}

/**
 * 统一请求入口：自动附带 JWT、序列化查询参数，并把后端 ApiResponse 解包为 data。
 * 业务失败抛出 ApiError，页面只需展示友好的 message。
 */
export async function api(path, { method = 'GET', body, params, signal } = {}) {
  let url = path.startsWith('http') ? path : (path.startsWith('/api/') ? path : '/api' + (path.startsWith('/') ? path : '/' + path))
  if (params) {
    const search = new URLSearchParams()
    Object.entries(params).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') search.append(key, value)
    })
    const query = search.toString()
    if (query) url += (url.includes('?') ? '&' : '?') + query
  }
  const token = getToken()
  const headers = { Accept: 'application/json' }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (token) headers.Authorization = `Bearer ${token}`
  let response
  try {
    response = await fetch(url, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
      signal,
    })
  } catch (error) {
    if (error?.name === 'AbortError') throw error
    throw new ApiError('无法连接服务器，请检查网络或稍后重试', 0)
  }
  let payload = null
  try {
    payload = await response.json()
  } catch {
    throw new ApiError('服务返回了无法识别的内容，请稍后重试', response.status)
  }
  if (response.status === 401 && token && !path.endsWith('/auth/login')) {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem('gradeflow_user')
    window.dispatchEvent(new CustomEvent('gradeflow:unauthorized'))
  }
  if (!response.ok || payload?.code !== 0) {
    throw new ApiError(payload?.message || `请求失败（${response.status}）`, response.status)
  }
  return payload.data
}

export default api
