import { Navigate } from 'react-router-dom'

/** Alias ringan Pembukuan → COA ke Master Chart of Account. */
export function PembukuanCoaRedirect() {
  return <Navigate to="/master/coa" replace />
}
