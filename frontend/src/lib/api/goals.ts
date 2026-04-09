import { apiClient } from './client'
import type {
  ContributeRequest,
  CreateGoalRequest,
  GoalProgressResponse,
  UpdateGoalRequest,
} from '@/lib/types/goal'

export const goalsApi = {
  list: async (): Promise<GoalProgressResponse[]> => {
    const { data } = await apiClient.get<GoalProgressResponse[]>('/goals')
    return data
  },

  create: async (req: CreateGoalRequest): Promise<GoalProgressResponse> => {
    const { data } = await apiClient.post<GoalProgressResponse>('/goals', req)
    return data
  },

  update: async (id: string, req: UpdateGoalRequest): Promise<GoalProgressResponse> => {
    const { data } = await apiClient.put<GoalProgressResponse>(`/goals/${id}`, req)
    return data
  },

  remove: async (id: string): Promise<void> => {
    await apiClient.delete(`/goals/${id}`)
  },

  contribute: async (id: string, req: ContributeRequest): Promise<GoalProgressResponse> => {
    const { data } = await apiClient.post<GoalProgressResponse>(
      `/goals/${id}/contribute`,
      req
    )
    return data
  },
}
