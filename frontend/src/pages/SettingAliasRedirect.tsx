import { Navigate, useSearchParams } from 'react-router-dom'

/** Alias sidebar → tab yang sama di Setting User. */
export function SettingAliasRedirect({ tab }: { tab: 'menu' | 'limit' }) {
  const [params] = useSearchParams()
  const next = new URLSearchParams(params)
  next.set('tab', tab)
  return <Navigate to={`/setting/users?${next.toString()}`} replace />
}
