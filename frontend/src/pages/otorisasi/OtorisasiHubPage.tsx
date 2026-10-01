import {
  AuditOutlined,
  InboxOutlined,
  HourglassOutlined,
  SendOutlined,
} from '@ant-design/icons'
import { useMemo } from 'react'
import { hasMenu } from '../../access/menuCatalog'
import { useAuth } from '../../auth/AuthContext'
import { MenuHubPage, type HubCard } from '../hub/MenuHubPage'

export function OtorisasiHubPage() {
  const { user } = useAuth()
  const can = (code: string) => hasMenu(user?.menus, code, user?.sa)

  const cards = useMemo<HubCard[]>(
    () =>
      [
        {
          key: 'pending',
          path: '/otorisasi/pending',
          title: 'Otorisasi Pending',
          description: 'Pantau permintaan otorisasi yang masih menunggu keputusan.',
          icon: <HourglassOutlined />,
          tone: 'amber' as const,
          visible: can('OTORISASI_PENDING'),
        },
        {
          key: 'inbox',
          path: '/otorisasi/inbox',
          title: 'Inbox Otorisasi',
          description: 'Daftar permintaan otorisasi yang perlu Anda putuskan.',
          icon: <InboxOutlined />,
          tone: 'blue' as const,
          visible: can('OTORISASI_INBOX'),
        },
        {
          key: 'outbox',
          path: '/otorisasi/outbox',
          title: 'Outbox Otorisasi',
          description: 'Riwayat permintaan otorisasi yang Anda ajukan.',
          icon: <SendOutlined />,
          tone: 'indigo' as const,
          visible: can('OTORISASI_OUTBOX'),
        },
      ]
        .filter((c) => c.visible)
        .map(({ visible: _v, ...card }) => card),
    [user?.menus, user?.sa],
  )

  return (
    <MenuHubPage
      crumbs={[{ label: 'Dashboard', to: '/' }, { label: 'Otorisasi' }]}
      title="Otorisasi"
      description="Pilih kotak otorisasi yang ingin dibuka"
      icon={<AuditOutlined />}
      cards={cards}
      infoTitle="Informasi Otorisasi"
      infoItems={[
        <>
          Akses diberikan <strong>per kotak otorisasi</strong> sesuai menu yang diaktifkan
        </>,
        <>
          Parent <strong>Otorisasi</strong> muncul jika minimal satu kotak aktif
        </>,
      ]}
    />
  )
}
