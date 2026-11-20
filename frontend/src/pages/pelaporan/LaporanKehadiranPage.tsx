import { App, Button, DatePicker, Radio, Space, Table, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import dayjs, { type Dayjs } from 'dayjs'
import { useMemo, useState } from 'react'
import {
  fetchLaporanKehadiran,
  type LaporanKehadiranMode,
  type LaporanKehadiranRow,
} from '../../api/laporanKehadiran'
import { useBranding } from '../../branding/BrandingContext'
import { exportLaporanKehadiranExcel } from '../../utils/laporanKehadiranExport'
import styles from '../setting/SettingPage.module.css'

const { RangePicker } = DatePicker

export function LaporanKehadiranPage() {
  const { message } = App.useApp()
  const { edgeLicensed } = useBranding()
  const [range, setRange] = useState<[Dayjs, Dayjs]>(() => [
    dayjs().startOf('month'),
    dayjs().endOf('month'),
  ])
  const [mode, setMode] = useState<LaporanKehadiranMode>('hari_kerja')
  const [rows, setRows] = useState<LaporanKehadiranRow[]>([])
  const [loading, setLoading] = useState(false)
  const [exporting, setExporting] = useState(false)

  const columns: ColumnsType<LaporanKehadiranRow> = useMemo(
    () => [
      { title: 'Tanggal', dataIndex: 'tanggal', width: 120 },
      { title: 'Username', dataIndex: 'username', width: 120 },
      { title: 'Nama', dataIndex: 'fullName', ellipsis: true },
      { title: 'Jam', dataIndex: 'jamDisplay', width: 120 },
      { title: 'Cabang masuk', dataIndex: 'kodeCabangMasuk', width: 110 },
      { title: 'Cabang pulang', dataIndex: 'kodeCabangPulang', width: 110 },
      {
        title: 'Keterangan',
        dataIndex: 'keteranganText',
        render: (text: string, row) => {
          if (row.keteranganKind === 'OK') {
            return <Typography.Text strong style={{ color: '#15803d' }}>{text}</Typography.Text>
          }
          if (row.keteranganKind === 'BERMASALAH') {
            return <Typography.Text strong style={{ color: '#b91c1c' }}>{text}</Typography.Text>
          }
          return text
        },
      },
    ],
    [],
  )

  const onLoad = async () => {
    setLoading(true)
    try {
      const data = await fetchLaporanKehadiran({
        from: range[0].format('YYYY-MM-DD'),
        to: range[1].format('YYYY-MM-DD'),
        mode,
      })
      setRows(data)
      message.success(`Memuat ${data.length} baris`)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat laporan')
    } finally {
      setLoading(false)
    }
  }

  const onExport = async () => {
    setExporting(true)
    try {
      const data =
        rows.length > 0
          ? rows
          : await fetchLaporanKehadiran({
              from: range[0].format('YYYY-MM-DD'),
              to: range[1].format('YYYY-MM-DD'),
              mode,
            })
      if (rows.length === 0) setRows(data)
      await exportLaporanKehadiranExcel(data, {
        from: range[0].format('YYYY-MM-DD'),
        to: range[1].format('YYYY-MM-DD'),
        mode,
      })
      message.success('Excel laporan kehadiran berhasil diunduh')
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal export Excel')
    } finally {
      setExporting(false)
    }
  }

  if (!edgeLicensed) {
    return (
      <div className={styles.panel}>
        <Typography.Paragraph>
          Lisensi EDGE belum aktif. Aktifkan di Pengaturan → Lisensi.
        </Typography.Paragraph>
      </div>
    )
  }

  return (
    <div className={styles.panel}>
      <Typography.Title level={4} style={{ marginTop: 0 }}>
        Laporan Kehadiran
      </Typography.Title>
      <Space wrap style={{ marginBottom: 16 }}>
        <RangePicker
          value={range}
          onChange={(v) => {
            if (v?.[0] && v?.[1]) setRange([v[0], v[1]])
          }}
          format="YYYY-MM-DD"
        />
        <Radio.Group
          value={mode}
          onChange={(e) => setMode(e.target.value)}
          optionType="button"
          options={[
            { label: 'Hari kerja', value: 'hari_kerja' },
            { label: 'Hari kalender', value: 'kalender' },
          ]}
        />
        <Button type="primary" loading={loading} onClick={() => void onLoad()}>
          Tampilkan
        </Button>
        <Button loading={exporting} onClick={() => void onExport()}>
          Export Excel
        </Button>
      </Space>
      <Table
        rowKey={(r) => `${r.userId}-${r.tanggal}`}
        columns={columns}
        dataSource={rows}
        loading={loading}
        size="small"
        pagination={{ pageSize: 50, showSizeChanger: true }}
        scroll={{ x: 960 }}
      />
    </div>
  )
}
