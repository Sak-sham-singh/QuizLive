import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { configureApi } from '../api/client'
import { authApi } from '../api/endpoints'
import type { AuthResponse, User } from '../api/types'

const STORAGE_KEY = 'quizlive.auth'

interface AuthState {
  user: User | null
  token: string | null
  /** True until a stored token has been checked with the server. */
  loading: boolean
  login: (email: string, password: string) => Promise<User>
  register: (name: string, email: string, password: string) => Promise<User>
  logout: () => void
}

const AuthContext = createContext<AuthState | null>(null)

function readStored(): AuthResponse | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    return raw ? (JSON.parse(raw) as AuthResponse) : null
  } catch {
    return null
  }
}

let currentToken: string | null = readStored()?.token ?? null

export function AuthProvider({ children }: { children: ReactNode }) {
  const [auth, setAuth] = useState<AuthResponse | null>(() => readStored())
  const [loading, setLoading] = useState(() => readStored() !== null)

  const save = useCallback((next: AuthResponse | null) => {
    currentToken = next?.token ?? null
    if (next) localStorage.setItem(STORAGE_KEY, JSON.stringify(next))
    else localStorage.removeItem(STORAGE_KEY)
    setAuth(next)
  }, [])

  const logout = useCallback(() => save(null), [save])

  useEffect(() => {
    configureApi({ getToken: () => currentToken, onUnauthorized: logout })
  }, [logout])

  // Check a remembered token once on load; drop it if the server no longer accepts it.
  useEffect(() => {
    const stored = readStored()
    if (!stored) return
    configureApi({ getToken: () => currentToken, onUnauthorized: logout })
    authApi
      .me()
      .then((user) => save({ token: stored.token, user }))
      .catch(() => save(null))
      .finally(() => setLoading(false))
  }, [save, logout])

  const login = useCallback(
    async (email: string, password: string) => {
      const response = await authApi.login(email, password)
      save(response)
      return response.user
    },
    [save],
  )

  const register = useCallback(
    async (name: string, email: string, password: string) => {
      const response = await authApi.register(name, email, password)
      save(response)
      return response.user
    },
    [save],
  )

  const value = useMemo<AuthState>(
    () => ({ user: auth?.user ?? null, token: auth?.token ?? null, loading, login, register, logout }),
    [auth, loading, login, register, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthState {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used inside AuthProvider')
  return context
}

export function homeFor(user: User | null): string {
  switch (user?.role) {
    case 'ADMIN':
      return '/admin'
    case 'TEACHER':
      return '/teacher'
    case 'STUDENT':
      return '/student'
    default:
      return '/'
  }
}
