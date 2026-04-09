'use client'

import {
  createContext,
  useContext,
  useReducer,
  useEffect,
  useCallback,
  type ReactNode,
} from 'react'
import {
  clearTokens,
  getAccessToken,
  getStoredUser,
  isTokenExpired,
  saveTokens,
} from '@/lib/auth/token-service'
import { authApi } from '@/lib/api/auth'
import type { StoredUser } from '@/lib/types/auth'

interface AuthState {
  user: StoredUser | null
  isAuthenticated: boolean
  isLoading: boolean
}

type AuthAction =
  | { type: 'SET_USER'; payload: StoredUser }
  | { type: 'CLEAR_USER' }
  | { type: 'SET_LOADING'; payload: boolean }
  | { type: 'SET_HOUSEHOLD'; payload: string }

function authReducer(state: AuthState, action: AuthAction): AuthState {
  switch (action.type) {
    case 'SET_USER':
      return { user: action.payload, isAuthenticated: true, isLoading: false }
    case 'CLEAR_USER':
      return { user: null, isAuthenticated: false, isLoading: false }
    case 'SET_LOADING':
      return { ...state, isLoading: action.payload }
    case 'SET_HOUSEHOLD':
      if (!state.user) return state
      return {
        ...state,
        user: { ...state.user, householdId: action.payload },
      }
    default:
      return state
  }
}

interface AuthContextValue extends AuthState {
  login: (email: string, password: string) => Promise<void>
  register: (email: string, password: string, displayName: string) => Promise<void>
  logout: () => void
  setHouseholdId: (householdId: string) => void
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [state, dispatch] = useReducer(authReducer, {
    user: null,
    isAuthenticated: false,
    isLoading: true,
  })

  // Rehydrate from localStorage on mount
  useEffect(() => {
    const token = getAccessToken()
    const user = getStoredUser()
    if (token && user && !isTokenExpired(token)) {
      dispatch({ type: 'SET_USER', payload: user })
    } else {
      dispatch({ type: 'CLEAR_USER' })
    }
  }, [])

  const login = useCallback(async (email: string, password: string) => {
    const resp = await authApi.login({ email, password })
    const user: StoredUser = {
      userId: resp.userId,
      email: resp.email,
      displayName: resp.displayName,
      householdId: resp.householdId,
    }
    saveTokens(resp.accessToken, resp.refreshToken, user)
    dispatch({ type: 'SET_USER', payload: user })
  }, [])

  const register = useCallback(
    async (email: string, password: string, displayName: string) => {
      const resp = await authApi.register({ email, password, displayName })
      const user: StoredUser = {
        userId: resp.userId,
        email: resp.email,
        displayName: resp.displayName,
        householdId: resp.householdId,
      }
      saveTokens(resp.accessToken, resp.refreshToken, user)
      dispatch({ type: 'SET_USER', payload: user })
    },
    []
  )

  const logout = useCallback(() => {
    clearTokens()
    dispatch({ type: 'CLEAR_USER' })
    window.location.href = '/login'
  }, [])

  const setHouseholdId = useCallback((householdId: string) => {
    dispatch({ type: 'SET_HOUSEHOLD', payload: householdId })
    const user = getStoredUser()
    if (user) {
      const updated: StoredUser = { ...user, householdId }
      localStorage.setItem('fa_user', JSON.stringify(updated))
    }
  }, [])

  return (
    <AuthContext.Provider value={{ ...state, login, register, logout, setHouseholdId }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used within AuthProvider')
  return ctx
}
