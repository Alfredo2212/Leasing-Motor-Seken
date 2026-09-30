import { useEffect, useMemo, type ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router-dom'
import { message } from 'antd'
import {
  canAccessMasterHub,
  canAccessSettingHub,
  hasMenu,
  MENU_CATALOG,
  menuCodeForPath,
} from '../access/menuCatalog'
import { useAuth } from './AuthContext'

/**
 * Guard route berdasarkan menu aktif user.
 * URL tanpa hak → pesan ID + redirect Dashboard.
 */
export function RequireMenu({ children }: { children: ReactNode }) {
  const { user } = useAuth()
  const location = useLocation()

  const menuCode = useMemo(() => menuCodeForPath(location.pathname), [location.pathname])
  const allowed = useMemo(() => {
    if (!user) {
      return false
    }
    if (!menuCode || menuCode === 'DASHBOARD') {
      return true
    }
    if (menuCode === 'SETTING_HUB') {
      return canAccessSettingHub(user.menus, user.sa)
    }
    if (menuCode === 'MASTER_HUB') {
      return canAccessMasterHub(user.menus, user.sa)
    }
    // Alias Aktifkan Menu / Hak / Limit: cukup punya SETTING_USER (atau SA)
    if (menuCode === 'SETTING_MENU' || menuCode === 'SETTING_HAK' || menuCode === 'SETTING_LIMIT_USER') {
      return hasMenu(user.menus, 'SETTING_USER', user.sa) || hasMenu(user.menus, menuCode, user.sa)
    }
    // Alias Pembukuan COA → Master Pembukuan (Chart of Accounts)
    if (menuCode === 'MASTER_PEMBUKUAN') {
      return (
        hasMenu(user.menus, 'MASTER_PEMBUKUAN', user.sa) ||
        hasMenu(user.menus, 'PEMBUKUAN_COA', user.sa)
      )
    }
    return hasMenu(user.menus, menuCode, user.sa)
  }, [user, menuCode])

  useEffect(() => {
    if (
      user &&
      menuCode &&
      menuCode !== 'DASHBOARD' &&
      menuCode !== 'SETTING_HUB' &&
      menuCode !== 'MASTER_HUB' &&
      !allowed
    ) {
      message.error(
        `Anda tidak memiliki akses menu ${
          MENU_CATALOG.find((m) => m.code === menuCode)?.label ?? menuCode
        }`,
      )
    }
    if (user && menuCode === 'SETTING_HUB' && !allowed) {
      message.error('Anda tidak memiliki akses menu Setting')
    }
    if (user && menuCode === 'MASTER_HUB' && !allowed) {
      message.error('Anda tidak memiliki akses menu Master')
    }
  }, [user, menuCode, allowed, location.pathname])

  if (!allowed) {
    return <Navigate to="/" replace />
  }

  return <>{children}</>
}
