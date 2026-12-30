import {
  CheckSquareOutlined,
  FileExcelOutlined,
  FileTextOutlined,
  FolderOpenOutlined,
  FundProjectionScreenOutlined,
} from '@ant-design/icons'
import { useMemo } from 'react'
import { hasMenu, isAddonMenuAvailable } from '../../access/menuCatalog'
import { useAuth } from '../../auth/AuthContext'
import { useBranding } from '../../branding/BrandingContext'
import { MenuHubPage, type HubCard } from '../hub/MenuHubPage'

export function PengajuanHubPage() {
  const { user } = useAuth()
  const { activeModules } = useBranding()
  const can = (code: string) =>
    isAddonMenuAvailable(code, activeModules) && hasMenu(user?.menus, code, user?.sa)

  const cards = useMemo<HubCard[]>(
    () =>
      [
        {
          key: 'bap',
          path: '/pengajuan/bap',
          title: 'BAP',
          description: 'Berita Acara Pemeriksaan pengajuan kredit — masih dalam pengembangan.',
          icon: <FileTextOutlined />,
          tone: 'blue' as const,
          visible: can('PENGAJUAN_BAP'),
        },
        {
          key: 'denah',
          path: '/pengajuan/denah',
          title: 'Denah Lokasi',
          description: 'Titik alamat nasabah, peta dari kantor, dan cetak PDF.',
          icon: <FolderOpenOutlined />,
          tone: 'blue' as const,
          visible: can('PENGAJUAN_DENAH'),
        },
        {
          key: 'checklist',
          path: '/pengajuan/checklist',
          title: 'Checklist Kredit',
          description: 'Checklist kelengkapan dokumen kredit — masih dalam pengembangan.',
          icon: <CheckSquareOutlined />,
          tone: 'teal' as const,
          visible: can('PENGAJUAN_CHECKLIST'),
        },
        {
          key: 'scoring',
          path: '/pengajuan/scoring',
          title: 'Scoring',
          description: 'Penilaian kelayakan kredit konsumsi metode 5C dan cetak laporan PDF.',
          icon: <FundProjectionScreenOutlined />,
          tone: 'indigo' as const,
          visible: can('PENGAJUAN_SCORING'),
        },
        {
          key: 'surat-pk',
          path: '/pengajuan/surat-pk',
          title: 'Surat PK',
          description: 'Pilih kredit dan unduh surat perjanjian kredit dalam format Excel.',
          icon: <FileExcelOutlined />,
          tone: 'teal' as const,
          visible: can('PENGAJUAN_SURAT_PK'),
        },
      ]
        .filter((c) => c.visible)
        .map(({ visible: _v, ...card }) => card),
    [user?.menus, user?.sa, activeModules],
  )

  return (
    <MenuHubPage
      crumbs={[{ label: 'Dashboard', to: '/' }, { label: 'Pengajuan Kredit' }]}
      title="Pengajuan Kredit"
      description="Pilih menu pengajuan yang ingin dibuka"
      icon={<FolderOpenOutlined />}
      cards={cards}
      infoTitle="Informasi Pengajuan Kredit"
      infoItems={[
        <>
          Akses diberikan <strong>per menu pengajuan</strong> sesuai menu yang diaktifkan
        </>,
        <>
          Parent <strong>Pengajuan Kredit</strong> muncul jika minimal satu menu pengajuan aktif
        </>,
        <>Fitur masih dalam pengembangan</>,
      ]}
    />
  )
}
