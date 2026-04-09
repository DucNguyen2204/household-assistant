import { apiClient } from './client'
import type {
  CreateTaskRequest,
  ShoppingItemResponse,
  ShoppingListResponse,
  TaskResponse,
} from '@/lib/types/shopping'

export const shoppingApi = {
  // Lists
  createList: (name: string) =>
    apiClient.post<ShoppingListResponse>('/shopping/lists', { name }).then((r) => r.data),

  listAll: () =>
    apiClient.get<ShoppingListResponse[]>('/shopping/lists').then((r) => r.data),

  getList: (listId: string) =>
    apiClient.get<ShoppingListResponse>(`/shopping/lists/${listId}`).then((r) => r.data),

  deleteList: (listId: string) =>
    apiClient.delete(`/shopping/lists/${listId}`),

  // Items
  addItem: (listId: string, name: string, quantity?: string, unit?: string) =>
    apiClient
      .post<ShoppingItemResponse>(`/shopping/lists/${listId}/items`, { name, quantity, unit, sortOrder: 0 })
      .then((r) => r.data),

  checkItem: (listId: string, itemId: string, checked: boolean) =>
    apiClient
      .patch<ShoppingItemResponse>(`/shopping/lists/${listId}/items/${itemId}/check`, null, {
        params: { checked },
      })
      .then((r) => r.data),

  deleteItem: (listId: string, itemId: string) =>
    apiClient.delete(`/shopping/lists/${listId}/items/${itemId}`),
}

export const tasksApi = {
  create: (data: CreateTaskRequest) =>
    apiClient.post<TaskResponse>('/tasks', data).then((r) => r.data),

  list: () =>
    apiClient.get<TaskResponse[]>('/tasks').then((r) => r.data),

  complete: (id: string) =>
    apiClient.post<TaskResponse>(`/tasks/${id}/complete`).then((r) => r.data),

  remove: (id: string) =>
    apiClient.delete(`/tasks/${id}`),
}
