import axios, { AxiosError, type InternalAxiosRequestConfig } from 'axios'
import {
  clearTokens,
  getAccessToken,
  getRefreshToken,
  isTokenExpired,
  saveTokens,
  getStoredUser,
} from '@/lib/auth/token-service'
import type { ApiResponse } from '../types/api'
import type { AuthResponse as AuthResp } from '../types/auth'

export const apiClient = axios.create({
  baseURL: process.env.NEXT_PUBLIC_API_URL ?? '/api/v1',
  headers: { 'Content-Type': 'application/json' },
})

// ── Request interceptor — attach access token ──────────────────────────────
apiClient.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = getAccessToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// ── Refresh queue — prevents concurrent 401 → refresh storms ──────────────
let isRefreshing = false
let failedQueue: Array<{
  resolve: (token: string) => void
  reject: (err: unknown) => void
}> = []

function drainQueue(token: string | null, error: unknown = null) {
  failedQueue.forEach((p) => (token ? p.resolve(token) : p.reject(error)))
  failedQueue = []
}

// ── Response interceptor — unwrap ApiResponse, handle 401 ─────────────────
apiClient.interceptors.response.use(
  (response) => {
    const body = response.data as ApiResponse<unknown>
    if (body && body.error) {
      return Promise.reject(new Error(body.error))
    }
    response.data = body?.data ?? body
    return response
  },
  async (error: AxiosError) => {
    const original = error.config as InternalAxiosRequestConfig & {
      _retry?: boolean
    }

    if (error.response?.status !== 401 || original._retry) {
      return Promise.reject(error)
    }

    const refreshToken = getRefreshToken()
    if (!refreshToken) {
      clearTokens()
      if (typeof window !== 'undefined') window.location.href = '/login'
      return Promise.reject(error)
    }

    if (isRefreshing) {
      return new Promise((resolve, reject) => {
        failedQueue.push({
          resolve: (token) => {
            original.headers.Authorization = `Bearer ${token}`
            resolve(apiClient(original))
          },
          reject,
        })
      })
    }

    original._retry = true
    isRefreshing = true

    try {
      const { data } = await axios.post<ApiResponse<AuthResp>>(
        `${process.env.NEXT_PUBLIC_API_URL ?? '/api/v1'}/auth/refresh`,
        { refreshToken }
      )
      const newAccess = data.data!.accessToken
      const newRefresh = data.data!.refreshToken
      const user = getStoredUser()!
      saveTokens(newAccess, newRefresh, user)
      apiClient.defaults.headers.common.Authorization = `Bearer ${newAccess}`
      drainQueue(newAccess)
      original.headers.Authorization = `Bearer ${newAccess}`
      return apiClient(original)
    } catch (refreshError) {
      drainQueue(null, refreshError)
      clearTokens()
      if (typeof window !== 'undefined') window.location.href = '/login'
      return Promise.reject(refreshError)
    } finally {
      isRefreshing = false
    }
  }
)
