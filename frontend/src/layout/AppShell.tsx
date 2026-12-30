import {
  AccountBookOutlined,
  ApartmentOutlined,
  AuditOutlined,
  BarChartOutlined,
  CalendarOutlined,
  CameraOutlined,
  CloudServerOutlined,
  DashboardOutlined,
  DollarOutlined,
  FileSearchOutlined,
  FolderOpenOutlined,
  KeyOutlined,
  LogoutOutlined,
  MenuFoldOutlined,
  MenuUnfoldOutlined,
  QuestionCircleOutlined,
  SearchOutlined,
  SettingOutlined,
  TeamOutlined,
  UserOutlined,
} from '@ant-design/icons'
import { App, Avatar, Button, Dropdown, Input, Layout, Menu, Modal, Upload, theme } from 'antd'
import type { MenuProps } from 'antd'
import dayjs from 'dayjs'
import { useEffect, useMemo, useState } from 'react'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import { fetchMeAvatarBlob, uploadOwnAvatar } from '../api/auth'
import { InterfaceAuditTracker } from '../audit/InterfaceAuditTracker'
import {
  hasMenu,
  isAddonMenuAvailable,
  canAccessSettingHub,
  canAccessMasterHub,
  canAccessPengajuanHub,
  canAccessTransaksiHub,
  canAccessProsesPinjamHub,
  canAccessOtorisasiHub,
  canAccessPelaporanHub,
  canAccessBackupHub,
  canAccessAuditHub,
} from '../access/menuCatalog'
import { useAuth } from '../auth/AuthContext'
import { VENDOR_LEGAL_NAME } from '../branding/brandingDefaults'
import { useBranding } from '../branding/BrandingContext'
import { BusinessDayBanner } from '../businessDay/BusinessDayBanner'
import { BusinessDayProvider, useBusinessDay } from '../businessDay/BusinessDayContext'
import { SystemDateClock } from '../businessDay/SystemDateClock'
import { BrandLogo } from '../components/BrandLogo'
import { NotificationBellDropdown } from '../components/notifications/NotificationBellDropdown'
import { OtorisasiAssigneePopup } from '../components/otorisasi/OtorisasiAssigneePopup'
import styles from './AppShell.module.css'

const { Header, Sider, Content, Footer } = Layout

type MenuItem = Required<MenuProps>['items'][number]

const YEAR = new Date().getFullYear()

function hubParentLabel(text: string, onOpen: () => void) {
  return (
    <span
      role="link"
      tabIndex={0}
      onClick={(e) => {
        e.stopPropagation()
        onOpen()
      }}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault()
          e.stopPropagation()
          onOpen()
        }
      }}
    >
      {text}
    </span>
  )
}

type HubOpenHandlers = {
  onOpenSettingHub: () => void
  onOpenMasterHub: () => void
  onOpenPengajuanHub: () => void
  onOpenTransaksiHub: () => void
  onOpenProsesPinjamHub: () => void
  onOpenOtorisasiHub: () => void
  onOpenPelaporanHub: () => void
  onOpenBackupHub: () => void
  onOpenAuditHub: () => void
}

