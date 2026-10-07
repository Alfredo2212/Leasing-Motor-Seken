import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react'
import { fetchMeNotifications, type MeNotificationItem } from '../api/notifications'
import { useAuth } from '../auth/AuthContext'
import { requiresPasswordChange } from '../auth/passwordGate'

type NotificationFeedContextValue = {
  items: MeNotificationItem[]
  loading: boolean
  loadNotifications: () => Promise<void>
}

const NotificationFeedContext = createContext<NotificationFeedContextValue | undefined>(
  undefined,
)

export function NotificationFeedProvider({ children }: { children: ReactNode }) {
  const { user } = useAuth()
  const [items, setItems] = useState<MeNotificationItem[]>([])
  const [loading, setLoading] = useState(false)

  const loadNotifications = useCallback(async () => {
    if (!user || requiresPasswordChange(user)) {
      setItems([])
      return
    }
    setLoading(true)
    try {
      const next = await fetchMeNotifications()
      setItems(next)
    } catch {
      setItems([])
    } finally {
      setLoading(false)
    }
  }, [user])

  useEffect(() => {
    if (!user) {
      setItems([])
      return
    }
    if (requiresPasswordChange(user)) {
      setItems([])
      return
    }
    void loadNotifications()
  }, [user, loadNotifications])

  const value = useMemo(
    () => ({ items, loading, loadNotifications }),
    [items, loading, loadNotifications],
  )

  return (
    <NotificationFeedContext.Provider value={value}>{children}</NotificationFeedContext.Provider>
  )
}

export function useNotificationFeed() {
  const ctx = useContext(NotificationFeedContext)
  if (!ctx) {
    throw new Error('useNotificationFeed harus dipakai di dalam NotificationFeedProvider')
  }
  return ctx
}
