export type ChoreFrequency = 'DAILY' | 'WEEKLY' | 'MONTHLY' | 'ONE_OFF'
export type AssigneeType = 'MEMBER' | 'CHILD'

export interface ChoreTemplateResponse {
  id: string
  householdId: string
  title: string
  description: string | null
  frequency: ChoreFrequency
  pointsValue: number
  createdAt: string
}

export interface ChoreAssignmentResponse {
  id: string
  householdId: string
  templateId: string | null
  title: string
  assigneeType: AssigneeType
  assigneeId: string
  dueDate: string
  pointsValue: number
  completed: boolean
  completedAt: string | null
  completedByUserId: string | null
  createdAt: string
}

export interface ChoreTemplateRequest {
  title: string
  description?: string
  frequency: ChoreFrequency
  pointsValue: number
}

export interface CreateAssignmentRequest {
  templateId?: string
  title: string
  assigneeType: AssigneeType
  assigneeId: string
  dueDate: string
  pointsValue: number
}
