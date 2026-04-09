import type { StoredUser } from '@/lib/types/auth'

const ACCESS_KEY = 'fa_access_token'
const REFRESH_KEY = 'fa_refresh_token'
const USER_KEY = 'fa_user'

function isClient() {
  return typeof window !== 'undefined'
}

export function saveTokens(
  accessToken: string,
  refreshToken: string,
  user: StoredUser
): void {
  if (!isClient()) return
  localStorage.setItem(ACCESS_KEY, accessToken)
  localStorage.setItem(REFRESH_KEY, refreshToken)
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export function getAccessToken(): string | null {
  if (!isClient()) return null
  return localStorage.getItem(ACCESS_KEY)
}

export function getRefreshToken(): string | null {
  if (!isClient()) return null
  return localStorage.getItem(REFRESH_KEY)
}

export function getStoredUser(): StoredUser | null {
  if (!isClient()) return null
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw) as StoredUser
  } catch {
    return null
  }
}

export function clearTokens(): void {
  if (!isClient()) return
  localStorage.removeItem(ACCESS_KEY)
  localStorage.removeItem(REFRESH_KEY)
  localStorage.removeItem(USER_KEY)
}

function decodeJwtPayload(token: string): Record<string, unknown> {
  const payload = token.split('.')[1]
  const decoded = atob(payload.replace(/-/g, '+').replace(/_/g, '/'))
  return JSON.parse(decoded)
}

export function isTokenExpired(token: string): boolean {
  try {
    const payload = decodeJwtPayload(token)
    const exp = payload.exp as number
    return Date.now() / 1000 > exp - 30  // 30s buffer
  } catch {
    return true
  }
}

export function getUserIdFromToken(token: string): string | null {
  try {
    const payload = decodeJwtPayload(token)
    return (payload.sub as string) ?? null
  } catch {
    return null
  }
}

export function getHouseholdIdFromToken(token: string): string | null {
  try {
    const payload = decodeJwtPayload(token)
    return (payload.householdId as string) ?? null
  } catch {
    return null
  }
}

/** @deprecated use getUserIdFromToken — JWT sub is now userId, not email */
export function getEmailFromToken(token: string): string | null {
  return getUserIdFromToken(token)
}
