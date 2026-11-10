import {
  CloudDownloadOutlined,
  CloudServerOutlined,
  CloudUploadOutlined,
  DatabaseOutlined,
  HddOutlined,
} from '@ant-design/icons'
import { useMemo } from 'react'
import { hasMenu } from '../../access/menuCatalog'
import { useAuth } from '../../auth/AuthContext'
import { backupHubCardDescription, backupHubTrialInfoLine } from '../../backup/backupDisplay'
import { useBranding } from '../../branding/BrandingContext'
import { MenuHubPage, type HubCard } from '../hub/MenuHubPage'

export function BackupHubPage() {
  const { user } = useAuth()
  const { licenseState } = useBranding()
  const can = (code: string) => hasMenu(user?.menus, code, user?.sa)

  const cards = useMemo<HubCard[]>(
    () =>
      [
        {
          key: 'database',
          path: '/backup/database',
          title: 'Backup Database',
          description: backupHubCardDescription('database', licenseState),
          icon: <DatabaseOutlined />,
          tone: 'blue' as const,
          visible: can('BACKUP_DATABASE'),
        },
        {
          key: 'restore-database',
          path: '/backup/restore-database',
          title: 'Restore Database',
          description: backupHubCardDescription('restore-database', licenseState),
          icon: <CloudUploadOutlined />,
          tone: 'amber' as const,
          visible: can('BACKUP_RESTORE_DATABASE'),
        },
        {
          key: 'uploads',
          path: '/backup/uploads',
          title: 'Backup Uploads',
          description: backupHubCardDescription('uploads', licenseState),
          icon: <CloudDownloadOutlined />,
          tone: 'teal' as const,
          visible: can('BACKUP_UPLOADS'),
        },
        {
          key: 'restore-uploads',
          path: '/backup/restore-uploads',
          title: 'Restore Uploads',
          description: backupHubCardDescription('restore-uploads', licenseState),
          icon: <HddOutlined />,
          tone: 'slate' as const,
          visible: can('BACKUP_RESTORE_UPLOADS'),
        },
      ]
        .filter((c) => c.visible)
        .map(({ visible: _v, ...card }) => card),
    [user?.menus, user?.sa, licenseState],
  )

  return (
    <MenuHubPage
      crumbs={[{ label: 'Dashboard', to: '/' }, { label: 'Backup & Restore' }]}
      title="Backup & Restore"
      description="Pilih jenis backup atau restore yang ingin dibuka"
      icon={<CloudServerOutlined />}
      cards={cards}
      infoTitle="Informasi Backup & Restore"
      infoItems={[
        <>
          Akses diberikan <strong>per jenis backup/restore</strong> sesuai menu yang diaktifkan
        </>,
        <>
          Parent <strong>Backup & Restore</strong> muncul jika minimal satu menu backup/restore aktif
        </>,
        <>{backupHubTrialInfoLine(licenseState)}</>,
      ]}
    />
  )
}
