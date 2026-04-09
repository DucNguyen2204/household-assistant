export type TransactionType = 'INCOME' | 'EXPENSE' | 'TRANSFER'

export interface TransactionResponse {
  id: string
  accountId: string
  accountName: string
  categoryId?: string
  categoryName?: string
  amount: number
  type: TransactionType
  description?: string
  transactionDate: string  // ISO date YYYY-MM-DD
  isRecurring: boolean
  recurrenceRule?: string
  tags?: string[]
  notes?: string
  currency: string
  createdAt: string
}

export interface CreateTransactionRequest {
  accountId: string
  categoryId?: string
  amount: number
  type: TransactionType
  description?: string
  transactionDate: string
  isRecurring?: boolean
  recurrenceRule?: string
  tags?: string[]
  notes?: string
}

export interface UpdateTransactionRequest {
  categoryId?: string
  amount?: number
  type?: TransactionType
  description?: string
  transactionDate?: string
  isRecurring?: boolean
  recurrenceRule?: string
  tags?: string[]
  notes?: string
}

export interface QuickEntryRequest {
  amount: number
  categoryId?: string
  description?: string
  accountId?: string
}

export interface ParseResponse {
  amount: number
  description?: string
  suggestedCategoryId?: string
  suggestedCategoryName?: string
}

export interface TransactionFilters {
  page?: number
  size?: number
  category?: string
  type?: TransactionType
  from?: string
  to?: string
  search?: string
}
