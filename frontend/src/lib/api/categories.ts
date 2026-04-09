import { apiClient } from './client'
import type {
  CategoryResponse,
  CreateCategoryRequest,
  UpdateCategoryRequest,
} from '@/lib/types/category'

export const categoriesApi = {
  list: async (): Promise<CategoryResponse[]> => {
    const { data } = await apiClient.get<CategoryResponse[]>('/categories')
    return data
  },

  create: async (req: CreateCategoryRequest): Promise<CategoryResponse> => {
    const { data } = await apiClient.post<CategoryResponse>('/categories', req)
    return data
  },

  update: async (id: string, req: UpdateCategoryRequest): Promise<CategoryResponse> => {
    const { data } = await apiClient.put<CategoryResponse>(`/categories/${id}`, req)
    return data
  },

  remove: async (id: string): Promise<void> => {
    await apiClient.delete(`/categories/${id}`)
  },
}
