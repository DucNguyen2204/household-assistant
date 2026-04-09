import { apiClient } from './client'
import type { Page } from '@/lib/types/api'
import type {
  CreateTransactionRequest,
  ParseResponse,
  QuickEntryRequest,
  TransactionFilters,
  TransactionResponse,
  UpdateTransactionRequest,
} from '@/lib/types/transaction'

export const transactionsApi = {
  list: async (filters: TransactionFilters = {}): Promise<Page<TransactionResponse>> => {
    const { data } = await apiClient.get<Page<TransactionResponse>>('/transactions', {
      params: filters,
    })
    return data
  },

  create: async (req: CreateTransactionRequest): Promise<TransactionResponse> => {
    const { data } = await apiClient.post<TransactionResponse>('/transactions', req)
    return data
  },

  update: async (id: string, req: UpdateTransactionRequest): Promise<TransactionResponse> => {
    const { data } = await apiClient.put<TransactionResponse>(`/transactions/${id}`, req)
    return data
  },

  remove: async (id: string): Promise<void> => {
    await apiClient.delete(`/transactions/${id}`)
  },

  quickEntry: async (req: QuickEntryRequest): Promise<TransactionResponse> => {
    const { data } = await apiClient.post<TransactionResponse>('/transactions/quick', req)
    return data
  },

  parse: async (input: string): Promise<ParseResponse> => {
    const { data } = await apiClient.post<ParseResponse>('/transactions/quick/parse', {
      input,
    })
    return data
  },

  recurring: async (): Promise<TransactionResponse[]> => {
    const { data } = await apiClient.get<TransactionResponse[]>('/transactions/recurring')
    return data
  },
}
