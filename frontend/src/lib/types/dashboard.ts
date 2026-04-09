import type { MonthlySummaryResponse } from './analytics'
import type { BudgetStatusResponse } from './budget'
import type { GoalProgressResponse } from './goal'
import type { RecommendationResponse } from './recommendation'
import type { TransactionResponse } from './transaction'

export interface DashboardResponse {
  currentMonth: MonthlySummaryResponse
  budgetStatus: BudgetStatusResponse[]
  recentTransactions: TransactionResponse[]
  topRecommendations: RecommendationResponse[]
  goals: GoalProgressResponse[]
}
