import { useEffect } from 'react'
import { useLocation } from 'react-router-dom'
import { logOpenPage } from './interfaceAudit'

/** Catat OPEN_PAGE sekali per perubahan lokasi (dalam shell terautentikasi). */
export function InterfaceAuditTracker() {
  const location = useLocation()

  useEffect(() => {
    logOpenPage(location.pathname, location.search)
  }, [location.pathname, location.search])

  return null
}
