// 基础类型定义
export type ApiId = string

export interface ApiResponse<T> {
  success: boolean
  data: T
  message: string
  code?: string
}
