import type { ReactNode } from 'react'
import {
  ApartmentOutlined,
  BankOutlined,
  CalendarOutlined,
  WalletOutlined,
} from '@ant-design/icons'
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
  return (
    <GroupShell
      title="Master Operasional"
      description="Kalender operasional dan parameter hari kerja"
      icon={<CalendarOutlined />}
      tabs={[{ key: 'hari-libur', path: '/master/operasional/hari-libur', label: 'Hari Libur' }]}
    />
  )
}

export function MasterPembukuanLayout() {
  return (
    <GroupShell
      title="Master Pembukuan"
      description="Struktur akun buku besar dan mapping pembukuan"
      icon={<BankOutlined />}
      tabs={[
        {
          key: 'coa',
          path: '/master/pembukuan/coa',
          label: 'Chart of Accounts',
        },
      ]}
    />
  )
}

export function MasterTransaksiLayout() {
  return (
    <GroupShell
      title="Master Transaksi"
      description="Titipan Nasabah global, Kas Kasanah, serta mapping COA Setoran / Penarikan / Pendapatan / Biaya per user"
      icon={<WalletOutlined />}
      tabs={[
        {
          key: 'titipan-nasabah',
          path: '/master/transaksi/titipan-nasabah',
          label: 'Titipan Nasabah',
        },
        { key: 'kas', path: '/master/transaksi/kas', label: 'Kas' },
        { key: 'setoran', path: '/master/transaksi/setoran', label: 'Setoran' },
        { key: 'penarikan', path: '/master/transaksi/penarikan', label: 'Penarikan' },
        { key: 'pendapatan', path: '/master/transaksi/pendapatan', label: 'Pendapatan' },
        { key: 'biaya', path: '/master/transaksi/biaya', label: 'Biaya' },
      ]}
    />
  )
}

export function MasterKreditLayout() {
  return (
    <GroupShell
      title="Master Kredit"
      description="Produk, parameter kredit, dan mapping biaya"
      icon={<ApartmentOutlined />}
      tabs={[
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
      ]}
    />
  )
}
