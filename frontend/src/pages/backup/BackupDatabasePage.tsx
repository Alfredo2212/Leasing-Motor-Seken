import { DatabaseOutlined, DownloadOutlined, ReloadOutlined } from '@ant-design/icons'
import { Alert, App, Button, Flex, Spin, Table } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useCallback, useEffect, useState } from 'react'
import {
  downloadAutoDatabaseBackup,
  downloadDatabaseBackup,
  listAutoDatabaseBackups,
  type AutoBackupItem,
} from '../../api/backup'
import {
  BACKUP_TRIAL_BLOCKED_MESSAGE,
  backupDatabasePageDescription,
  formatBackupSize,
  formatBackupTimestamp,
  isBackupFeatureUnlocked,
  isBackupTrialBlockedError,
} from '../../backup/backupDisplay'
import { useBranding } from '../../branding/BrandingContext'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import styles from '../setting/SettingPage.module.css'

export function BackupDatabasePage() {
  const { message } = App.useApp()
  const { licenseState, loading: licenseLoading } = useBranding()
  const [items, setItems] = useState<AutoBackupItem[]>([])
  const [loadingList, setLoadingList] = useState(false)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [apiBlocked, setApiBlocked] = useState(false)
  const [manualBusy, setManualBusy] = useState(false)
  const [downloadingName, setDownloadingName] = useState<string | null>(null)

  const licensePending = licenseLoading && licenseState == null
  const knownBlocked = licenseState != null && !isBackupFeatureUnlocked(licenseState)
  const showBlocked = knownBlocked || apiBlocked

  const loadList = useCallback(async () => {
    setLoadingList(true)
    setLoadError(null)
    try {
      const result = await listAutoDatabaseBackups()
      setItems(result.items)
    } catch (err) {
      if (isBackupTrialBlockedError(err)) {
        setApiBlocked(true)
        setItems([])
        return
      }
      const text = err instanceof Error ? err.message : 'Gagal memuat daftar cadangan otomatis.'
      setItems([])
      setLoadError(text)
      message.error(text)
    } finally {
      setLoadingList(false)
    }
  }, [message])

  useEffect(() => {
    if (licensePending || knownBlocked || apiBlocked) return
    void loadList()
  }, [licensePending, knownBlocked, apiBlocked, loadList])

  const onManualBackup = async () => {
    setManualBusy(true)
    try {
      const result = await downloadDatabaseBackup('GET')
      message.success(`Cadangan database berhasil diunduh (${result.filename}).`)
    } catch (err) {
      if (isBackupTrialBlockedError(err)) {
        setApiBlocked(true)
        return
      }
      message.error(err instanceof Error ? err.message : 'Gagal mengunduh cadangan database.')
    } finally {
      setManualBusy(false)
    }
  }

  const onDownloadAuto = async (filename: string) => {
    setDownloadingName(filename)
    try {
      const result = await downloadAutoDatabaseBackup(filename)
      message.success(`Cadangan otomatis berhasil diunduh (${result.filename}).`)
    } catch (err) {
      if (isBackupTrialBlockedError(err)) {
        setApiBlocked(true)
        return
      }
      message.error(err instanceof Error ? err.message : 'Gagal mengunduh cadangan otomatis.')
    } finally {
      setDownloadingName(null)
    }
  }

  const columns: ColumnsType<AutoBackupItem> = [
    {
      title: 'Nama berkas',
      dataIndex: 'filename',
      ellipsis: true,
    },
    {
      title: 'Waktu',
      dataIndex: 'lastModifiedEpochMs',
      width: 190,
      render: (value: number) => formatBackupTimestamp(value),
    },
    {
      title: 'Ukuran',
      dataIndex: 'sizeBytes',
      width: 120,
      render: (value: number) => formatBackupSize(value),
    },
    {
      title: 'Aksi',
      key: 'aksi',
      width: 120,
      render: (_, row) => (
        <Button
          type="link"
          icon={<DownloadOutlined />}
          loading={downloadingName === row.filename}
          disabled={downloadingName != null && downloadingName !== row.filename}
          onClick={() => void onDownloadAuto(row.filename)}
        >
          Unduh
        </Button>
      ),
    },
  ]

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Backup & Restore', to: '/backup' },
        { label: 'Backup Database' },
      ]}
      title="Backup Database"
      description={backupDatabasePageDescription(showBlocked)}
      icon={<DatabaseOutlined />}
      actions={
        showBlocked || licensePending ? undefined : (
          <Button
            type="primary"
            icon={<DownloadOutlined />}
            loading={manualBusy}
            onClick={() => void onManualBackup()}
          >
            Backup sekarang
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
        <>
          <div className={styles.panel}>
            <h2 className={styles.cardTitle}>Cadangan manual</h2>
            <p className={styles.hint}>
              Dump SQL penuh PostgreSQL, termasuk status lisensi. Berkas diunduh lewat peramban dan
              tidak memakai slot cadangan otomatis.
            </p>
          </div>

          <div className={styles.panel}>
            <Flex justify="space-between" align="flex-start" gap={12} wrap>
              <div>
                <h2 className={styles.cardTitle}>Cadangan otomatis</h2>
                <p className={styles.hint}>
                  Berkas SQL yang dibuat server sebelum Start of Day dan sebelum setiap End of Day,
                  paling baru di atas, hingga 100 berkas. Daftar ini hanya untuk unduh. Pemulihan
                  database dilakukan lewat menu Restore Database.
                </p>
              </div>
              <Button icon={<ReloadOutlined />} onClick={() => void loadList()} loading={loadingList}>
                Muat ulang
              </Button>
            </Flex>
            <Table
              style={{ marginTop: 16 }}
              rowKey="filename"
              loading={loadingList}
              columns={columns}
              dataSource={items}
              pagination={items.length > 10 ? { pageSize: 10, showSizeChanger: false } : false}
              locale={{
                emptyText: loadError ?? 'Belum ada cadangan otomatis.',
              }}
            />
          </div>
        </>
      )}
    </SettingPageLayout>
  )
}
