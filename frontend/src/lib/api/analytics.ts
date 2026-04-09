import { apiClient } from './client'
import type {
  CategoryBreakdownResponse,
  MonthComparisonResponse,
  MonthlySummaryResponse,
  NetWorthResponse,
  SpendingTrendResponse,
} from '@/lib/types/analytics'

export const analyticsApi = {
  summary: async (year: number, month: number): Promise<MonthlySummaryResponse> => {
    const { data } = await apiClient.get<MonthlySummaryResponse>('/analytics/summary', {
      params: { year, month },
    })
    return data
  },

  trends: async (months: number = 6): Promise<SpendingTrendResponse> => {
    const { data } = await apiClient.get<SpendingTrendResponse>('/analytics/trends', {
      params: { months },
    })
    return data
  },

  breakdown: async (year: number, month: number): Promise<CategoryBreakdownResponse> => {
    const { data } = await apiClient.get<CategoryBreakdownResponse>(
      '/analytics/breakdown',
      { params: { year, month } }
    )
    return data
  },

  comparison: async (months: number = 2): Promise<MonthComparisonResponse> => {
    const { data } = await apiClient.get<MonthComparisonResponse>(
      '/analytics/comparison',
      { params: { months } }
    )
    return data
  },

  netWorth: async (months: number = 12): Promise<NetWorthResponse> => {
    const { data } = await apiClient.get<NetWorthResponse>('/analytics/net-worth', {
      params: { months },
    })
    return data
  },
}