function buildPrimaryMenu(
  menus: string[] | undefined,
  sa: boolean,
  hubs: HubOpenHandlers,
  activeModules: string[],
): MenuItem[] {
  const can = (code: string) =>
    isAddonMenuAvailable(code, activeModules) && hasMenu(menus, code, sa)

  const settingChildren: MenuItem[] = []
  if (can('SETTING_SISTEM')) {
    settingChildren.push({ key: '/setting/sistem', label: 'Pengaturan Sistem' })
  }
  if (can('SETTING_USER')) {
    settingChildren.push({ key: '/setting/users', label: 'Pengguna & Akses' })
    settingChildren.push({ key: '/setting/menu', label: 'Aktifkan Menu' })
    settingChildren.push({ key: '/setting/hak', label: 'Hak Otorisasi' })
    settingChildren.push({ key: '/setting/limit', label: 'Limit Transaksi' })
    settingChildren.push({ key: '/setting/keamanan', label: 'Keamanan' })
  }
  if (can('SETTING_PENOMORAN')) {
    settingChildren.push({ key: '/setting/penomoran', label: 'Penomoran' })
  }
  if (can('SETTING_KOLOM_LAPORAN')) {
    settingChildren.push({ key: '/setting/kolom-laporan', label: 'Kolom Laporan' })
  }
  if (can('SETTING_LISENSI')) {
    settingChildren.push({ key: '/setting/lisensi', label: 'Lisensi' })
  }
  if (can('SETTING_JADWAL_OTOMATISASI')) {
    settingChildren.push({ key: '/setting/jadwal-otomatisasi', label: 'Jadwal Otomatisasi' })
  }
  if (can('SETTING_MODEL_AI_FOTO_AGUNAN')) {
    settingChildren.push({ key: '/setting/model-ai-foto-agunan', label: 'Model AI Foto Agunan' })
  }
  if (can('SETTING_SMTP')) {
    settingChildren.push({ key: '/setting/smtp', label: 'SMTP' })
  }

  const masterChildren: MenuItem[] = []
  if (can('MASTER_OPERASIONAL')) {
    masterChildren.push({ key: '/master/operasional', label: 'Master Operasional' })
  }
  if (can('MASTER_OPERASIONAL_KEHADIRAN')) {
    masterChildren.push({ key: '/master/operasional/kehadiran', label: 'Kehadiran' })
  }
  if (can('MASTER_PEMBUKUAN')) {
    masterChildren.push({ key: '/master/pembukuan', label: 'Master Pembukuan' })
  }
  if (can('MASTER_TRANSAKSI')) {
    masterChildren.push({ key: '/master/transaksi', label: 'Master Transaksi' })
  }
  if (can('MASTER_KREDIT')) {
    masterChildren.push({ key: '/master/kredit', label: 'Master Kredit' })
  }
  if (can('MASTER_PENGAJUAN_KR')) {
    masterChildren.push({ key: '/master/pengajuan-kredit', label: 'Master Pengajuan Kredit' })
  }
  if (can('MASTER_LAINNYA')) {
    masterChildren.push({ key: '/master/lainnya', label: 'Master Lainnya' })
  }
  if (can('MASTER_SCORING')) {
    masterChildren.push({ key: '/master/scoring', label: 'Parameter Scoring' })
  }
  // Master Laporan — SA only (Cabang §17 / PHASE 15.2)
  if (sa) {
    masterChildren.push({ key: '/master/laporan', label: 'Master Laporan' })
  }

  const pengajuanChildren: MenuItem[] = []
  if (can('PENGAJUAN_BAP')) {
    pengajuanChildren.push({ key: '/pengajuan/bap', label: 'BAP' })
  }
  if (can('PENGAJUAN_DENAH')) {
    pengajuanChildren.push({ key: '/pengajuan/denah', label: 'Denah Lokasi' })
  }
  if (can('PENGAJUAN_CHECKLIST')) {
    pengajuanChildren.push({ key: '/pengajuan/checklist', label: 'Checklist Kredit' })
  }
  if (can('PENGAJUAN_SCORING')) {
    pengajuanChildren.push({ key: '/pengajuan/scoring', label: 'Scoring' })
  }
  if (can('PENGAJUAN_SURAT_PK')) {
    pengajuanChildren.push({ key: '/pengajuan/surat-pk', label: 'Surat PK' })
  }

  const prosesChildren: MenuItem[] = []
  if (can('NASABAH')) prosesChildren.push({ key: '/proses/nasabah', label: 'Nasabah' })
  if (can('KREDIT')) prosesChildren.push({ key: '/proses/kredit', label: 'Kredit' })
  if (can('DROPPING')) prosesChildren.push({ key: '/proses/dropping', label: 'Dropping' })
  if (can('AGUNAN')) prosesChildren.push({ key: '/proses/agunan', label: 'Agunan' })
  if (can('JADWAL')) prosesChildren.push({ key: '/proses/jadwal', label: 'Jadwal Angsuran' })
  if (can('TRANSAKSI_PELUNASAN_DIPERCEPAT')) {
    prosesChildren.push({ key: '/proses/pelunasan', label: 'Pelunasan Dipercepat' })
  }

  const transaksiChildren: MenuItem[] = []
  if (can('TRANSAKSI_SETORAN')) {
    transaksiChildren.push({ key: '/transaksi/setoran', label: 'Transaksi Setoran' })
  }
  if (can('TRANSAKSI_PENARIKAN')) {
    transaksiChildren.push({ key: '/transaksi/penarikan', label: 'Transaksi Penarikan' })
  }
  if (can('TRANSAKSI_PEMINDAHBUKUAN')) {
    transaksiChildren.push({ key: '/transaksi/pemindahbukuan', label: 'Transaksi Pemindahbukuan' })
  }
  if (can('TRANSAKSI_PENDAPATAN')) {
    transaksiChildren.push({ key: '/transaksi/pendapatan', label: 'Transaksi Pendapatan' })
  }
  if (can('TRANSAKSI_BIAYA')) {
    transaksiChildren.push({ key: '/transaksi/biaya', label: 'Transaksi Biaya' })
  }
  if (can('TRANSAKSI_KAS_KASANAH')) {
    transaksiChildren.push({ key: '/transaksi/kas-kasanah', label: 'Transaksi Kas Kasanah' })
  }
  if (can('TRANSAKSI_LEDGER_LOKAL')) {
    transaksiChildren.push({ key: '/transaksi/ledger-lokal', label: 'Transaksi Ledger Lokal' })
  }
  if (can('TRANSAKSI_REVERSAL')) {
    transaksiChildren.push({ key: '/transaksi/reversal', label: 'Reversal Transaksi' })
  }

  const otorisasiChildren: MenuItem[] = []
  if (can('OTORISASI_PENDING')) {
    otorisasiChildren.push({ key: '/otorisasi/pending', label: 'Otorisasi Pending' })
  }
  if (can('OTORISASI_INBOX')) {
    otorisasiChildren.push({ key: '/otorisasi/inbox', label: 'Inbox Otorisasi' })
  }
  if (can('OTORISASI_OUTBOX')) {
    otorisasiChildren.push({ key: '/otorisasi/outbox', label: 'Outbox Otorisasi' })
  }

  const pembukuanChildren: MenuItem[] = []
  if (can('PEMBUKUAN_RINCIAN_ABA')) {
    pembukuanChildren.push({ key: '/pembukuan/rincian-aba', label: 'Rincian ABA' })
  }
  if (can('PEMBUKUAN_INVENTARIS')) {
    pembukuanChildren.push({ key: '/pembukuan/inventaris', label: 'Inventaris' })
  }
  if (can('PEMBUKUAN_BDD')) {
    pembukuanChildren.push({ key: '/pembukuan/bdd', label: 'BDD' })
  }
  if (can('PEMBUKUAN_PERSEDIAAN')) {
    pembukuanChildren.push({ key: '/pembukuan/persediaan', label: 'Persediaan' })
  }

  const pelaporanChildren: MenuItem[] = []
  if (can('LAPORAN_JURNAL')) {
    pelaporanChildren.push({ key: '/pelaporan/jurnal', label: 'Laporan Jurnal' })
  }
  if (can('LAPORAN_BUKU_BESAR')) {
    pelaporanChildren.push({ key: '/pelaporan/buku-besar', label: 'Laporan Buku Besar' })
  }
  if (can('LAPORAN_ANGSURAN')) {
    pelaporanChildren.push({ key: '/pelaporan/angsuran', label: 'Laporan Angsuran' })
  }
  if (can('LAPORAN_NOMINATIF_KREDIT')) {
    pelaporanChildren.push({ key: '/pelaporan/nominatif-kredit', label: 'Laporan Nominatif Kredit' })
  }
  if (can('LAPORAN_NASABAH')) {
    pelaporanChildren.push({ key: '/pelaporan/nasabah', label: 'Laporan Nasabah' })
  }
  if (can('LAPORAN_AGUNAN')) {
    pelaporanChildren.push({ key: '/pelaporan/agunan', label: 'Laporan Agunan' })
  }
  if (can('LAPORAN_TRANSAKSI')) {
    pelaporanChildren.push({ key: '/pelaporan/transaksi', label: 'Laporan Transaksi' })
  }
  if (can('LAPORAN_NERACA')) {
    pelaporanChildren.push({ key: '/pelaporan/neraca', label: 'Laporan Neraca' })
  }
  if (can('LAPORAN_LABA_RUGI')) {
    pelaporanChildren.push({ key: '/pelaporan/laba-rugi', label: 'Laporan Laba Rugi' })
  }
  if (can('LAPORAN_INVENTARIS')) {
    pelaporanChildren.push({ key: '/pelaporan/inventaris', label: 'Laporan Inventaris' })
  }
  if (can('LAPORAN_BDD')) {
    pelaporanChildren.push({ key: '/pelaporan/bdd', label: 'Laporan BDD' })
  }
  if (can('LAPORAN_PERSEDIAAN')) {
    pelaporanChildren.push({ key: '/pelaporan/persediaan', label: 'Laporan Persediaan' })
  }
  if (can('LAPORAN_KAS_KASANAH')) {
    pelaporanChildren.push({ key: '/pelaporan/kas-kasanah', label: 'Laporan Kas Kasanah' })
  }
  if (can('LAPORAN_KEHADIRAN')) {
    pelaporanChildren.push({ key: '/pelaporan/kehadiran', label: 'Laporan Kehadiran' })
  }
  if (can('LAPORAN_COLLECTOR')) {
    pelaporanChildren.push({ key: '/pelaporan/collector', label: 'Laporan Collector' })
  }

  const auditChildren: MenuItem[] = []
  if (can('AUDIT_LOG_INTERFACE')) {
    auditChildren.push({ key: '/audit/interface', label: 'Log Interface' })
  }
  if (can('AUDIT_LOG_DATABASE')) {
    auditChildren.push({ key: '/audit/database', label: 'Log Database' })
  }
  if (can('AUDIT_LOG_BACKEND')) {
    auditChildren.push({ key: '/audit/backend', label: 'Log Backend' })
  }

  const backupChildren: MenuItem[] = []
  if (can('BACKUP_DATABASE')) {
    backupChildren.push({ key: '/backup/database', label: 'Backup Database' })
  }
  if (can('BACKUP_RESTORE_DATABASE')) {
    backupChildren.push({ key: '/backup/restore-database', label: 'Restore Database' })
  }
  if (can('BACKUP_UPLOADS')) {
    backupChildren.push({ key: '/backup/uploads', label: 'Backup Uploads' })
  }
  if (can('BACKUP_RESTORE_UPLOADS')) {
    backupChildren.push({ key: '/backup/restore-uploads', label: 'Restore Uploads' })
  }

  const items: MenuItem[] = [{ key: '/', icon: <DashboardOutlined />, label: 'Dashboard' }]

  if (settingChildren.length > 0 || canAccessSettingHub(menus, sa)) {
    items.push({
      key: 'setting',
      icon: <SettingOutlined />,
      label: hubParentLabel('Setting', hubs.onOpenSettingHub),
      children: settingChildren,
    })
  }
  if (masterChildren.length > 0 || canAccessMasterHub(menus, sa)) {
    items.push({
      key: 'master',
      icon: <ApartmentOutlined />,
      label: hubParentLabel('Master', hubs.onOpenMasterHub),
      children: masterChildren,
    })
  }
  if (pengajuanChildren.length > 0 || canAccessPengajuanHub(menus, sa)) {
    items.push({
      key: 'pengajuan',
      icon: <FolderOpenOutlined />,
      label: hubParentLabel('Pengajuan Kredit', hubs.onOpenPengajuanHub),
      children: pengajuanChildren,
    })
  }
  // Label UI: dulu "Proses Pinjam", diganti "Admin Kredit" (key/route tetap proses-pinjam / /proses).
  if (prosesChildren.length > 0 || canAccessProsesPinjamHub(menus, sa)) {
    items.push({
      key: 'proses-pinjam',
      icon: <TeamOutlined />,
      label: hubParentLabel('Admin Kredit', hubs.onOpenProsesPinjamHub),
      children: prosesChildren,
    })
  }
  if (transaksiChildren.length > 0 || canAccessTransaksiHub(menus, sa)) {
    items.push({
      key: 'transaksi',
      icon: <DollarOutlined />,
      label: hubParentLabel('Transaksi', hubs.onOpenTransaksiHub),
      children: transaksiChildren,
    })
  }
  if (otorisasiChildren.length > 0 || canAccessOtorisasiHub(menus, sa)) {
    items.push({
      key: 'otorisasi',
      icon: <AuditOutlined />,
      label: hubParentLabel('Otorisasi', hubs.onOpenOtorisasiHub),
      children: otorisasiChildren,
    })
  }
  if (pembukuanChildren.length > 0) {
    items.push({
      key: 'pembukuan',
      icon: <AccountBookOutlined />,
      label: 'Pembukuan',
      children: pembukuanChildren,
    })
  }
  if (pelaporanChildren.length > 0 || canAccessPelaporanHub(menus, sa)) {
    items.push({
      key: 'pelaporan',
      icon: <BarChartOutlined />,
      label: hubParentLabel('Pelaporan', hubs.onOpenPelaporanHub),
      children: pelaporanChildren,
    })
  }
  if (backupChildren.length > 0 || canAccessBackupHub(menus, sa)) {
    items.push({
      key: 'backup',
      icon: <CloudServerOutlined />,
      label: hubParentLabel('Backup & Restore', hubs.onOpenBackupHub),
      children: backupChildren,
    })
  }
  if (auditChildren.length > 0 || canAccessAuditHub(menus, sa)) {
    items.push({
      key: 'audit',
      icon: <FileSearchOutlined />,
      label: hubParentLabel('Audit', hubs.onOpenAuditHub),
      children: auditChildren,
    })
  }

  return items
}

