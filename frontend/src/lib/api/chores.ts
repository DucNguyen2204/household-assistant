import { apiClient } from './client'
import type {
  ChoreAssignmentResponse,
  ChoreTemplateRequest,
  ChoreTemplateResponse,
  CreateAssignmentRequest,
} from '@/lib/types/chore'

export const choresApi = {
  // Templates
  createTemplate: (data: ChoreTemplateRequest) =>
    apiClient.post<ChoreTemplateResponse>('/chores/templates', data).then((r) => r.data),

  listTemplates: () =>
    apiClient.get<ChoreTemplateResponse[]>('/chores/templates').then((r) => r.data),

  deleteTemplate: (id: string) =>
    apiClient.delete(`/chores/templates/${id}`),

  // Assignments
  createAssignment: (data: CreateAssignmentRequest) =>
    apiClient.post<ChoreAssignmentResponse>('/chores/assignments', data).then((r) => r.data),

  listAssignments: (date?: string) =>
    apiClient
      .get<ChoreAssignmentResponse[]>('/chores/assignments', { params: date ? { date } : {} })
      .then((r) => r.data),

  complete: (assignmentId: string) =>
    apiClient.post<ChoreAssignmentResponse>(`/chores/assignments/${assignmentId}/complete`).then((r) => r.data),
}
