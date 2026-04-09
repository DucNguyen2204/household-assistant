import { apiClient } from './client'
import type { CalendarEventRequest, CalendarEventResponse } from '@/lib/types/calendar'

export const calendarApi = {
  create: (data: CalendarEventRequest) =>
    apiClient.post<CalendarEventResponse>('/calendar', data).then((r) => r.data),

  list: (from: string, to: string) =>
    apiClient.get<CalendarEventResponse[]>('/calendar', { params: { from, to } }).then((r) => r.data),

  get: (id: string) =>
    apiClient.get<CalendarEventResponse>(`/calendar/${id}`).then((r) => r.data),

  update: (id: string, data: CalendarEventRequest) =>
    apiClient.put<CalendarEventResponse>(`/calendar/${id}`, data).then((r) => r.data),

  remove: (id: string) =>
    apiClient.delete(`/calendar/${id}`),
}