function buildSecondaryMenu(_menus: string[] | undefined, _sa: boolean): MenuItem[] {
  // Bantuan selalu terlihat untuk user login (tidak tergantung grant menu).
  return [
    {
      key: '/bantuan',
      icon: <QuestionCircleOutlined />,
      label: 'Bantuan',
    },
  ]
}

function buildEodMenu(
  menus: string[] | undefined,
  sa: boolean,
  dayStatus: 'OPEN' | 'CLOSED' | null,
): MenuItem[] {
  if (!hasMenu(menus, 'EOD', sa)) {
    return []
  }
  const label = dayStatus === 'CLOSED' ? 'Start of Day' : 'End of Day'
  return [
    {
      key: '/eod',
      icon: <CalendarOutlined />,
      label: <span className={styles.eodMenuLabel}>{label}</span>,
      className: styles.eodMenuItem,
    },
  ]
}

function MotifMotor() {
  return (
    <svg className={styles.siderFootMotif} viewBox="0 0 120 70" fill="none" aria-hidden>
      <path
        d="M18 48c8-10 22-16 38-16 12 0 22 4 30 11l8-6c4 3 7 8 8 14H18Z"
        fill="#fff"
      />
      <circle cx="34" cy="52" r="10" stroke="#fff" strokeWidth="3" />
      <circle cx="88" cy="52" r="10" stroke="#fff" strokeWidth="3" />
      <path d="M48 36h18l10 16H58L48 36Z" fill="#fff" opacity="0.7" />
    </svg>
  )
}

