import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
  type ReactNode,
} from 'react'
import { getSystemDayStatus, type SystemDayStatus } from '../api/eod'

type BusinessDayContextValue = {
  tanggalSistem: string | null
  dayStatus: 'OPEN' | 'CLOSED' | null
  isOpen: boolean
  isClosed: boolean
  loading: boolean
  refresh: () => Promise<void>
}

const BusinessDayContext = createContext<BusinessDayContextValue | undefined>(undefined)

export function BusinessDayProvider({ children }: { children: ReactNode }) {
  const [status, setStatus] = useState<SystemDayStatus | null>(null)
  const [loading, setLoading] = useState(true)

  const refresh = useCallback(async () => {
    try {
      const next = await getSystemDayStatus()
      setStatus(next)
    } catch {
      // jangan ganggu shell jika gagal; gate backend tetap melindungi
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void refresh()
  }, [refresh])

  const dayStatus =
    status?.dayStatus === 'CLOSED' || status?.dayStatus === 'OPEN' ? status.dayStatus : null

  const value: BusinessDayContextValue = {
    tanggalSistem: status?.tanggalSistem ?? null,
    dayStatus,
    isOpen: dayStatus === 'OPEN',
    isClosed: dayStatus === 'CLOSED',
    loading,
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
