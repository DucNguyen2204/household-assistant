import { apiClient } from './client'
import type { StatementImportResponse } from '@/lib/types/bank-import'

export const bankImportsApi = {
  list: async (): Promise<StatementImportResponse[]> => {
    const { data } = await apiClient.get<StatementImportResponse[]>('/bank-imports')
    return data
  },

  triggerAll: async (): Promise<StatementImportResponse[]> => {
    const { data } = await apiClient.post<StatementImportResponse[]>('/bank-imports/trigger')
    return data
  },

  triggerOne: async (configId: string): Promise<StatementImportResponse> => {
    const { data } = await apiClient.post<StatementImportResponse>(
      `/bank-imports/trigger/${configId}`
    )
    return data
  },
}