export function AppShell() {
  return (
    <BusinessDayProvider>
      <AppShellInner />
    </BusinessDayProvider>
  )
}

function AppShellInner() {
  const { message } = App.useApp()
  const { user, logout, avatarRevision, applyUser } = useAuth()
  const { namaSistem, displayName: systemDisplayName, tagline, appVersionLabel, activeModules } =
    useBranding()
  const { dayStatus } = useBusinessDay()
  const navigate = useNavigate()
  const location = useLocation()
  const {
    token: { colorBgContainer },
  } = theme.useToken()
  const [collapsed, setCollapsed] = useState(false)
  const [photoModalOpen, setPhotoModalOpen] = useState(false)
  const [uploadingPhoto, setUploadingPhoto] = useState(false)
  const [avatarBlobUrl, setAvatarBlobUrl] = useState<string | null>(null)
  const [localAvatarPreview, setLocalAvatarPreview] = useState<string | null>(null)

  useEffect(() => {
    if (!user?.hasAvatar) {
      setAvatarBlobUrl(null)
      return
    }
    let cancelled = false
    let created: string | null = null
    ;(async () => {
      try {
        const blob = await fetchMeAvatarBlob(avatarRevision)
        if (cancelled) return
        created = URL.createObjectURL(blob)
        if (cancelled) {
          URL.revokeObjectURL(created)
          return
        }
        setAvatarBlobUrl(created)
      } catch {
        if (!cancelled) setAvatarBlobUrl(null)
      }
    })()
    return () => {
      cancelled = true
      if (created) URL.revokeObjectURL(created)
    }
  }, [user?.hasAvatar, avatarRevision])

  const primaryItems = useMemo(
    () =>
      buildPrimaryMenu(user?.menus, Boolean(user?.sa), {
        onOpenSettingHub: () => navigate('/setting'),
        onOpenMasterHub: () => navigate('/master'),
        onOpenPengajuanHub: () => navigate('/pengajuan'),
        onOpenTransaksiHub: () => navigate('/transaksi'),
        onOpenProsesPinjamHub: () => navigate('/proses'),
        onOpenOtorisasiHub: () => navigate('/otorisasi'),
        onOpenPelaporanHub: () => navigate('/pelaporan'),
        onOpenBackupHub: () => navigate('/backup'),
        onOpenAuditHub: () => navigate('/audit'),
      }, activeModules),
    [user?.menus, user?.sa, navigate, activeModules],
  )
  const secondaryItems = useMemo(
    () => buildSecondaryMenu(user?.menus, Boolean(user?.sa)),
    [user?.menus, user?.sa],
  )
  const eodItems = useMemo(
    () => buildEodMenu(user?.menus, Boolean(user?.sa), dayStatus),
    [user?.menus, user?.sa, dayStatus],
  )

  const selectedKey = useMemo(() => {
    const path = location.pathname
    if (path === '/setting' || path === '/setting/') {
      return 'setting'
    }
    if (path === '/master' || path === '/master/') {
      return 'master'
    }
    if (path === '/pengajuan' || path === '/pengajuan/') {
      return 'pengajuan'
    }
    if (path === '/transaksi' || path === '/transaksi/') {
      return 'transaksi'
    }
    if (path === '/proses' || path === '/proses/') {
      return 'proses-pinjam'
    }
    if (path === '/otorisasi' || path === '/otorisasi/') {
      return 'otorisasi'
    }
    if (path === '/pelaporan' || path === '/pelaporan/') {
      return 'pelaporan'
    }
    if (path === '/backup' || path === '/backup/') {
      return 'backup'
    }
    if (path === '/audit' || path === '/audit/') {
      return 'audit'
    }
    if (path.startsWith('/setting/sistem')) {
      return '/setting/sistem'
    }
    if (path.startsWith('/setting/users')) {
      return '/setting/users'
    }
    if (path.startsWith('/setting/menu')) {
      return '/setting/menu'
    }
    if (path.startsWith('/setting/hak')) {
      return '/setting/hak'
    }
    if (path.startsWith('/setting/limit')) {
      return '/setting/limit'
    }
    if (path.startsWith('/setting/penomoran')) {
      return '/setting/penomoran'
    }
    if (path.startsWith('/setting/kolom-laporan')) {
      return '/setting/kolom-laporan'
    }
    if (path.startsWith('/setting/keamanan')) {
      return '/setting/keamanan'
    }
    if (path.startsWith('/master/operasional')) {
      return '/master/operasional'
    }
    if (path.startsWith('/master/pembukuan')) {
      return '/master/pembukuan'
    }
    if (path.startsWith('/master/transaksi')) {
      return '/master/transaksi'
    }
    if (path.startsWith('/master/kredit')) {
      return '/master/kredit'
    }
    if (path.startsWith('/master/pengajuan-kredit')) {
      return '/master/pengajuan-kredit'
    }
    if (path.startsWith('/master/lainnya')) {
      return '/master/lainnya'
    }
    if (path.startsWith('/master/scoring')) {
      return '/master/scoring'
    }
    if (path.startsWith('/pengajuan/scoring')) {
      return '/pengajuan/scoring'
    }
    if (path.startsWith('/pengajuan/surat-pk')) {
      return '/pengajuan/surat-pk'
    }
    if (path.startsWith('/master/laporan')) {
      return '/master/laporan'
    }
    if (path.startsWith('/pelaporan/collector')) {
      return '/pelaporan/collector'
    }
    if (path.startsWith('/otorisasi/pending')) {
      return '/otorisasi/pending'
    }
    if (path.startsWith('/otorisasi/inbox')) {
      return '/otorisasi/inbox'
    }
    if (path.startsWith('/otorisasi/outbox')) {
      return '/otorisasi/outbox'
    }
    if (path === '/eod' || path.startsWith('/eod/')) {
      return '/eod'
    }
    if (path.startsWith('/pembukuan/rincian-aba')) {
      return '/pembukuan/rincian-aba'
    }
    if (path.startsWith('/pembukuan/inventaris')) {
      return '/pembukuan/inventaris'
    }
    if (path.startsWith('/pembukuan/bdd')) {
      return '/pembukuan/bdd'
    }
    if (path.startsWith('/pembukuan/persediaan')) {
      return '/pembukuan/persediaan'
    }
    if (path.startsWith('/audit/interface')) {
      return '/audit/interface'
    }
    if (path.startsWith('/audit/database')) {
      return '/audit/database'
    }
    if (path.startsWith('/audit/backend')) {
      return '/audit/backend'
    }
    if (path === '/bantuan' || path.startsWith('/bantuan/')) {
      return '/bantuan'
    }
    return path
  }, [location.pathname])

  const routeOpenKeys = useMemo(() => {
    if (location.pathname.startsWith('/setting')) return ['setting']
    if (location.pathname.startsWith('/master')) return ['master']
    if (location.pathname.startsWith('/pengajuan')) return ['pengajuan']
    if (location.pathname.startsWith('/transaksi')) return ['transaksi']
    if (location.pathname.startsWith('/proses')) return ['proses-pinjam']
    if (location.pathname.startsWith('/otorisasi')) return ['otorisasi']
    if (location.pathname.startsWith('/pembukuan/rincian-aba')) return ['pembukuan']
    if (location.pathname.startsWith('/pembukuan/inventaris')) return ['pembukuan']
    if (location.pathname.startsWith('/pembukuan/bdd')) return ['pembukuan']
    if (location.pathname.startsWith('/pembukuan/persediaan')) return ['pembukuan']
    if (location.pathname.startsWith('/pelaporan')) return ['pelaporan']
    if (location.pathname.startsWith('/backup')) return ['backup']
    if (location.pathname.startsWith('/audit')) return ['audit']
    return [] as string[]
  }, [location.pathname])

  const [menuOpenKeys, setMenuOpenKeys] = useState<string[]>([])

  useEffect(() => {
    if (collapsed) return
    if (routeOpenKeys.length === 0) return
    setMenuOpenKeys((prev) => Array.from(new Set([...prev, ...routeOpenKeys])))
  }, [collapsed, routeOpenKeys])

  const displayName = user?.fullName?.trim() || user?.username || 'Pengguna'
  const roleLabel =
    user?.roleLabel?.trim() || (user?.sa ? 'Super Admin' : 'Pengguna')
  const homeBranch = user?.homeBranch?.trim()
  const roleWithBranch = homeBranch ? `${roleLabel} (${homeBranch})` : roleLabel
  const lastLoginLabel = user?.lastLoginAt
    ? dayjs(user.lastLoginAt).format('DD/MM/YYYY HH:mm')
    : null
  const headerAvatarSrc = localAvatarPreview ?? avatarBlobUrl ?? undefined

  const onMenuClick: MenuProps['onClick'] = ({ key }) => {
    if (key.startsWith('/')) {
      navigate(key)
    }
  }

  const onLogout = async () => {
    try {
      const msg = await logout()
      message.success(msg)
      navigate('/login', { replace: true })
    } catch (err) {
      const text = err instanceof Error ? err.message : 'Logout gagal'
      message.error(text)
    }
  }

  const onStub = (label: string) => {
    message.info(`${label} — segera hadir.`)
  }

  const onUploadHeaderPhoto = async (file: File) => {
    const preview = URL.createObjectURL(file)
    setLocalAvatarPreview((prev) => {
      if (prev) URL.revokeObjectURL(prev)
      return preview
    })
    setUploadingPhoto(true)
    try {
      const result = await uploadOwnAvatar(file)
      applyUser(result.user, { avatarChanged: true })
      message.success(result.message)
      setPhotoModalOpen(false)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mengunggah foto profil')
    } finally {
      setUploadingPhoto(false)
      setLocalAvatarPreview((prev) => {
        if (prev) URL.revokeObjectURL(prev)
        return null
      })
    }
  }

  const profileMenu: MenuProps['items'] = [
    {
      key: 'password',
      icon: <KeyOutlined />,
      label: 'Ganti password',
      onClick: () => navigate('/ganti-password'),
    },
    {
      key: 'photo',
      icon: <CameraOutlined />,
      label: 'Ganti foto',
      onClick: () => setPhotoModalOpen(true),
    },
    { type: 'divider' },
    {
      key: 'logout',
      icon: <LogoutOutlined />,
      label: 'Keluar',
      danger: true,
      onClick: () => {
        void onLogout()
      },
    },
  ]

  return (
    <Layout className={styles.shell}>
      <InterfaceAuditTracker />
      <Sider
        className={`${styles.sider} ${collapsed ? styles.collapsed : ''}`}
        breakpoint="lg"
        collapsedWidth={72}
        width={248}
        collapsible
        collapsed={collapsed}
        trigger={null}
        onBreakpoint={(broken) => {
          if (broken) setCollapsed(true)
        }}
      >
        <div className={styles.brandBlock}>
          <BrandLogo className={styles.brandLogo} size={collapsed ? 32 : 36} />
          <div className={styles.brandText}>
            <p className={styles.brandName}>{systemDisplayName}</p>
            <p className={styles.brandTagline}>{tagline}</p>
          </div>
        </div>

        <div className={styles.menuScroll}>
          <Menu
            className={styles.primaryMenu}
            theme="dark"
            mode="inline"
            selectedKeys={[selectedKey]}
            openKeys={collapsed ? [] : menuOpenKeys}
            onOpenChange={(keys) => setMenuOpenKeys(keys as string[])}
            items={primaryItems}
            onClick={onMenuClick}
            inlineCollapsed={collapsed}
          />
        </div>

        {secondaryItems.length > 0 || eodItems.length > 0 ? (
          <div className={styles.siderBottomActions}>
            {secondaryItems.length > 0 ? (
              <Menu
                className={styles.secondaryMenu}
                theme="dark"
                mode="inline"
                selectedKeys={[selectedKey]}
                items={secondaryItems}
                onClick={onMenuClick}
                inlineCollapsed={collapsed}
              />
            ) : null}
            {eodItems.length > 0 ? (
              <Menu
                className={styles.eodMenu}
                theme="dark"
                mode="inline"
                selectedKeys={[selectedKey]}
                items={eodItems}
                onClick={onMenuClick}
                inlineCollapsed={collapsed}
              />
            ) : null}
          </div>
        ) : null}

        <div className={styles.siderFoot}>
          <MotifMotor />
          <p className={styles.siderFootMotto}>Bersama mewujudkan mobilitas yang lebih baik.</p>
          <p className={styles.siderFootCopy}>{VENDOR_LEGAL_NAME}</p>
        </div>
      </Sider>

      <Layout className={styles.mainColumn}>
        <Header className={styles.header} style={{ background: colorBgContainer }}>
          <div className={styles.headerLeft}>
            <button
              type="button"
              className={styles.trigger}
              aria-label={collapsed ? 'Perluas menu' : 'Ciutkan menu'}
              onClick={() => setCollapsed((v) => !v)}
            >
              {collapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />}
            </button>
            <Input
              className={styles.search}
              allowClear
              prefix={<SearchOutlined style={{ color: '#9CA3AF' }} />}
              placeholder="Cari debitur, nomor aplikasi, nomor kontrak, atau menu..."
              onPressEnter={() => onStub('Pencarian')}
            />
            <SystemDateClock />
          </div>

          <div className={styles.headerRight}>
            <NotificationBellDropdown />

            <Dropdown menu={{ items: profileMenu }} placement="bottomRight" trigger={['click']}>
              <button type="button" className={styles.profileBtn} aria-label="Menu profil">
                <Avatar
                  size={36}
                  src={headerAvatarSrc}
                  icon={!headerAvatarSrc ? <UserOutlined /> : undefined}
                  style={{ background: 'var(--mk-primary)' }}
                />
                <span className={styles.profileMeta}>
                  <span className={styles.profileName}>{displayName}</span>
                  <span className={styles.profileRole}>{roleWithBranch}</span>
                  {lastLoginLabel ? (
                    <span className={styles.profileLastLogin}>Login: {lastLoginLabel}</span>
                  ) : null}
                </span>
                <span className={styles.profileChevron}>▾</span>
              </button>
            </Dropdown>
          </div>
        </Header>

        <Modal
          title="Ganti foto profil"
          open={photoModalOpen}
          onCancel={() => setPhotoModalOpen(false)}
          footer={null}
          destroyOnHidden
        >
          <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 16, padding: '8px 0 4px' }}>
            <Avatar
              size={96}
              src={headerAvatarSrc}
              icon={!headerAvatarSrc ? <UserOutlined /> : undefined}
              style={{ background: 'var(--mk-primary)' }}
            />
            <Upload
              accept="image/jpeg,image/png,image/jpg"
              maxCount={1}
              showUploadList={false}
              beforeUpload={(file) => {
                void onUploadHeaderPhoto(file)
                return false
              }}
            >
              <Button type="primary" loading={uploadingPhoto} icon={<CameraOutlined />}>
                Pilih foto (JPG/PNG, maks. 2MB)
              </Button>
            </Upload>
          </div>
        </Modal>

        <Content className={styles.content}>
          <div className={styles.contentInner}>
            <BusinessDayBanner />
            <Outlet />
          </div>
        </Content>

        {/* Assignee-side otorisasi popup (poll + stack); putusan Phase 2. */}
        <OtorisasiAssigneePopup />

        <Footer className={styles.footer}>
          <span className={styles.footerCopy}>
            <span>© {YEAR} {namaSistem}. All rights reserved.</span>
            <span>{VENDOR_LEGAL_NAME}</span>
            {appVersionLabel ? <span>{appVersionLabel}</span> : null}
          </span>
          <div className={styles.footerLinks}>
            <button type="button" className={styles.footerLink} onClick={() => onStub('Kebijakan Privasi')}>
              Kebijakan Privasi
            </button>
            <span className={styles.footerSep}>|</span>
            <button type="button" className={styles.footerLink} onClick={() => onStub('Syarat & Ketentuan')}>
              Syarat &amp; Ketentuan
            </button>
            <span className={styles.footerSep}>|</span>
            <button type="button" className={styles.footerLink} onClick={() => onStub('Hubungi Kami')}>
              Hubungi Kami
            </button>
          </div>
        </Footer>
      </Layout>
    </Layout>
  )
}
