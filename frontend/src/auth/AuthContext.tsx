import { fetchMe, login as apiLogin, logout as apiLogout, type UserMe } from '../api/auth'
import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { onSessionExpired } from './sessionExpiry'

type AuthContextValue = {
  user: UserMe | null
  loading: boolean
  /** Bump after avatar upload so header/dashboard refetch the image. */
  avatarRevision: number
  login: (username: string, password: string) => Promise<{ message: string; user: UserMe }>
  logout: () => Promise<string>
  refresh: () => Promise<void>
  /** Apply a fresh UserMe from a mutation response and optionally bust avatar cache. */
  applyUser: (next: UserMe, options?: { avatarChanged?: boolean }) => void
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserMe | null>(null)
  const [loading, setLoading] = useState(true)
  const [avatarRevision, setAvatarRevision] = useState(0)

  const refresh = useCallback(async () => {
    const me = await fetchMe()
    setUser(me)
  }, [])

  const applyUser = useCallback((next: UserMe, options?: { avatarChanged?: boolean }) => {
    setUser(next)
    if (options?.avatarChanged) {
      setAvatarRevision((v) => v + 1)
    }
  }, [])

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const me = await fetchMe()
        if (!cancelled) {
          setUser(me)
        }
      } catch {
        if (!cancelled) {
          setUser(null)
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    })()
    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    return onSessionExpired(() => {
      setUser(null)
    })
  }, [])

  const login = useCallback(async (username: string, password: string) => {
    const result = await apiLogin(username, password)
    setUser(result.user)
    return result
  }, [])

  const logout = useCallback(async () => {
    const text = await apiLogout()
    setUser(null)
    return text
  }, [])

  const value = useMemo(
    () => ({ user, loading, avatarRevision, login, logout, refresh, applyUser }),
    [user, loading, avatarRevision, login, logout, refresh, applyUser],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) {
    throw new Error('useAuth harus dipakai di dalam AuthProvider')
  }
  return ctx
}
