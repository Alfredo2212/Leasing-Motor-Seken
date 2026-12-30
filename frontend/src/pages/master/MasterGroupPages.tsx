import type { ReactNode } from 'react'
import {
  ApartmentOutlined,
  AppstoreOutlined,
  BankOutlined,
  CalendarOutlined,
  FileDoneOutlined,
  WalletOutlined,
} from '@ant-design/icons'
import { hasMenu } from '../../access/menuCatalog'
import { useAuth } from '../../auth/AuthContext'
import { useBranding } from '../../branding/BrandingContext'
import { MasterGroupLayout, type MasterGroupTab } from './MasterGroupLayout'

function GroupShell({
  title,
  description,
  icon,
  tabs,
}: {
  title: string
  description: string
  icon: ReactNode
  tabs: MasterGroupTab[]
}) {
  return (
    <MasterGroupLayout title={title} description={description} icon={icon} tabs={tabs} />
  )
}

export function MasterOperasionalLayout() {
  const { user } = useAuth()
  const { edgeLicensed } = useBranding()
  const tabs: MasterGroupTab[] = [
    { key: 'hari-libur', path: '/master/operasional/hari-libur', label: 'Hari Libur' },
  ]
  if (hasMenu(user?.menus, 'MASTER_OPERASIONAL', user?.sa)) {
    tabs.push({
      key: 'cabang',
      path: '/master/operasional/cabang',
      label: 'Cabang',
    })
  }
  if (edgeLicensed && hasMenu(user?.menus, 'MASTER_OPERASIONAL_KEHADIRAN', user?.sa)) {
    tabs.push({
      key: 'kehadiran',
      path: '/master/operasional/kehadiran',
      label: 'Kehadiran',
    })
  }
  return (
    <GroupShell
      title="Master Operasional"
      description="Kalender operasional, cabang, dan parameter hari kerja"
      icon={<CalendarOutlined />}
      tabs={tabs}
    />
  )
}

export function MasterPembukuanLayout() {
  return (
    <GroupShell
      title="Master Pembukuan"
      description="Struktur akun buku besar, warna COA, dan mapping induk Inventaris / BDD / Persediaan"
      icon={<BankOutlined />}
      tabs={[
        {
          key: 'coa',
          path: '/master/pembukuan/coa',
          label: 'Chart of Accounts',
        },
        {
          key: 'warna-coa',
          path: '/master/pembukuan/warna-coa',
          label: 'Warna COA',
        },
        {
          key: 'inventaris',
          path: '/master/pembukuan/inventaris',
          label: 'Inventaris',
        },
        {
          key: 'bdd',
          path: '/master/pembukuan/bdd',
          label: 'BDD',
        },
        {
          key: 'persediaan',
          path: '/master/pembukuan/persediaan',
          label: 'Persediaan',
        },
      ]}
    />
  )
}

export function MasterTransaksiLayout() {
  return (
    <GroupShell
      title="Master Transaksi"
      description="Titipan Nasabah global, Kas Kasanah otomatis dari leaf Khasanah, Kas Teller per user, pecahan denominasi Kas Kasanah, dan tiga induk COA Bank Non Tunai global (Tabungan / Giro / Deposito) untuk Setoran / Penarikan / Pendapatan / Biaya"
      icon={<WalletOutlined />}
      tabs={[
        {
          key: 'titipan-nasabah',
          path: '/master/transaksi/titipan-nasabah',
          label: 'Titipan Nasabah',
        },
        { key: 'kas', path: '/master/transaksi/kas', label: 'Kas' },
        { key: 'denominasi', path: '/master/transaksi/denominasi', label: 'Denominasi' },
        { key: 'non-tunai', path: '/master/transaksi/non-tunai', label: 'Non Tunai' },
      ]}
    />
  )
}

export function MasterKreditLayout() {
  const { activeModules } = useBranding()
  const tabs: MasterGroupTab[] = [
    { key: 'produk', path: '/master/kredit/produk', label: 'Produk' },
    { key: 'auto-debet', path: '/master/kredit/auto-debet', label: 'Auto Debet' },
    { key: 'jadwal-kredit', path: '/master/kredit/jadwal-kredit', label: 'Jadwal Kredit' },
    { key: 'kolektibilitas', path: '/master/kredit/kolektibilitas', label: 'Kolektibilitas' },
    {
      key: 'pelunasan',
      path: '/master/kredit/pelunasan',
      label: 'Pelunasan Dipercepat',
    },
    { key: 'biaya', path: '/master/kredit/biaya', label: 'Biaya Kredit' },
    {
      key: 'peringatan-kredit',
      path: '/master/kredit/peringatan-kredit',
      label: 'Peringatan Kredit',
    },
  ]
  if (activeModules.includes('SURAT_PK')) {
    tabs.push({ key: 'surat-pk', path: '/master/kredit/surat-pk', label: 'Surat PK' })
  }
  return (
    <GroupShell
      title="Master Kredit"
      description="Produk, parameter kredit, dan mapping biaya"
      icon={<ApartmentOutlined />}
      tabs={tabs}
    />
  )
}

export function MasterPengajuanLayout() {
  return (
    <GroupShell
      title="Master Pengajuan Kredit"
      description="Pengaturan cetak Laporan BAP. Bukan pengaturan Collector."
      icon={<FileDoneOutlined />}
      tabs={[
        {
          key: 'laporan-bap',
          path: '/master/pengajuan-kredit/laporan-bap',
          label: 'Laporan BAP',
        },
      ]}
    />
  )
}

export function MasterLainnyaLayout() {
  return (
    <GroupShell
      title="Master Lainnya"
      description="Pengaturan Collector dan Otorisasi Email Edge"
      icon={<AppstoreOutlined />}
      tabs={[
        { key: 'collector', path: '/master/lainnya/collector', label: 'Collector' },
        {
          key: 'otorisasi-email',
          path: '/master/lainnya/otorisasi-email',
          label: 'Otorisasi Email',
        },
      ]}
    />
  )
}
