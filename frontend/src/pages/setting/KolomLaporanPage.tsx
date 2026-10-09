import { useEffect, useMemo, useState } from 'react'
import {
  Alert,
  App,
  Button,
  Card,
  Select,
  Space,
  Switch,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  ArrowDownOutlined,
  ArrowUpOutlined,
  ColumnHeightOutlined,
  ReloadOutlined,
  SaveOutlined,
} from '@ant-design/icons'
import {
  getAllKolomLaporanPrefs,
  resetKolomLaporanPrefs,
  saveKolomLaporanPrefs,
} from '../../api/kolomLaporan'
import {
  LAPORAN_REPORT_KEYS,
  LAPORAN_REPORT_LABELS,
  prefsFromResolved,
  resolveReportColumns,
  type LaporanReportKey,
  type ResolvedReportColumn,
} from '../../reportColumns'
import { SettingPageLayout } from './SettingPageLayout'

const { Text } = Typography

type EditorRow = ResolvedReportColumn & { index: number }

export function KolomLaporanPage() {
  const { message, modal } = App.useApp()
  const [reportKey, setReportKey] = useState<LaporanReportKey>('JURNAL')
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [rows, setRows] = useState<ResolvedReportColumn[]>([])
  const [dirty, setDirty] = useState(false)

  const catalogEmpty = rows.length === 0

  const load = async (key: LaporanReportKey) => {
    setLoading(true)
    setDirty(false)
    try {
      const all = await getAllKolomLaporanPrefs()
      const prefs = all.reports?.[key]?.columns ?? null
      setRows(resolveReportColumns(key, prefs))
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat pengaturan kolom')
      setRows(resolveReportColumns(key, null))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load(reportKey)
  }, [reportKey])

  const moveRow = (from: number, direction: -1 | 1) => {
    setRows((prev) => {
      const next = prev.slice()
      const to = from + direction
      if (to < 0 || to >= next.length) return prev
      if (next[from].locked || next[to].locked) return prev
      if (next[from].positionHint !== 'normal' || next[to].positionHint !== 'normal') {
        return prev
      }
      const tmp = next[from]
      next[from] = next[to]
      next[to] = tmp
      return next.map((r, order) => ({ ...r, order }))
    })
    setDirty(true)
  }

  const setVisible = (key: string, visible: boolean) => {
    setRows((prev) =>
      prev.map((r) => {
        if (r.key !== key || r.locked) return r
        return { ...r, visible }
      }),
    )
    setDirty(true)
  }

  const onSave = async () => {
    setSaving(true)
    try {
      const result = await saveKolomLaporanPrefs(reportKey, prefsFromResolved(rows))
      setRows(resolveReportColumns(reportKey, result.prefs.columns))
      setDirty(false)
      message.success(result.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan pengaturan kolom')
    } finally {
      setSaving(false)
    }
  }

  const onReset = () => {
    modal.confirm({
      title: 'Reset ke default?',
      content: `Pengaturan kolom untuk ${LAPORAN_REPORT_LABELS[reportKey]} akan dikembalikan ke default. Perubahan tersimpan akan dihapus.`,
      okText: 'Reset',
      cancelText: 'Batal',
      okButtonProps: { danger: true },
      onOk: async () => {
        setSaving(true)
        try {
          const result = await resetKolomLaporanPrefs(reportKey)
          setRows(resolveReportColumns(reportKey, null))
          setDirty(false)
          message.success(result.message)
        } catch (err) {
          message.error(
            err instanceof Error ? err.message : 'Gagal mereset pengaturan kolom',
          )
          throw err
        } finally {
          setSaving(false)
        }
      },
    })
  }

  const tableRows: EditorRow[] = useMemo(
    () => rows.map((r, index) => ({ ...r, index })),
    [rows],
  )

  const columns: ColumnsType<EditorRow> = [
    {
      title: 'Urutan',
      key: 'move',
      width: 100,
      render: (_, row) => {
        const canMove =
          !row.locked &&
          row.positionHint === 'normal' &&
          !catalogEmpty
        return (
          <Space size={4}>
            <Button
              type="text"
              size="small"
              icon={<ArrowUpOutlined />}
              disabled={!canMove || row.index === 0 || rows[row.index - 1]?.locked}
              onClick={() => moveRow(row.index, -1)}
              aria-label="Naikkan urutan"
            />
            <Button
              type="text"
              size="small"
              icon={<ArrowDownOutlined />}
              disabled={
                !canMove ||
                row.index === rows.length - 1 ||
                rows[row.index + 1]?.locked
              }
              onClick={() => moveRow(row.index, 1)}
              aria-label="Turunkan urutan"
            />
          </Space>
        )
      },
    },
    {
      title: 'Kolom',
      dataIndex: 'label',
      key: 'label',
      render: (label: string, row) => (
        <Space>
          <Text>{label}</Text>
          {row.locked ? <Text type="secondary">(tetap)</Text> : null}
        </Space>
      ),
    },
    {
      title: 'Tampil',
      key: 'visible',
      width: 120,
      render: (_, row) => (
        <Switch
          checked={row.visible}
          disabled={row.locked || catalogEmpty}
          onChange={(checked) => setVisible(row.key, checked)}
          checkedChildren="Ya"
          unCheckedChildren="Tidak"
        />
      ),
    },
  ]

  const reportOptions = LAPORAN_REPORT_KEYS.map((key) => ({
    value: key,
    label: LAPORAN_REPORT_LABELS[key],
  }))

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Setting', to: '/setting' },
        { label: 'Kolom Laporan' },
      ]}
      title="Kolom Laporan"
      description="Atur kolom yang tampil dan urutannya pada daftar laporan (berlaku untuk seluruh perusahaan)."
      icon={<ColumnHeightOutlined />}
      actions={
        <Space wrap>
          <Button
            icon={<ReloadOutlined />}
            onClick={onReset}
            disabled={loading || saving}
          >
            Reset ke default
          </Button>
          <Button
            type="primary"
            icon={<SaveOutlined />}
            onClick={() => void onSave()}
            loading={saving}
            disabled={loading || (!dirty && !catalogEmpty)}
          >
            Simpan
          </Button>
        </Space>
      }
    >
      <Card size="small">
        <Space direction="vertical" size="middle" style={{ width: '100%' }}>
          <div>
            <Text strong style={{ display: 'block', marginBottom: 8 }}>
              Pilih laporan
            </Text>
            <Select
              style={{ minWidth: 280, maxWidth: '100%' }}
              value={reportKey}
              options={reportOptions}
              onChange={(value: LaporanReportKey) => {
                if (dirty) {
                  modal.confirm({
                    title: 'Buang perubahan?',
                    content: 'Ada perubahan yang belum disimpan. Lanjutkan pindah laporan?',
                    okText: 'Buang & lanjut',
                    cancelText: 'Batal',
                    onOk: () => setReportKey(value),
                  })
                  return
                }
                setReportKey(value)
              }}
              disabled={loading || saving}
            />
          </div>

          {catalogEmpty && !loading ? (
            <Alert
              type="info"
              showIcon
              message="Katalog kolom belum di-wire"
              description={`Katalog kolom untuk ${LAPORAN_REPORT_LABELS[reportKey]} belum tersedia. Fitur ini akan diaktifkan pada fase berikutnya.`}
            />
          ) : null}

          <Table<EditorRow>
            rowKey="key"
            size="middle"
            loading={loading}
            pagination={false}
            columns={columns}
            dataSource={tableRows}
            locale={{ emptyText: 'Belum ada kolom untuk laporan ini.' }}
          />
        </Space>
      </Card>
    </SettingPageLayout>
  )
}
