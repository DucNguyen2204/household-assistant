import { apiClient } from './client'
import type { DashboardResponse } from '@/lib/types/dashboard'

export const dashboardApi = {
  get: async (): Promise<DashboardResponse> => {
    const { data } = await apiClient.get<DashboardResponse>('/dashboard')
    return data
  },
}
