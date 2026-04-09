export interface HouseholdResponse {
  id: string
  name: string
  inviteCode: string
  createdAt: string
}

export interface CreateHouseholdRequest {
  name: string
}

export interface HouseholdMember {
  userId: string
  displayName: string
  avatarUrl: string | null
  joinedAt: string
}

export interface ChildProfileResponse {
  id: string
  name: string
  birthDate: string | null
  avatarUrl: string | null
  pointsBalance: number
}

export interface CreateChildProfileRequest {
  name: string
  birthDate: string | null
  avatarUrl: string | null
}

export interface UpdateChildProfileRequest {
  name: string
  birthDate: string | null
  avatarUrl: string | null
}
