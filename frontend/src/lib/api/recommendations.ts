import { apiClient } from './client'
import type { RecommendationResponse } from '@/lib/types/recommendation'

export const recommendationsApi = {
  list: async (): Promise<RecommendationResponse[]> => {
    const { data } = await apiClient.get<RecommendationResponse[]>('/recommendations')
    return data
  },

  dismiss: async (id: string): Promise<void> => {
    await apiClient.post(`/recommendations/${id}/dismiss`)
  },
}
