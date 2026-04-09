export interface ApiResponse<T> {
  data: T | null
  error: string | null
  meta?: Record<string, unknown>
}

export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number  // 0-indexed current page
  size: number
  first: boolean
  last: boolean
}
