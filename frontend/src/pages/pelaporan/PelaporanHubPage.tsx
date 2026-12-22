import {
  AccountBookOutlined,
  AppstoreOutlined,
  BarChartOutlined,
  CarOutlined,
  FileTextOutlined,
  FundOutlined,
  LineChartOutlined,
  PieChartOutlined,
  SolutionOutlined,
  TeamOutlined,
  TransactionOutlined,
  WalletOutlined,
} from '@ant-design/icons'
import { useMemo } from 'react'
import { hasMenu } from '../../access/menuCatalog'
import { useAuth } from '../../auth/AuthContext'
import { MenuHubPage, type HubCard } from '../hub/MenuHubPage'

export function PelaporanHubPage() {
  const { user } = useAuth()
  const can = (code: string) => hasMenu(user?.menus, code, user?.sa)

  const cards = useMemo<HubCard[]>(
    () =>
      [
        {
          key: 'jurnal',
          path: '/pelaporan/jurnal',
          title: 'Laporan Jurnal',
          description: 'Lihat jurnal transaksi pembukuan per periode.',
          icon: <FileTextOutlined />,
          tone: 'blue' as const,
          visible: can('LAPORAN_JURNAL'),
        },
        {
          key: 'buku-besar',
          path: '/pelaporan/buku-besar',
          title: 'Laporan Buku Besar',
          description: 'Tampilkan mutasi buku besar per akun.',
          icon: <AccountBookOutlined />,
          tone: 'indigo' as const,
          visible: can('LAPORAN_BUKU_BESAR'),
        },
        {
          key: 'angsuran',
          path: '/pelaporan/angsuran',
          title: 'Laporan Angsuran',
          description: 'Pantau status angsuran dan kolektibilitas.',
          icon: <FundOutlined />,
          tone: 'teal' as const,
          visible: can('LAPORAN_ANGSURAN'),
        },
        {
          key: 'nominatif-kredit',
          path: '/pelaporan/nominatif-kredit',
          title: 'Laporan Nominatif Kredit',
          description: 'Daftar nominatif kontrak kredit aktif.',
          icon: <SolutionOutlined />,
          tone: 'amber' as const,
          visible: can('LAPORAN_NOMINATIF_KREDIT'),
        },
        {
          key: 'nasabah',
          path: '/pelaporan/nasabah',
          title: 'Laporan Nasabah',
          description: 'Ringkasan dan detail data nasabah pembiayaan.',
          icon: <TeamOutlined />,
          tone: 'slate' as const,
          visible: can('LAPORAN_NASABAH'),
        },
        {
          key: 'agunan',
          path: '/pelaporan/agunan',
          title: 'Laporan Agunan',
          description: 'Laporan data jaminan / agunan terkait kredit.',
          icon: <CarOutlined />,
          tone: 'blue' as const,
          visible: can('LAPORAN_AGUNAN'),
        },
        {
          key: 'transaksi',
          path: '/pelaporan/transaksi',
          title: 'Laporan Transaksi',
          description: 'Rekap transaksi operasional per jenis dan periode.',
          icon: <TransactionOutlined />,
          tone: 'indigo' as const,
          visible: can('LAPORAN_TRANSAKSI'),
        },
        {
          key: 'neraca',
          path: '/pelaporan/neraca',
          title: 'Laporan Neraca',
          description: 'Posisi neraca keuangan pada tanggal tertentu.',
          icon: <PieChartOutlined />,
          tone: 'teal' as const,
          visible: can('LAPORAN_NERACA'),
        },
        {
          key: 'laba-rugi',
          path: '/pelaporan/laba-rugi',
          title: 'Laporan Laba Rugi',
          description: 'Ringkasan pendapatan dan beban per periode.',
          icon: <LineChartOutlined />,
          tone: 'amber' as const,
          visible: can('LAPORAN_LABA_RUGI'),
        },
        {
          key: 'inventaris',
          path: '/pelaporan/inventaris',
          title: 'Laporan Inventaris',
          description:
            'Daftar dokumen inventaris berwujud dan tidak berwujud beserta progress amortisasi.',
          icon: <AppstoreOutlined />,
          tone: 'slate' as const,
          visible: can('LAPORAN_INVENTARIS'),
        },
        {
          key: 'bdd',
          path: '/pelaporan/bdd',
          title: 'Laporan BDD',
          description: 'Daftar dokumen biaya dibayar di muka beserta progress amortisasi.',
          icon: <WalletOutlined />,
          tone: 'blue' as const,
          visible: can('LAPORAN_BDD'),
        },
        {
          key: 'persediaan',
          path: '/pelaporan/persediaan',
          title: 'Laporan Persediaan',
          description: 'Daftar stok Persediaan Kendaraan dan Lainnya.',
          icon: <CarOutlined />,
          tone: 'slate' as const,
          visible: can('LAPORAN_PERSEDIAAN'),
        },
        {
          key: 'kas-kasanah',
          path: '/pelaporan/kas-kasanah',
          title: 'Laporan Kas Kasanah',
          description:
            'Transaksi Kas Kasanah dan posisi denominasi vault per tanggal (live / snapshot EOD).',
          icon: <WalletOutlined />,
          tone: 'blue' as const,
          visible: can('LAPORAN_KAS_KASANAH'),
        },
        {
          key: 'kehadiran',
          path: '/pelaporan/kehadiran',
          title: 'Laporan Kehadiran',
          description: 'Rekapan absensi masuk/pulang per user dan tanggal (lisensi EDGE).',
          icon: <TeamOutlined />,
          tone: 'teal' as const,
          visible: can('LAPORAN_KEHADIRAN'),
        },
        {
          key: 'collector',
          path: '/pelaporan/collector',
          title: 'Laporan Collector',
          description: 'Rekapan feedback Telepon / Kunjungan / SP dari Edge (lisensi EDGE).',
          icon: <SolutionOutlined />,
          tone: 'amber' as const,
          visible: can('LAPORAN_COLLECTOR'),
        },
      ]
        .filter((c) => c.visible)
        .map(({ visible: _v, ...card }) => card),
    [user?.menus, user?.sa],
  )

  return (
    <MenuHubPage
      crumbs={[{ label: 'Dashboard', to: '/' }, { label: 'Pelaporan' }]}
      title="Pelaporan"
      description="Pilih laporan yang ingin ditampilkan"
      icon={<BarChartOutlined />}
      cards={cards}
      infoTitle="Informasi Pelaporan"
      infoItems={[
        <>
          Akses diberikan <strong>per jenis laporan</strong> sesuai menu yang diaktifkan
        </>,
        <>
          Parent <strong>Pelaporan</strong> muncul jika minimal satu laporan aktif
        </>,
      ]}
    />
  )
}
