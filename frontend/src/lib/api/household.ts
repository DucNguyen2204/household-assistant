import { apiClient } from './client'
import type { ApiResponse } from '@/lib/types/api'
import type {
  HouseholdResponse,
  HouseholdMember,
  CreateHouseholdRequest,
  ChildProfileResponse,
  CreateChildProfileRequest,
  UpdateChildProfileRequest,
} from '@/lib/types/household'

async function get<T>(path: string): Promise<T> {
  const { data } = await apiClient.get<ApiResponse<T>>(path)
  if (data.error) throw new Error(data.error)
  return data.data!
}

async function post<T>(path: string, body?: unknown): Promise<T> {
  const { data } = await apiClient.post<ApiResponse<T>>(path, body)
  if (data.error) throw new Error(data.error)
  return data.data!
}

async function patch<T>(path: string, body?: unknown): Promise<T> {
  const { data } = await apiClient.patch<ApiResponse<T>>(path, body)
  if (data.error) throw new Error(data.error)
  return data.data!
}

async function del(path: string): Promise<void> {
  await apiClient.delete(path)
}

export const householdApi = {
  create: (req: CreateHouseholdRequest) =>
    post<HouseholdResponse>('/household', req),

  get: () => get<HouseholdResponse>('/household'),

  join: (code: string) => post<HouseholdResponse>(`/household/join/${code}`),

  refreshInviteCode: () =>
    post<string>('/household/invite'),

  listMembers: () => get<HouseholdMember[]>('/household/members'),

  listChildren: () => get<ChildProfileResponse[]>('/household/children'),

  addChild: (req: CreateChildProfileRequest) =>
    post<ChildProfileResponse>('/household/children', req),

  createChild: (req: CreateChildProfileRequest) =>
    post<ChildProfileResponse>('/household/children', req),

  updateChild: (childId: string, req: UpdateChildProfileRequest) =>
    patch<ChildProfileResponse>(`/household/children/${childId}`, req),

  deleteChild: (childId: string) => del(`/household/children/${childId}`),
}
