export type EventType = 'APPOINTMENT' | 'KIDS_ACTIVITY' | 'FAMILY' | 'REMINDER'

export interface CalendarEventResponse {
  id: string
  householdId: string
  createdByUserId: string
  type: EventType
  title: string
  description: string | null
  startTime: string
  endTime: string | null
  allDay: boolean
  location: string | null
  rrule: string | null
  attendeeMemberIds: string[]
  attendeeChildIds: string[]
  createdAt: string
}

export interface CalendarEventRequest {
  type: EventType
  title: string
  description?: string
  startTime: string
  endTime?: string
  allDay?: boolean
  location?: string
  rrule?: string
  attendeeMemberIds?: string[]
  attendeeChildIds?: string[]
}
