export type NotificationType =
  | 'CHORE_OVERDUE'
  | 'BILL_DUE'
  | 'EVENT_REMINDER_24H'
  | 'EVENT_REMINDER_1H'
  | 'BUDGET_80PCT'
  | 'BUDGET_100PCT'
  | 'TASK_ASSIGNED'
  | 'HOUSEHOLD_JOINED'

export interface NotificationResponse {
  id: string
  householdId: string
  recipientUserId: string
  type: NotificationType
  title: string
  body: string
  dataJson: string | null
  read: boolean
  createdAt: string
}

export interface PagedNotifications {
  content: NotificationResponse[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}
