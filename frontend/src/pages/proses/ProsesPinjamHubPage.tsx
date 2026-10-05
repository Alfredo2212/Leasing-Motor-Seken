import {
  CalendarOutlined,
  CarOutlined,
  DollarOutlined,
  FileDoneOutlined,
  SolutionOutlined,
  TeamOutlined,
  ThunderboltOutlined,
} from '@ant-design/icons'
import { useMemo } from 'react'
import { hasMenu } from '../../access/menuCatalog'
import { useAuth } from '../../auth/AuthContext'
import { MenuHubPage, type HubCard } from '../hub/MenuHubPage'

/** Hub parent menu — label UI diganti dari "Proses Pinjam" → "Menu Admin Kredit" (route tetap /proses). */
export function ProsesPinjamHubPage() {
  const { user } = useAuth()
  const can = (code: string) => hasMenu(user?.menus, code, user?.sa)

  const cards = useMemo<HubCard[]>(
    () =>
      [
        {
          key: 'nasabah',
          path: '/proses/nasabah',
          title: 'Nasabah',
          description: 'Kelola data debitur dan profil nasabah pembiayaan.',
          icon: <TeamOutlined />,
          tone: 'blue' as const,
          visible: can('NASABAH'),
        },
        {
          key: 'kredit',
          path: '/proses/kredit',
          title: 'Kredit',
          description: 'Buat dan kelola kontrak kredit pembiayaan motor.',
          icon: <SolutionOutlined />,
          tone: 'indigo' as const,
          visible: can('KREDIT'),
        },
        {
          key: 'dropping',
          path: '/proses/dropping',
          title: 'Dropping',
          description: 'Proses pencairan (dropping) dana kredit ke nasabah.',
          icon: <FileDoneOutlined />,
          tone: 'teal' as const,
          visible: can('DROPPING'),
        },
        {
          key: 'agunan',
          path: '/proses/agunan',
          title: 'Agunan',
          description: 'Kelola data jaminan / agunan terkait kontrak kredit.',
          icon: <CarOutlined />,
          tone: 'amber' as const,
          visible: can('AGUNAN'),
        },
        {
          key: 'jadwal',
          path: '/proses/jadwal',
          title: 'Jadwal Angsuran',
          description: 'Lihat dan kelola jadwal angsuran kontrak kredit.',
          icon: <CalendarOutlined />,
          tone: 'slate' as const,
          visible: can('JADWAL'),
        },
        {
          key: 'pelunasan',
          path: '/proses/pelunasan',
          title: 'Pelunasan Dipercepat',
          description: 'Proses pelunasan kredit lebih awal sesuai ketentuan.',
          icon: <ThunderboltOutlined />,
          tone: 'blue' as const,
          visible: can('TRANSAKSI_PELUNASAN_DIPERCEPAT'),
        },
        {
          key: 'manual-debet',
          path: '/proses/manual-debet',
          title: 'Manual Debet Angsuran',
          description: 'Potong angsuran due/overdue dari titipan tanpa menunggu EOD.',
          icon: <DollarOutlined />,
          tone: 'teal' as const,
          visible: can('MANUAL_DEBET_ANGSURAN'),
        },
      ]
        .filter((c) => c.visible)
        .map(({ visible: _v, ...card }) => card),
    [user?.menus, user?.sa],
  )

  return (
    <MenuHubPage
      crumbs={[{ label: 'Dashboard', to: '/' }, { label: 'Menu Admin Kredit' }]}
      title="Menu Admin Kredit"
      description="Pilih tahap proses pembiayaan yang ingin dikelola"
      icon={<TeamOutlined />}
      cards={cards}
      infoTitle="Informasi Menu Admin Kredit"
      infoItems={[
        <>
          Akses diberikan <strong>per tahap proses</strong> sesuai menu yang diaktifkan
        </>,
        <>
          Parent <strong>Menu Admin Kredit</strong> muncul jika minimal satu tahap aktif
        </>,
      ]}
    />
  )
}
