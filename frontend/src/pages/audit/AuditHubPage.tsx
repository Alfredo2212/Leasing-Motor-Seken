import {
  DatabaseOutlined,
  DesktopOutlined,
  FileSearchOutlined,
  CodeOutlined,
} from '@ant-design/icons'
import { useMemo } from 'react'
import { hasMenu } from '../../access/menuCatalog'
import { useAuth } from '../../auth/AuthContext'
import { MenuHubPage, type HubCard } from '../hub/MenuHubPage'

export function AuditHubPage() {
  const { user } = useAuth()
  const can = (code: string) => hasMenu(user?.menus, code, user?.sa)

  const cards = useMemo<HubCard[]>(
    () =>
      [
        {
          key: 'interface',
          path: '/audit/interface',
          title: 'Log Interface',
          description: 'Jejak aksi pengguna di antarmuka (buka halaman, simpan, setujui, unduh).',
          icon: <DesktopOutlined />,
          tone: 'blue' as const,
          visible: can('AUDIT_LOG_INTERFACE'),
        },
        {
          key: 'database',
          path: '/audit/database',
          title: 'Log Database',
          description: 'Jejak SQL yang dijalankan aplikasi (termasuk SELECT).',
          icon: <DatabaseOutlined />,
          tone: 'teal' as const,
          visible: can('AUDIT_LOG_DATABASE'),
        },
        {
          key: 'backend',
          path: '/audit/backend',
          title: 'Log Backend',
          description: 'Aliran log aplikasi backend harian (INFO ke atas).',
          icon: <CodeOutlined />,
          tone: 'indigo' as const,
          visible: can('AUDIT_LOG_BACKEND'),
        },
      ]
        .filter((c) => c.visible)
        .map(({ visible: _v, ...card }) => card),
    [user?.menus, user?.sa],
  )

  return (
    <MenuHubPage
      crumbs={[{ label: 'Dashboard', to: '/' }, { label: 'Audit' }]}
      title="Audit"
      description="Pilih jenis log yang ingin dibuka"
      icon={<FileSearchOutlined />}
      cards={cards}
      infoTitle="Informasi Audit"
      infoItems={[
        <>
          Akses diberikan <strong>per jenis log</strong> sesuai menu yang diaktifkan
        </>,
        <>
          Parent <strong>Audit</strong> muncul jika minimal satu jenis log aktif
        </>,
        <>Log disimpan sebagai file harian (.txt) di server — bukan di database</>,
      ]}
    />
  )
}
