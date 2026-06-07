import { emitXiuxianEvent, xiuxianEvents } from '../utils/events'
import { STORAGE_KEYS, AUTH_EXPIRED_MESSAGES, AUTH_EXPIRED_CODES } from '../constants'

export interface ApiResponse<T> {
  success: boolean
  data: T
  message: string
  code?: string
}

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
    return localStorage.getItem(STORAGE_KEYS.AUTH_TOKEN)
  },
  setToken(token: string) {
    localStorage.setItem(STORAGE_KEYS.AUTH_TOKEN, token)
  },
  clear() {
    localStorage.removeItem(STORAGE_KEYS.AUTH_TOKEN)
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
    if (response.status === 401 || AUTH_EXPIRED_CODES.has(code) || AUTH_EXPIRED_MESSAGES.has(message)) {
      authStore.clear()
      emitXiuxianEvent(xiuxianEvents.authExpired, { message })
    } else {
      emitXiuxianEvent(xiuxianEvents.apiError, { message })
    }
    throw new ApiError(message, response.status, code)
  }
  return payload.data
}
