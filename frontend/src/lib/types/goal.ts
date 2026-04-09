export interface GoalProgressResponse {
  id: string
  name: string
  description?: string
  targetAmount: number
  currentAmount: number
  progressPct: number
  targetDate?: string  // ISO date YYYY-MM-DD
  monthlyNeeded?: number
  onTrack?: boolean
}

export interface CreateGoalRequest {
  name: string
  description?: string
  targetAmount: number
  targetDate?: string
}

export interface UpdateGoalRequest {
  name?: string
  description?: string
  targetAmount?: number
  targetDate?: string
}

export interface ContributeRequest {
  amount: number
  note?: string
}
