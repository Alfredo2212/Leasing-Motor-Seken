import { CloudUploadOutlined, InboxOutlined } from '@ant-design/icons'
import { Alert, App, Button, Spin, Upload } from 'antd'
import type { UploadFile } from 'antd/es/upload/interface'
import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { restoreDatabase } from '../../api/backup'
import { useAuth } from '../../auth/AuthContext'
import { notifySessionExpired } from '../../auth/sessionExpiry'
import {
  BACKUP_TRIAL_BLOCKED_MESSAGE,
  backupRestoreDatabasePageDescription,
  isBackupFeatureUnlocked,
  isBackupTrialBlockedError,
  RESTORE_DATABASE_WARNING_DETAIL,
  RESTORE_DATABASE_WARNING_TITLE,
} from '../../backup/backupDisplay'
import {
  RESTORE_CONFIRM_TOKEN,
  restoreSqlFileError,
} from '../../backup/restoreConfirm'
import { useBranding } from '../../branding/BrandingContext'
import { RestoreConfirmModal } from '../../components/backup/RestoreConfirmModal'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import styles from '../setting/SettingPage.module.css'

function fileFromUpload(item: UploadFile | undefined): File | null {
  const raw = item?.originFileObj
  return raw instanceof File ? raw : null
}

export function RestoreDatabasePage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const { logout } = useAuth()
  const { licenseState, loading: licenseLoading } = useBranding()
  const [fileList, setFileList] = useState<UploadFile[]>([])
  const [selectedFile, setSelectedFile] = useState<File | null>(null)
  const [apiBlocked, setApiBlocked] = useState(false)
  const [confirmOpen, setConfirmOpen] = useState(false)
  const [busy, setBusy] = useState(false)

  const licensePending = licenseLoading && licenseState == null
  const knownBlocked = licenseState != null && !isBackupFeatureUnlocked(licenseState)
  const showBlocked = knownBlocked || apiBlocked
  const canOpenConfirm = selectedFile != null && !busy && !showBlocked

  const applySelectedFile = (file: File | null) => {
    const error = restoreSqlFileError(file)
    if (error) {
      setSelectedFile(null)
      setFileList([])
      if (file != null) {
        message.error(error)
      }
      return
    }
    setSelectedFile(file)
  }

  const onOpenConfirm = () => {
    const error = restoreSqlFileError(selectedFile)
    if (error) {
      message.warning(error)
      return
    }
    setConfirmOpen(true)
  }

  const onConfirmRestore = async () => {
    const error = restoreSqlFileError(selectedFile)
    if (error || selectedFile == null) {
      throw new Error(error ?? 'File dump SQL wajib diunggah untuk restore database.')
    }
    setBusy(true)
    try {
      const result = await restoreDatabase(selectedFile, RESTORE_CONFIRM_TOKEN)
      try {
        await logout()
      } catch {
        notifySessionExpired()
      }
      message.success(result.message)
      navigate('/login', { replace: true })
    } catch (err) {
      if (isBackupTrialBlockedError(err)) {
        setApiBlocked(true)
        setConfirmOpen(false)
        return
      }
      throw err
    } finally {
      setBusy(false)
    }
  }

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Backup & Restore', to: '/backup' },
        { label: 'Restore Database' },
      ]}
      title="Restore Database"
      description={backupRestoreDatabasePageDescription(showBlocked)}
      icon={<CloudUploadOutlined />}
    >
      {licensePending ? (
        <div className={styles.panel}>
          <Spin />
        </div>
      ) : showBlocked ? (
        <Alert type="info" showIcon message={BACKUP_TRIAL_BLOCKED_MESSAGE} />
      ) : (
        <>
          <Alert
            type="error"
            showIcon
            message={RESTORE_DATABASE_WARNING_TITLE}
            description={RESTORE_DATABASE_WARNING_DETAIL}
          />

          <div className={styles.panel}>
            <h2 className={styles.cardTitle}>Unggah dump SQL</h2>
            <p className={styles.hint}>
              Pilih file <strong>.sql</strong> hasil Backup Database. File unggahan (nasabah,
              agunan, avatar, perusahaan) tidak diubah. Restore tetap lewat unggah di halaman ini,
              bukan dari daftar cadangan otomatis.
            </p>
            <Upload.Dragger
              accept=".sql,application/sql"
              maxCount={1}
              multiple={false}
              disabled={busy}
              fileList={fileList}
              beforeUpload={() => false}
              onChange={({ fileList: next }) => {
                const latest = next.at(-1)
                const file = fileFromUpload(latest)
                if (!file) {
                  setSelectedFile(null)
                  setFileList([])
                  return
                }
                const error = restoreSqlFileError(file)
                if (error) {
                  applySelectedFile(file)
                  return
                }
                setSelectedFile(file)
                setFileList([
                  {
                    uid: latest?.uid ?? file.name,
                    name: file.name,
                    status: 'done',
                    originFileObj: file as UploadFile['originFileObj'],
                  },
                ])
              }}
              onRemove={() => {
                setSelectedFile(null)
                setFileList([])
              }}
            >
              <p className="ant-upload-drag-icon">
                <InboxOutlined />
              </p>
              <p className="ant-upload-text">Klik atau tarik file .sql ke sini</p>
              <p className="ant-upload-hint">Hanya dump PostgreSQL penuh (.sql).</p>
            </Upload.Dragger>
            <div style={{ marginTop: 16 }}>
              <Button
                type="primary"
                danger
                disabled={!canOpenConfirm}
                onClick={onOpenConfirm}
              >
                Restore database
              </Button>
            </div>
          </div>

          <RestoreConfirmModal
            target="database"
            open={confirmOpen}
            filename={selectedFile?.name}
            confirmLoading={busy}
            onCancel={() => {
              if (!busy) setConfirmOpen(false)
            }}
            onConfirm={onConfirmRestore}
          />
        </>
      )}
    </SettingPageLayout>
  )
}
