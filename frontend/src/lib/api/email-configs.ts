import { apiClient } from './client'
import type { EmailConfigRequest, EmailConfigResponse } from '@/lib/types/bank-import'

export const emailConfigsApi = {
  list: async (): Promise<EmailConfigResponse[]> => {
    const { data } = await apiClient.get<EmailConfigResponse[]>('/email-configs')
    return data
  },

  create: async (req: EmailConfigRequest): Promise<EmailConfigResponse> => {
    const { data } = await apiClient.post<EmailConfigResponse>('/email-configs', req)
    return data
  },

  update: async (id: string, req: EmailConfigRequest): Promise<EmailConfigResponse> => {
    const { data } = await apiClient.put<EmailConfigResponse>(`/email-configs/${id}`, req)
    return data
  },

  delete: async (id: string): Promise<void> => {
    await apiClient.delete(`/email-configs/${id}`)
  },
}
