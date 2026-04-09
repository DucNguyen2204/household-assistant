export interface MonthlySummaryResponse {
  year: number
  month: number
  totalIncome: number
  totalExpense: number
  netBalance: number
  savingsRatePct: number
}

export interface TrendPoint {
  year: number
  month: number
  income: number
  expense: number
}

export interface SpendingTrendResponse {
  data: TrendPoint[]
}

export interface CategorySlice {
  categoryId: string
  categoryName: string
  amount: number
  percentage: number
}

export interface CategoryBreakdownResponse {
  income: CategorySlice[]
  expense: CategorySlice[]
}

export interface CategoryDelta {
  categoryId: string
  categoryName: string
  currentAmount: number
  previousAmount: number
  delta: number
  deltaPercent: number
}

export interface MonthComparisonResponse {
  currentYear: number
  currentMonth: number
  previousYear: number
  previousMonth: number
  incomeDelta: number
  expenseDelta: number
  byCategory: CategoryDelta[]
}

export interface NetWorthPoint {
  year: number
  month: number
  netWorth: number
}

export interface NetWorthResponse {
  currentNetWorth: number
  history: NetWorthPoint[]
}
