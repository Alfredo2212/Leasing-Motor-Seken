import { useEffect, useRef } from 'react'
import { getSessionIdle } from '../api/security'
import { useAuth } from './AuthContext'
import { requiresPasswordChange } from './passwordGate'
import { notifySessionExpired } from './sessionExpiry'

const DEFAULT_IDLE_MINUTES = 15
const ACTIVITY_EVENTS: (keyof WindowEventMap)[] = [
  'mousemove',
  'mousedown',
  'keydown',
  'scroll',
  'touchstart',
  'click',
]

/**
 * Client-side idle detector: no activity for configured minutes → logout + /login.
 * No warning countdown. Server also enforces HttpSession maxInactiveInterval.
 */
export function IdleSessionTracker() {
  const { user, logout } = useAuth()
  const lastActivityRef = useRef(Date.now())
  const idleMinutesRef = useRef(DEFAULT_IDLE_MINUTES)
  const kickingRef = useRef(false)

  useEffect(() => {
    if (!user) {
      return
    }

    idleMinutesRef.current =
      typeof user.sessionIdleMinutes === 'number' && user.sessionIdleMinutes > 0
        ? user.sessionIdleMinutes
        : DEFAULT_IDLE_MINUTES
    lastActivityRef.current = Date.now()
    kickingRef.current = false

    let cancelled = false
    // During must-change gate, /api/security/session is blocked — use /me value only.
    const canPollSecuritySession = !requiresPasswordChange(user)
    if (canPollSecuritySession) {
      ;(async () => {
        try {
          const settings = await getSessionIdle()
          if (!cancelled && settings.sessionIdleMinutes > 0) {
            idleMinutesRef.current = settings.sessionIdleMinutes
          }
        } catch {
          // keep login/me value
        }
      })()
    }

    const markActivity = () => {
      lastActivityRef.current = Date.now()
    }

    for (const eventName of ACTIVITY_EVENTS) {
      window.addEventListener(eventName, markActivity, { passive: true })
    }

    const intervalId = window.setInterval(() => {
      if (kickingRef.current) {
        return
      }
      const idleMs = idleMinutesRef.current * 60_000
      if (Date.now() - lastActivityRef.current < idleMs) {
        return
      }
      kickingRef.current = true
      void (async () => {
        try {
          await logout()
        } catch {
          // ignore — client state cleared via notify
        } finally {
          notifySessionExpired('Sesi berakhir karena tidak ada aktivitas')
        }
      })()
    }, 5_000)

    const refreshIdleId = canPollSecuritySession
      ? window.setInterval(() => {
          void (async () => {
            try {
              const settings = await getSessionIdle()
              if (!cancelled && settings.sessionIdleMinutes > 0) {
                idleMinutesRef.current = settings.sessionIdleMinutes
              }
            } catch {
              // ignore
            }
          })()
        }, 60_000)
      : 0

    return () => {
      cancelled = true
      window.clearInterval(intervalId)
      if (refreshIdleId) {
        window.clearInterval(refreshIdleId)
      }
      for (const eventName of ACTIVITY_EVENTS) {
        window.removeEventListener(eventName, markActivity)
      }
    }
  }, [user, logout])

  return null
}
