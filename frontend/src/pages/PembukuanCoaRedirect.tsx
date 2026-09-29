import { Navigate } from 'react-router-dom'

/** Alias ringan Pembukuan → COA ke Master Pembukuan / Chart of Accounts. */
export function PembukuanCoaRedirect() {
  return <Navigate to="/master/pembukuan/coa" replace />
}
