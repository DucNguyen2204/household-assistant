export type CategoryType = 'INCOME' | 'EXPENSE'

export interface CategoryResponse {
  id: string
  name: string
  type: CategoryType
  color?: string
  icon?: string
  isSystem: boolean
  userId?: string
}

export interface CreateCategoryRequest {
  name: string
  type: CategoryType
  color?: string
  icon?: string
}

export interface UpdateCategoryRequest {
  name?: string
  color?: string
  icon?: string
}
