import {
  DollarOutlined,
  FallOutlined,
  FundOutlined,
  PartitionOutlined,
  RiseOutlined,
  RollbackOutlined,
  SwapOutlined,
  ThunderboltOutlined,
  WalletOutlined,
} from '@ant-design/icons'
import { useMemo } from 'react'
import { hasMenu } from '../../access/menuCatalog'
import { useAuth } from '../../auth/AuthContext'
import { MenuHubPage, type HubCard } from '../hub/MenuHubPage'

export function TransaksiHubPage() {
  const { user } = useAuth()
  const can = (code: string) => hasMenu(user?.menus, code, user?.sa)

  const cards = useMemo<HubCard[]>(
    () =>
      [
        {
          key: 'setoran',
          path: '/transaksi/setoran',
          title: 'Transaksi Setoran',
          description: 'Catat setoran tunai atau non-tunai ke rekening terkait.',
          icon: <RiseOutlined />,
          tone: 'teal' as const,
          visible: can('TRANSAKSI_SETORAN'),
        },
        {
          key: 'penarikan',
          path: '/transaksi/penarikan',
          title: 'Transaksi Penarikan',
          description: 'Catat penarikan dana dari rekening terkait.',
          icon: <FallOutlined />,
          tone: 'amber' as const,
          visible: can('TRANSAKSI_PENARIKAN'),
        },
        {
          key: 'pemindahbukuan',
          path: '/transaksi/pemindahbukuan',
          title: 'Transaksi Pemindahbukuan',
          description: 'Pindahkan dana antar rekening dalam satu proses.',
          icon: <SwapOutlined />,
          tone: 'indigo' as const,
          visible: can('TRANSAKSI_PEMINDAHBUKUAN'),
        },
        {
          key: 'pendapatan',
          path: '/transaksi/pendapatan',
          title: 'Transaksi Pendapatan',
          description: 'Catat pendapatan operasional sesuai akun yang ditentukan.',
          icon: <FundOutlined />,
          tone: 'blue' as const,
          visible: can('TRANSAKSI_PENDAPATAN'),
        },
        {
          key: 'biaya',
          path: '/transaksi/biaya',
          title: 'Transaksi Biaya',
          description: 'Catat biaya operasional sesuai akun yang ditentukan.',
          icon: <DollarOutlined />,
          tone: 'slate' as const,
          visible: can('TRANSAKSI_BIAYA'),
        },
        {
          key: 'kas-kasanah',
          path: '/transaksi/kas-kasanah',
          title: 'Transaksi Kas Kasanah',
          description: 'Kelola mutasi kas kasanah dan posisi kas harian.',
          icon: <WalletOutlined />,
          tone: 'teal' as const,
          visible: can('TRANSAKSI_KAS_KASANAH'),
        },
        {
          key: 'ledger-lokal',
          path: '/transaksi/ledger-lokal',
          title: 'Transaksi Ledger Lokal',
          description: 'Entry jurnal ledger lokal untuk penyesuaian pembukuan.',
          icon: <PartitionOutlined />,
          tone: 'indigo' as const,
          visible: can('TRANSAKSI_LEDGER_LOKAL'),
        },
        {
          key: 'reversal',
          path: '/transaksi/reversal',
          title: 'Reversal Transaksi',
          description: 'Batalkan atau reverse transaksi yang sudah tercatat.',
          icon: <RollbackOutlined />,
          tone: 'amber' as const,
          visible: can('TRANSAKSI_REVERSAL'),
        },
        {
          key: 'pelunasan',
          path: '/transaksi/pelunasan',
          title: 'Pelunasan Dipercepat',
          description: 'Proses pelunasan kredit lebih awal sesuai ketentuan.',
          icon: <ThunderboltOutlined />,
          tone: 'blue' as const,
          visible: can('TRANSAKSI_PELUNASAN_DIPERCEPAT'),
        },
      ]
        .filter((c) => c.visible)
        .map(({ visible: _v, ...card }) => card),
    [user?.menus, user?.sa],
  )

  return (
    <MenuHubPage
      crumbs={[{ label: 'Dashboard', to: '/' }, { label: 'Transaksi' }]}
      title="Transaksi"
      description="Pilih jenis transaksi yang ingin diproses"
      icon={<DollarOutlined />}
      cards={cards}
      infoTitle="Informasi Transaksi"
      infoItems={[
        <>
          Akses diberikan <strong>per jenis transaksi</strong> sesuai menu yang diaktifkan
        </>,
        <>
          Parent <strong>Transaksi</strong> muncul jika minimal satu jenis transaksi aktif
        </>,
      ]}
    />
  )
}
