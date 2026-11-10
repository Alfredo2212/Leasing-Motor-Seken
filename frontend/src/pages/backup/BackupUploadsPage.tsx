import { CloudDownloadOutlined, DownloadOutlined } from '@ant-design/icons'
import { Alert, App, Button, Spin } from 'antd'
import { useState } from 'react'
import { downloadUploadsBackup } from '../../api/backup'
import {
  BACKUP_TRIAL_BLOCKED_MESSAGE,
  backupUploadsPageDescription,
  isBackupFeatureUnlocked,
  isBackupTrialBlockedError,
} from '../../backup/backupDisplay'
import { useBranding } from '../../branding/BrandingContext'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import styles from '../setting/SettingPage.module.css'

export function BackupUploadsPage() {
  const { message } = App.useApp()
  const { licenseState, loading: licenseLoading } = useBranding()
  const [apiBlocked, setApiBlocked] = useState(false)
  const [manualBusy, setManualBusy] = useState(false)

  const licensePending = licenseLoading && licenseState == null
  const knownBlocked = licenseState != null && !isBackupFeatureUnlocked(licenseState)
  const showBlocked = knownBlocked || apiBlocked

  const onManualBackup = async () => {
    setManualBusy(true)
    try {
      const result = await downloadUploadsBackup('GET')
      message.success(`Cadangan uploads berhasil diunduh (${result.filename}).`)
    } catch (err) {
      if (isBackupTrialBlockedError(err)) {
        setApiBlocked(true)
        return
      }
      message.error(err instanceof Error ? err.message : 'Gagal mengunduh cadangan uploads.')
    } finally {
      setManualBusy(false)
    }
  }

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Backup & Restore', to: '/backup' },
        { label: 'Backup Uploads' },
      ]}
      title="Backup Uploads"
      description={backupUploadsPageDescription(showBlocked)}
      icon={<CloudDownloadOutlined />}
      actions={
        showBlocked || licensePending ? undefined : (
          <Button
            type="primary"
            icon={<DownloadOutlined />}
            loading={manualBusy}
            onClick={() => void onManualBackup()}
          >
            Unduh zip uploads
          </Button>
        )
      }
    >
      {licensePending ? (
        <div className={styles.panel}>
          <Spin />
        </div>
      ) : showBlocked ? (
        <Alert type="info" showIcon message={BACKUP_TRIAL_BLOCKED_MESSAGE} />
      ) : (
        <div className={styles.panel}>
          <h2 className={styles.cardTitle}>Isi arsip zip</h2>
          <p className={styles.hint}>
            Satu unduhan berisi folder unggahan <strong>nasabah</strong>, <strong>agunan</strong>,{' '}
            <strong>avatar</strong>, dan <strong>perusahaan (company)</strong>. Folder audit tidak
            disertakan. Cadangan uploads hanya manual lewat peramban; tidak dibuat otomatis saat
            Start of Day atau End of Day.
          </p>
        </div>
      )}
    </SettingPageLayout>
  )
}
