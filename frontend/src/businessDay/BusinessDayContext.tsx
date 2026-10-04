import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
  type ReactNode,
} from 'react'
import { getSystemDayStatus, type SystemDayStatus } from '../api/eod'

/** Re-sync jam server agar drift tidak menumpuk. */
const CLOCK_RESYNC_MS = 5 * 60 * 1000

type BusinessDayContextValue = {
  tanggalSistem: string | null
  dayStatus: 'OPEN' | 'CLOSED' | null
  isOpen: boolean
  isClosed: boolean
  loading: boolean
  /** Offset ms: serverEpoch - clientEpoch saat sync terakhir. */
  clockOffsetMs: number
  refresh: () => Promise<void>
}

const BusinessDayContext = createContext<BusinessDayContextValue | undefined>(undefined)

function offsetFromServerNow(serverNow: string | undefined): number {
  if (!serverNow) return 0
  const serverEpoch = Date.parse(serverNow)
  if (Number.isNaN(serverEpoch)) return 0
  return serverEpoch - Date.now()
}

export function BusinessDayProvider({ children }: { children: ReactNode }) {
  const [status, setStatus] = useState<SystemDayStatus | null>(null)
  const [clockOffsetMs, setClockOffsetMs] = useState(0)
  const [loading, setLoading] = useState(true)

  const refresh = useCallback(async () => {
    try {
      const next = await getSystemDayStatus()
      setStatus(next)
      setClockOffsetMs(offsetFromServerNow(next.serverNow))
    } catch {
      // jangan ganggu shell jika gagal; gate backend tetap melindungi
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void refresh()
    const id = window.setInterval(() => {
      void refresh()
    }, CLOCK_RESYNC_MS)
    const onVisible = () => {
      if (document.visibilityState === 'visible') void refresh()
    }
    document.addEventListener('visibilitychange', onVisible)
    return () => {
      window.clearInterval(id)
      document.removeEventListener('visibilitychange', onVisible)
    }
  }, [refresh])

  const dayStatus =
    status?.dayStatus === 'CLOSED' || status?.dayStatus === 'OPEN' ? status.dayStatus : null

  const value: BusinessDayContextValue = {
    tanggalSistem: status?.tanggalSistem ?? null,
    dayStatus,
    isOpen: dayStatus === 'OPEN',
    isClosed: dayStatus === 'CLOSED',
    loading,
    clockOffsetMs,
    refresh,
  }

  return <BusinessDayContext.Provider value={value}>{children}</BusinessDayContext.Provider>
}

export function useBusinessDay(): BusinessDayContextValue {
  const ctx = useContext(BusinessDayContext)
  if (!ctx) {
    throw new Error('useBusinessDay harus dipakai di dalam BusinessDayProvider')
  }
  return ctx
}
