import { App } from 'antd'
import { useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import { fetchMe } from '../api/auth'
import { useBranding } from '../branding/BrandingContext'
import { useAuth } from './AuthContext'
import { IdleSessionTracker } from './IdleSessionTracker'
import { requiresPasswordChange } from './passwordGate'
import {
  notifySessionExpired,
  onMustChangePassword,
  onSessionExpired,
} from './sessionExpiry'

/**
 * Inside BrowserRouter: redirect ke /login saat sesi berakhir (401 / idle / LICENSE_LOCKED),
 * redirect ke /ganti-password saat must-change/expired terdeteksi,
 * dan pantau /api/me saat tab fokus kembali.
 *
 * Uses App.useApp() — SessionGuards is rendered inside <AntApp> (main.tsx → App.tsx).
 */
export function SessionGuards() {
  const { message } = App.useApp()
  const { user, refresh } = useAuth()
  const { refreshLicense } = useBranding()
  const navigate = useNavigate()

  useEffect(() => {
    return onSessionExpired((msg) => {
      void (async () => {
        try {
          await refreshLicense()
        } catch {
          // Layar login tetap memakai status terakhir.
        }
        if (msg) {
          message.warning(msg)
        }
        navigate('/login', { replace: true })
      })()
    })
  }, [navigate, message, refreshLicense])

  useEffect(() => {
    return onMustChangePassword((msg) => {
      if (msg) {
        message.warning(msg)
      }
      void (async () => {
        try {
          await refresh()
        } catch {
          // ignore — still force gate screen
        }
        navigate('/ganti-password', { replace: true })
      })()
    })
  }, [navigate, refresh, message])

  useEffect(() => {
    if (!user) {
      return
    }

    const checkSession = async () => {
      try {
        const me = await fetchMe()
        if (!me) {
          notifySessionExpired('Belum login atau sesi berakhir')
          return
        }
        if (requiresPasswordChange(me)) {
          await refresh()
          if (window.location.pathname !== '/ganti-password') {
            navigate('/ganti-password', { replace: true })
          }
        }
      } catch {
        // ignore transient errors
      }
    }

    const onFocus = () => {
      void checkSession()
    }
    const onVisibility = () => {
      if (document.visibilityState === 'visible') {
        void checkSession()
      }
    }

    window.addEventListener('focus', onFocus)
    document.addEventListener('visibilitychange', onVisibility)

    const intervalId = window.setInterval(() => {
      void checkSession()
    }, 60_000)

    return () => {
      window.removeEventListener('focus', onFocus)
      document.removeEventListener('visibilitychange', onVisibility)
      window.clearInterval(intervalId)
    }
  }, [user, navigate, refresh])

  return user ? <IdleSessionTracker /> : null
}
