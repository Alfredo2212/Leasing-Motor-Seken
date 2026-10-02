import { message } from 'antd'
import { useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import { fetchMe } from '../api/auth'
import { useAuth } from './AuthContext'
import { IdleSessionTracker } from './IdleSessionTracker'
import { notifySessionExpired, onSessionExpired } from './sessionExpiry'

/**
 * Inside BrowserRouter: redirect ke /login saat sesi berakhir (401 / idle),
 * dan pantau /api/me saat tab fokus kembali.
 */
export function SessionGuards() {
  const { user } = useAuth()
  const navigate = useNavigate()

  useEffect(() => {
    return onSessionExpired((msg) => {
      if (msg) {
        message.warning(msg)
      }
      navigate('/login', { replace: true })
    })
  }, [navigate])

  useEffect(() => {
    if (!user) {
      return
    }

    const checkSession = async () => {
      try {
        const me = await fetchMe()
        if (!me) {
          notifySessionExpired('Belum login atau sesi berakhir')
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
  }, [user])

  return user ? <IdleSessionTracker /> : null
}
