import { useEffect, useMemo, type ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router-dom'
import { App } from 'antd'
import {
  canAccessBackupHub,
  canAccessMasterHub,
  canAccessOtorisasiHub,
  canAccessPelaporanHub,
  canAccessPengajuanHub,
  canAccessProsesPinjamHub,
  canAccessSettingHub,
  canAccessTransaksiHub,
  canAccessAuditHub,
  hasMenu,
  MENU_CATALOG,
  menuCodeForPath,
  type HubMenuCode,
} from '../access/menuCatalog'
import { useAuth } from './AuthContext'

const HUB_ACCESS: Record<HubMenuCode, (menus: string[] | undefined, sa?: boolean) => boolean> = {
  SETTING_HUB: canAccessSettingHub,
  MASTER_HUB: canAccessMasterHub,
  PENGAJUAN_HUB: canAccessPengajuanHub,
  TRANSAKSI_HUB: canAccessTransaksiHub,
  PROSES_PINJAM_HUB: canAccessProsesPinjamHub,
  OTORISASI_HUB: canAccessOtorisasiHub,
  PELAPORAN_HUB: canAccessPelaporanHub,
  BACKUP_HUB: canAccessBackupHub,
  AUDIT_HUB: canAccessAuditHub,
}

const HUB_LABEL: Record<HubMenuCode, string> = {
  SETTING_HUB: 'Setting',
  MASTER_HUB: 'Master',
  PENGAJUAN_HUB: 'Pengajuan Kredit',
  TRANSAKSI_HUB: 'Transaksi',
  // Label UI diganti dari "Proses Pinjam" → "Admin Kredit" (hub code tetap PROSES_PINJAM_HUB).
  PROSES_PINJAM_HUB: 'Admin Kredit',
  OTORISASI_HUB: 'Otorisasi',
  PELAPORAN_HUB: 'Pelaporan',
  BACKUP_HUB: 'Backup & Restore',
  AUDIT_HUB: 'Audit',
}

function isHubMenuCode(code: string): code is HubMenuCode {
  return code in HUB_ACCESS
}

/**
 * Guard route berdasarkan menu aktif user.
 * URL tanpa hak → pesan ID + redirect Dashboard.
 *
 * Uses App.useApp() — RequireMenu is rendered inside <AntApp> (main.tsx → App.tsx).
 */
export function RequireMenu({ children }: { children: ReactNode }) {
  const { message } = App.useApp()
  const { user } = useAuth()
  const location = useLocation()

  const menuCode = useMemo(() => menuCodeForPath(location.pathname), [location.pathname])
  const allowed = useMemo(() => {
    if (!user) {
      return false
    }
    if (!menuCode || menuCode === 'DASHBOARD' || menuCode === 'BANTUAN') {
      return true
    }
    if (isHubMenuCode(menuCode)) {
      return HUB_ACCESS[menuCode](user.menus, user.sa)
    }
    // Alias Aktifkan Menu / Hak / Limit: cukup punya SETTING_USER (atau SA)
    if (menuCode === 'SETTING_MENU' || menuCode === 'SETTING_HAK' || menuCode === 'SETTING_LIMIT_USER') {
      return hasMenu(user.menus, 'SETTING_USER', user.sa) || hasMenu(user.menus, menuCode, user.sa)
    }
    return hasMenu(user.menus, menuCode, user.sa)
  }, [user, menuCode])

  useEffect(() => {
    if (!user || !menuCode || menuCode === 'DASHBOARD' || menuCode === 'BANTUAN' || allowed) {
      return
    }
    if (isHubMenuCode(menuCode)) {
      message.error(`Anda tidak memiliki akses menu ${HUB_LABEL[menuCode]}`)
      return
    }
    message.error(
      `Anda tidak memiliki akses menu ${
        MENU_CATALOG.find((m) => m.code === menuCode)?.label ?? menuCode
      }`,
    )
  }, [user, menuCode, allowed, location.pathname, message])

  if (!allowed) {
    return <Navigate to="/" replace />
  }

  return <>{children}</>
}
