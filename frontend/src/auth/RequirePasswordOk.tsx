import { Spin } from 'antd'
import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from './AuthContext'
import { requiresPasswordChange } from './passwordGate'

/**
 * Blocks AppShell / dashboard until password is changed (must_change or expired).
 */
export function RequirePasswordOk() {
  const { user, loading } = useAuth()

  if (loading) {
    return (
      <div style={{ padding: 48, textAlign: 'center' }}>
        <Spin tip="Memeriksa sesi..." />
      </div>
    )
  }

  if (!user) {
    return <Navigate to="/login" replace />
  }

  if (requiresPasswordChange(user)) {
    return <Navigate to="/ganti-password" replace />
  }

  return <Outlet />
}
