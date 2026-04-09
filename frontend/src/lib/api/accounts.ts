import { apiClient } from './client'
import type {
  AccountResponse,
  CreateAccountRequest,
  UpdateAccountRequest,
} from '@/lib/types/account'

export const accountsApi = {
  list: async (): Promise<AccountResponse[]> => {
    const { data } = await apiClient.get<AccountResponse[]>('/accounts')
    return data
  },

  create: async (req: CreateAccountRequest): Promise<AccountResponse> => {
    const { data } = await apiClient.post<AccountResponse>('/accounts', req)
    return data
  },

  update: async (id: string, req: UpdateAccountRequest): Promise<AccountResponse> => {
    const { data } = await apiClient.put<AccountResponse>(`/accounts/${id}`, req)
    return data
  },

  remove: async (id: string): Promise<void> => {
    await apiClient.delete(`/accounts/${id}`)
  },
}
