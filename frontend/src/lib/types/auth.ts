export interface AuthResponse {
  accessToken: string
  refreshToken: string
  userId: string
  householdId: string | null
  email: string
  displayName: string
}

export interface LoginRequest {
  email: string
  password: string
}

export interface RegisterRequest {
  email: string
  password: string
  displayName: string
}

export interface RefreshRequest {
  refreshToken: string
}

export interface StoredUser {
  userId: string
  email: string
  displayName: string
  householdId: string | null
}
