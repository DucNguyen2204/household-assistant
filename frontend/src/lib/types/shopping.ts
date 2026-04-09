export interface ShoppingItemResponse {
  id: string
  listId: string
  name: string
  quantity: string | null
  unit: string | null
  checked: boolean
  sortOrder: number
  createdAt: string
}

export interface ShoppingListResponse {
  id: string
  householdId: string
  name: string
  createdBy: string
  createdAt: string
  items: ShoppingItemResponse[]
}

export interface TaskResponse {
  id: string
  householdId: string
  title: string
  description: string | null
  assignedToUserId: string | null
  dueDate: string | null
  completed: boolean
  completedAt: string | null
  completedByUserId: string | null
  createdByUserId: string
  createdAt: string
}

export interface CreateTaskRequest {
  title: string
  description?: string
  assignedToUserId?: string
  dueDate?: string
}
