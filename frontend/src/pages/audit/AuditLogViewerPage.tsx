import { DownloadOutlined, FileSearchOutlined, ReloadOutlined } from '@ant-design/icons'
import { Alert, App, Button, DatePicker, Empty, Input, Space, Spin } from 'antd'
import dayjs, { type Dayjs } from 'dayjs'
import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  downloadAuditLog,
  fetchAuditLog,
  type AuditLogContent,
  type AuditLogKind,
} from '../../api/audit'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import styles from '../setting/SettingPage.module.css'

const KIND_META: Record<
  AuditLogKind,
  { title: string; description: string; crumb: string }
> = {
  interface: {
    title: 'Audit / Log Interface',
    description: 'Jejak aksi pengguna di antarmuka aplikasi',
    crumb: 'Log Interface',
  },
  database: {
    title: 'Audit / Log Database',
    description: 'Jejak SQL yang dijalankan aplikasi',
    crumb: 'Log Database',
  },
  backend: {
    title: 'Audit / Log Backend',
    description: 'Aliran log aplikasi backend',
    crumb: 'Log Backend',
  },
}

type AuditLogViewerPageProps = {
  kind: AuditLogKind
}

export function AuditLogViewerPage({ kind }: AuditLogViewerPageProps) {
  const { message } = App.useApp()
  const meta = KIND_META[kind]
  const [date, setDate] = useState<Dayjs>(() => dayjs())
  const [loading, setLoading] = useState(false)
  const [downloading, setDownloading] = useState(false)
  const [data, setData] = useState<AuditLogContent | null>(null)
  const [filter, setFilter] = useState('')

  const dateStr = date.format('YYYY-MM-DD')

  const load = useCallback(
    async (d: Dayjs) => {
      setLoading(true)
      try {
        const result = await fetchAuditLog(kind, d.format('YYYY-MM-DD'))
        setData(result)
      } catch (err) {
        setData(null)
        message.error(err instanceof Error ? err.message : 'Gagal memuat audit log')
      } finally {
        setLoading(false)
      }
    },
    [kind, message],
  )

  useEffect(() => {
    void load(dayjs(dateStr))
  }, [load, dateStr])

  const filteredContent = useMemo(() => {
    const raw = data?.content ?? ''
    const q = filter.trim().toLowerCase()
    if (!q) return raw
    return raw
      .split('\n')
      .filter((line) => line.toLowerCase().includes(q))
      .join('\n')
  }, [data?.content, filter])

  const handleDownload = async () => {
    setDownloading(true)
    try {
      await downloadAuditLog(kind, dateStr)
      message.success('Unduhan audit log dimulai')
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mengunduh audit log')
    } finally {
      setDownloading(false)
    }
  }

  const empty = !loading && (!data || !data.exists || !(data.content ?? '').trim())
  const filterEmpty = !empty && filter.trim() !== '' && !filteredContent.trim()

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Audit', to: '/audit' },
        { label: meta.crumb },
      ]}
      title={meta.title}
      description={meta.description}
      icon={<FileSearchOutlined />}
      actions={
        <Space wrap>
          <DatePicker
            value={date}
            onChange={(v) => {
              if (v) setDate(v)
            }}
            format="DD/MM/YYYY"
            allowClear={false}
          />
          <Button icon={<ReloadOutlined />} onClick={() => void load(date)} loading={loading}>
            Muat ulang
          </Button>
          <Button
            type="primary"
            icon={<DownloadOutlined />}
            onClick={() => void handleDownload()}
            loading={downloading}
            disabled={!data?.exists}
          >
            Unduh .txt
          </Button>
        </Space>
      }
    >
      <div className={styles.infoBar} style={{ marginBottom: 16 }}>
        <Space wrap style={{ width: '100%', justifyContent: 'space-between' }}>
          <Input.Search
            allowClear
            placeholder="Cari teks dalam log hari ini…"
            value={filter}
            onChange={(e) => setFilter(e.target.value)}
            style={{ maxWidth: 420 }}
          />
          {data?.exists ? (
            <span className={styles.pageDesc}>
              {dateStr} · {(data.sizeBytes / 1024).toFixed(1)} KB
              {data.truncated ? ' · ditampilkan sebagian (tail)' : ''}
            </span>
          ) : null}
        </Space>
      </div>

      {data?.truncated && data.note ? (
        <Alert type="warning" showIcon style={{ marginBottom: 16 }} message={data.note} />
      ) : null}

      <Spin spinning={loading}>
        {empty ? (
          <Empty
            description={`Tidak ada log untuk tanggal ${date.format('DD/MM/YYYY')}. File akan muncul setelah ada peristiwa yang tercatat.`}
          />
        ) : filterEmpty ? (
          <Empty description="Tidak ada baris yang cocok dengan pencarian." />
        ) : (
          <pre
            style={{
              margin: 0,
              padding: 16,
              maxHeight: 'calc(100vh - 320px)',
              overflow: 'auto',
              background: '#0f172a',
              color: '#e2e8f0',
              borderRadius: 8,
              fontSize: 12,
              lineHeight: 1.55,
              whiteSpace: 'pre-wrap',
              wordBreak: 'break-word',
            }}
          >
            {filteredContent}
          </pre>
        )}
      </Spin>
    </SettingPageLayout>
  )
}
