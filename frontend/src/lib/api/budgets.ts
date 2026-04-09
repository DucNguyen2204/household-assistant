import { apiClient } from './client'
import type {
  BudgetResponse,
  BudgetStatusResponse,
  CreateBudgetRequest,
  UpdateBudgetRequest,
} from '@/lib/types/budget'

export const budgetsApi = {
  list: async (): Promise<BudgetResponse[]> => {
    const { data } = await apiClient.get<BudgetResponse[]>('/budgets')
    return data
  },

  status: async (): Promise<BudgetStatusResponse[]> => {
    const { data } = await apiClient.get<BudgetStatusResponse[]>('/budgets/status')
    return data
  },

  create: async (req: CreateBudgetRequest): Promise<BudgetResponse> => {
    const { data } = await apiClient.post<BudgetResponse>('/budgets', req)
    return data
  },

  update: async (id: string, req: UpdateBudgetRequest): Promise<BudgetResponse> => {
    const { data } = await apiClient.put<BudgetResponse>(`/budgets/${id}`, req)
    return data
  },

  remove: async (id: string): Promise<void> => {
    await apiClient.delete(`/budgets/${id}`)
  },
}
