import { HddOutlined, InboxOutlined } from '@ant-design/icons'
import { Alert, App, Button, Spin, Upload } from 'antd'
import type { UploadFile } from 'antd/es/upload/interface'
import { useState } from 'react'
import { restoreUploads } from '../../api/backup'
import {
  BACKUP_TRIAL_BLOCKED_MESSAGE,
  backupRestoreUploadsPageDescription,
  isBackupFeatureUnlocked,
  isBackupTrialBlockedError,
  RESTORE_UPLOADS_WARNING_DETAIL,
  RESTORE_UPLOADS_WARNING_TITLE,
} from '../../backup/backupDisplay'
import {
  RESTORE_CONFIRM_TOKEN,
  restoreZipFileError,
} from '../../backup/restoreConfirm'
import { useBranding } from '../../branding/BrandingContext'
import { RestoreConfirmModal } from '../../components/backup/RestoreConfirmModal'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import styles from '../setting/SettingPage.module.css'

function fileFromUpload(item: UploadFile | undefined): File | null {
  const raw = item?.originFileObj
  return raw instanceof File ? raw : null
}

export function RestoreUploadsPage() {
  const { message } = App.useApp()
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
    const error = restoreZipFileError(file)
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
    const error = restoreZipFileError(selectedFile)
    if (error) {
      message.warning(error)
      return
    }
    setConfirmOpen(true)
  }

  const onConfirmRestore = async () => {
    const error = restoreZipFileError(selectedFile)
    if (error || selectedFile == null) {
      throw new Error(error ?? 'File zip uploads wajib diunggah untuk restore.')
    }
    setBusy(true)
    try {
      const result = await restoreUploads(selectedFile, RESTORE_CONFIRM_TOKEN)
      setConfirmOpen(false)
      setSelectedFile(null)
      setFileList([])
      message.success(result.message)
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
        { label: 'Restore Uploads' },
      ]}
      title="Restore Uploads"
      description={backupRestoreUploadsPageDescription(showBlocked)}
      icon={<HddOutlined />}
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
            type="warning"
            showIcon
            message={RESTORE_UPLOADS_WARNING_TITLE}
            description={RESTORE_UPLOADS_WARNING_DETAIL}
          />

          <div className={styles.panel}>
            <h2 className={styles.cardTitle}>Unggah zip uploads</h2>
            <p className={styles.hint}>
              Pilih file <strong>.zip</strong> hasil Backup Uploads. Foto dan file di folder
              nasabah, agunan, avatar, dan perusahaan akan diganti. Database tidak diubah dan Anda
              tidak dipaksa logout.
            </p>
            <Upload.Dragger
              accept=".zip,application/zip,application/x-zip-compressed"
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
                const error = restoreZipFileError(file)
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
              <p className="ant-upload-text">Klik atau tarik file .zip ke sini</p>
              <p className="ant-upload-hint">
                Hanya arsip uploads (.zip) yang berisi folder nasabah, agunan, avatar, dan/atau
                company.
              </p>
            </Upload.Dragger>
            <div style={{ marginTop: 16 }}>
              <Button
                type="primary"
                danger
                disabled={!canOpenConfirm}
                onClick={onOpenConfirm}
              >
                Restore uploads
              </Button>
            </div>
          </div>

          <RestoreConfirmModal
            target="uploads"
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
