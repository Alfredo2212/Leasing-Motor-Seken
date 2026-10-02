import { fetchMe, login as apiLogin, logout as apiLogout, type UserMe } from '../api/auth'
import { createContext, useContext, useEffect, useState, type ReactNode } from 'react'
import { onSessionExpired } from './sessionExpiry'

type AuthContextValue = {
  user: UserMe | null
  loading: boolean
  login: (username: string, password: string) => Promise<{ message: string; user: UserMe }>
  logout: () => Promise<string>
  refresh: () => Promise<void>
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserMe | null>(null)
  const [loading, setLoading] = useState(true)

  const refresh = async () => {
    const me = await fetchMe()
    setUser(me)
  }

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

  const login = async (username: string, password: string) => {
    const result = await apiLogin(username, password)
    setUser(result.user)
    return result
  }

  const logout = async () => {
    const text = await apiLogout()
    setUser(null)
    return text
  }

  return (
    <AuthContext.Provider value={{ user, loading, login, logout, refresh }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) {
    throw new Error('useAuth harus dipakai di dalam AuthProvider')
  }
  return ctx
}
