import { emitXiuxianEvent, xiuxianEvents } from '../utils/events'

export interface ApiResponse<T> {
  success: boolean
  data: T
  message: string
  code?: string
}

const tokenKey = 'xiuxian-token'
const authExpiredMessages = new Set(['缺少登录令牌', '登录已失效'])
const authExpiredCodes = new Set(['AUTH_MISSING', 'AUTH_EXPIRED'])

export class ApiError extends Error {
  status: number
  code: string

  constructor(message: string, status: number, code = 'ERROR') {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
  }
}

export const authStore = {
  get token() {
    return localStorage.getItem(tokenKey)
  },
  setToken(token: string) {
    localStorage.setItem(tokenKey, token)
  },
  clear() {
    localStorage.removeItem(tokenKey)
  }
}

export type RequestOptions = RequestInit & { silent?: boolean }

export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { silent, ...fetchOptions } = options
  const headers = new Headers(fetchOptions.headers)
  headers.set('Content-Type', 'application/json')
  if (authStore.token) {
    headers.set('Authorization', `Bearer ${authStore.token}`)
  }
  const response = await fetch(path, { ...fetchOptions, headers })
  const payload = (await response.json().catch(() => ({
    success: false,
    data: null,
    message: response.status >= 500 ? '服务器内部错误，请稍后再试' : '请求失败',
    code: response.status >= 500 ? 'INTERNAL_ERROR' : 'HTTP_ERROR'
  }))) as ApiResponse<T>
  if (!response.ok || !payload.success) {
    const message = payload.message || '请求失败'
    const code = payload.code || 'ERROR'
    if (silent) {
      throw new ApiError(message, response.status, code)
    }
    if (response.status === 401 || authExpiredCodes.has(code) || authExpiredMessages.has(message)) {
      authStore.clear()
      emitXiuxianEvent(xiuxianEvents.authExpired, { message })
    } else {
      emitXiuxianEvent(xiuxianEvents.apiError, { message })
    }
    throw new ApiError(message, response.status, code)
  }
  return payload.data
}
