import { apiClient } from './client'
import type { AuthResponse, LoginRequest, RegisterRequest } from '@/lib/types/auth'
import type { ApiResponse } from '@/lib/types/api'
import axios from 'axios'

const BASE = process.env.NEXT_PUBLIC_API_URL ?? '/api/v1'

// Use raw axios (not the intercepted client) so refresh logic doesn't interfere
async function rawPost<T>(path: string, body: unknown): Promise<T> {
  const { data } = await axios.post<ApiResponse<T>>(`${BASE}${path}`, body)
  if (data.error) throw new Error(data.error)
  return data.data!
}

export const authApi = {
  login: (req: LoginRequest) => rawPost<AuthResponse>('/auth/login', req),
  register: (req: RegisterRequest) => rawPost<AuthResponse>('/auth/register', req),
  refresh: (refreshToken: string) =>
    rawPost<AuthResponse>('/auth/refresh', { refreshToken }),
}
