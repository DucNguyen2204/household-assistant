export type BudgetType = 'ENVELOPE' | 'CAP'

export interface BudgetResponse {
  id: string
  categoryId: string
  categoryName: string
  monthlyLimit: number
  alertThresholdPct: number
  type: BudgetType
}

export interface BudgetStatusResponse {
  budgetId: string
  categoryId: string
  categoryName: string
  monthlyLimit: number
  spentAmount: number
  remainingAmount: number
  spentPercent: number
  alertFired: boolean
}

export interface CreateBudgetRequest {
  categoryId: string
  monthlyLimit: number
  alertThresholdPct?: number
  type: BudgetType
}

export interface UpdateBudgetRequest {
  monthlyLimit?: number
  alertThresholdPct?: number
  type?: BudgetType
}
