import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import {
  Alert,
  App,
  Button,
  DatePicker,
  Dropdown,
  Form,
  InputNumber,
  Select,
  Space,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { MenuProps } from 'antd'
import dayjs, { type Dayjs } from 'dayjs'
import { listJto, type JtoAsOfMode, type JtoListItem } from '../api/collection'
import { CabangFilterSelect } from '../components/CabangFilterSelect'
import { useCabangFilter } from '../hooks/useCabangFilter'
import { useLaporanColumnPrefs } from '../hooks/useLaporanColumnPrefs'
import type { ResolvedReportColumn } from '../reportColumns'
import {
  exportLaporanAngsuranJtoExcel,
  exportLaporanAngsuranJtoPdf,
} from '../utils/laporanAngsuranExport'
import journalDenseStyles from '../components/table/journalDenseTable.module.css'
import { formatRp } from '../utils/formatMoney'

const { Title, Paragraph, Text } = Typography
const { RangePicker } = DatePicker

const COLUMN_WIDTHS: Record<string, number> = {
  cabang: 72,
  no: 52,
  nomorRekeningKredit: 140,
  nomorKontrak: 140,
  debtorNama: 200,
  noAngsuran: 90,
  tglJatuhTempo: 110,
  hariTunggak: 110,
  sisaPokok: 150,
  sisaBunga: 150,
  denda: 150,
  totalTgk: 150,
  kolSaatIni: 70,
  kolCif: 80,
}

type FilterValues = {
  asOf?: Dayjs | null
  tglRange?: [Dayjs, Dayjs] | null
  minHariTunggak?: number | null
  kol?: number | null
  kolCif?: number | null
}

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '-'
  const [y, m, d] = iso.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

function modeAlert(
  mode: JtoAsOfMode | null,
  tanggalSistem: string | null,
  asOf: string | null,
  rowCount: number,
  loading: boolean,
  blockMessage: string | null,
): { type: 'info' | 'warning' | 'error'; message: string } {
  if (blockMessage) {
    return { type: 'error', message: blockMessage }
  }
  if (loading && !mode) {
    return { type: 'info', message: 'Memuat…' }
  }
  const t = formatDateId(asOf)
  const s = formatDateId(tanggalSistem)
  if (mode === 'PROJECTION') {
    return {
      type: 'warning',
      message: `Proyeksi — asumsi tidak ada pembayaran hingga tanggal ${t} — ${rowCount} baris`,
    }
  }
  if (mode === 'SNAPSHOT') {
    return {
      type: 'info',
      message: `Posisi historis EOD per tanggal ${t} — ${rowCount} baris (tanggal sistem: ${s})`,
    }
  }
  return {
    type: 'info',
    message: `Tanggal laporan: ${t} (live) — tanggal sistem: ${s} — ${rowCount} baris`,
  }
}

function buildJtoColumnMap(): Record<string, ColumnsType<JtoListItem>[number]> {
  return {
    cabang: {
      title: 'Cabang',
      key: 'cabang',
      dataIndex: 'kodeCabang',
      width: COLUMN_WIDTHS.cabang,
      render: (v: string | null | undefined) => v?.trim() || '-',
    },
    no: {
      title: 'No',
      key: 'no',
      width: COLUMN_WIDTHS.no,
      align: 'center',
      render: (_v, _r, index) => index + 1,
    },
    nomorRekeningKredit: {
      title: 'No. Rekening',
      dataIndex: 'nomorRekeningKredit',
      key: 'nomorRekeningKredit',
      width: COLUMN_WIDTHS.nomorRekeningKredit,
      render: (v: string | null) => v || '-',
    },
    nomorKontrak: {
      title: 'No. Kontrak',
      dataIndex: 'nomorKontrak',
      key: 'nomorKontrak',
      width: COLUMN_WIDTHS.nomorKontrak,
      render: (v: string | null) => v || '-',
    },
    debtorNama: {
      title: 'Nama Debitur',
      dataIndex: 'debtorNama',
      key: 'debtorNama',
      ellipsis: true,
      width: COLUMN_WIDTHS.debtorNama,
    },
    noAngsuran: {
      title: 'No. Angs.',
      dataIndex: 'noAngsuran',
      key: 'noAngsuran',
      width: COLUMN_WIDTHS.noAngsuran,
      align: 'right',
    },
    tglJatuhTempo: {
      title: 'Tgl JTO',
      dataIndex: 'tglJatuhTempo',
      key: 'tglJatuhTempo',
      width: COLUMN_WIDTHS.tglJatuhTempo,
      render: (v: string) => formatDateId(v),
    },
    hariTunggak: {
      title: 'Hari Tunggak',
      dataIndex: 'hariTunggak',
      key: 'hariTunggak',
      width: COLUMN_WIDTHS.hariTunggak,
      align: 'right',
    },
    sisaPokok: {
      title: 'Tgk Pokok',
      dataIndex: 'sisaPokok',
      key: 'sisaPokok',
      width: COLUMN_WIDTHS.sisaPokok,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    sisaBunga: {
      title: 'Tgk Bunga',
      dataIndex: 'sisaBunga',
      key: 'sisaBunga',
      width: COLUMN_WIDTHS.sisaBunga,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    denda: {
      title: 'Denda',
      dataIndex: 'denda',
      key: 'denda',
      width: COLUMN_WIDTHS.denda,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    totalTgk: {
      title: 'Total Tgk',
      key: 'totalTgk',
      width: COLUMN_WIDTHS.totalTgk,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (_: unknown, r: JtoListItem) =>
        formatRp(r.sisaPokok + r.sisaBunga + r.denda),
    },
    kolSaatIni: {
      title: 'KOL',
      dataIndex: 'kolSaatIni',
      key: 'kolSaatIni',
      width: COLUMN_WIDTHS.kolSaatIni,
      align: 'center',
      render: (v: number | null) => (v == null ? '-' : v),
    },
    kolCif: {
      title: 'KOL CIF',
      dataIndex: 'kolCif',
      key: 'kolCif',
      width: COLUMN_WIDTHS.kolCif,
      align: 'center',
      render: (v: number | null) => (v == null ? '-' : v),
    },
  }
}

function columnsFromPrefs(
  defs: ResolvedReportColumn[],
  showKolomCabang: boolean,
): ColumnsType<JtoListItem> {
  const map = buildJtoColumnMap()
  const fromPrefs = defs
    .map((d) => {
      const col = map[d.key]
      if (!col) return null
      return { ...col, title: d.label }
    })
    .filter(Boolean) as ColumnsType<JtoListItem>
  if (showKolomCabang && map.cabang) {
    return [map.cabang, ...fromPrefs]
  }
  return fromPrefs
}

export type CollectionEmbeddedCabangProps = {
  embedded?: boolean
  cabang?: string | null
  showKolomCabang?: boolean
  scopeEmpty?: boolean
}

export function CollectionJtoPage({
  embedded = false,
  cabang: cabangProp,
  showKolomCabang: showColProp,
  scopeEmpty: scopeEmptyProp,
}: CollectionEmbeddedCabangProps) {
  const { message } = App.useApp()
  const ownCabang = useCabangFilter({ syncUrl: !embedded })
  const cabang = embedded ? cabangProp : ownCabang.cabang
  const showKolomCabang = embedded ? !!showColProp : ownCabang.showKolomCabang
  const scopeEmpty = embedded ? !!scopeEmptyProp : ownCabang.empty
  const initialLoadDone = useRef(false)
  const {
    tableColumns: prefCols,
    reload: reloadPrefs,
    resolveExport,
  } = useLaporanColumnPrefs('ANGSURAN')
  const [rows, setRows] = useState<JtoListItem[]>([])
  const [tanggalSistem, setTanggalSistem] = useState<string | null>(null)
  const [asOfLoaded, setAsOfLoaded] = useState<string | null>(null)
  const [mode, setMode] = useState<JtoAsOfMode | null>(null)
  const [blockMessage, setBlockMessage] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const [form] = Form.useForm<FilterValues>()

  const load = useCallback(
    async (values?: FilterValues, activeCabang?: string | null) => {
      if (scopeEmpty) {
        setRows([])
        return
      }
      const branch = activeCabang ?? cabang
      if (!branch) return
      setLoading(true)
      setBlockMessage(null)
      try {
        const v = values ?? form.getFieldsValue()
        const range = v.tglRange
        const asOfDay = v.asOf
        const data = await listJto({
          asOf: asOfDay?.isValid() ? asOfDay.format('YYYY-MM-DD') : undefined,
          tglFrom: range?.[0]?.format('YYYY-MM-DD'),
          tglTo: range?.[1]?.format('YYYY-MM-DD'),
          minHariTunggak:
            v.minHariTunggak != null && !Number.isNaN(v.minHariTunggak)
              ? v.minHariTunggak
              : undefined,
          kol: v.kol != null && !Number.isNaN(v.kol) ? v.kol : undefined,
          kolCif: v.kolCif != null && !Number.isNaN(v.kolCif) ? v.kolCif : undefined,
          cabang: branch,
        })
      setTanggalSistem(data.tanggalSistem)
      setAsOfLoaded(data.asOf)
      setMode(data.mode)
      setRows(data.items)
      // Sinkronkan picker ke asOf yang dipakai server (default = tanggal sistem).
      if (!asOfDay?.isValid()) {
        form.setFieldsValue({ asOf: dayjs(data.asOf) })
      }
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Gagal memuat list JTO'
      setRows([])
      setMode(null)
      setAsOfLoaded(null)
      setBlockMessage(msg)
      message.error(msg)
      } finally {
        setLoading(false)
      }
    },
    [cabang, form, message, scopeEmpty],
  )

  useEffect(() => {
    if (embedded) {
      if (scopeEmpty || !cabang) {
        setRows([])
        return
      }
      if (!initialLoadDone.current) {
        initialLoadDone.current = true
        void load(undefined, cabang)
      }
      return
    }
    if (ownCabang.loading) return
    if (!initialLoadDone.current) {
      initialLoadDone.current = true
      if (!ownCabang.empty && ownCabang.cabang) {
        void load(undefined, ownCabang.cabang)
      }
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [embedded, ownCabang.loading, scopeEmpty, cabang])

  useEffect(() => {
    if (!initialLoadDone.current) return
    if (embedded) {
      if (scopeEmpty || !cabang) {
        setRows([])
        return
      }
      void load(undefined, cabang)
      return
    }
    if (ownCabang.loading || ownCabang.empty || !ownCabang.cabang) return
    void load(undefined, ownCabang.cabang)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [embedded, cabang, scopeEmpty, ownCabang.cabang, ownCabang.empty, ownCabang.loading])

  const alert = modeAlert(mode, tanggalSistem, asOfLoaded, rows.length, loading, blockMessage)
  const tableBlocked = !!blockMessage

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Ekspor Excel',
      onClick: async () => {
        if (tableBlocked || !mode || !asOfLoaded || !tanggalSistem) {
          message.warning('Tidak ada data laporan untuk diekspor')
          return
        }
        if (!rows.length) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        try {
          const latest = await reloadPrefs()
          await exportLaporanAngsuranJtoExcel(
            rows,
            {
              tanggalSistem,
              asOf: asOfLoaded,
              mode,
              cabang: cabang ?? '001',
              tab: 'jto',
            },
            resolveExport(latest),
          )
          message.success('Excel JTO berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal ekspor Excel')
        }
      },
    },
    {
      key: 'pdf',
      label: 'Ekspor PDF',
      onClick: async () => {
        if (tableBlocked || !mode || !asOfLoaded || !tanggalSistem) {
          message.warning('Tidak ada data laporan untuk diekspor')
          return
        }
        if (!rows.length) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        try {
          const latest = await reloadPrefs()
          await exportLaporanAngsuranJtoPdf(
            rows,
            {
              tanggalSistem,
              asOf: asOfLoaded,
              mode,
              cabang: cabang ?? '001',
              tab: 'jto',
            },
            resolveExport(latest),
          )
          message.success('PDF JTO berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal ekspor PDF')
        }
      },
    },
  ]

  const columns: ColumnsType<JtoListItem> = useMemo(
    () => columnsFromPrefs(prefCols, showKolomCabang),
    [prefCols, showKolomCabang],
  )

  const scrollX = useMemo(
    () =>
      Math.max(
        800,
        prefCols.reduce((sum, c) => sum + (COLUMN_WIDTHS[c.key] ?? 140), 0) +
          (showKolomCabang ? COLUMN_WIDTHS.cabang : 0),
      ),
    [prefCols, showKolomCabang],
  )

  return (
    <div>
      {!embedded ? (
        <>
          <Title level={3} style={{ marginTop: 0 }}>
            Collection — JTO
          </Title>
          <Paragraph type="secondary">
            Section 5.1.1: pantau angsuran jatuh tempo. Pilih{' '}
            <Text strong>Tanggal laporan</Text> untuk posisi live, historis EOD, atau proyeksi.
            Default: kontrak <Text strong>ACTIVE</Text>, status bukan <Text code>PAID</Text>.
          </Paragraph>
        </>
      ) : (
        <Paragraph type="secondary" style={{ marginTop: 0 }}>
          Angsuran jatuh tempo per tanggal laporan. Default: kontrak <Text strong>ACTIVE</Text>,
          belum <Text code>PAID</Text>.
        </Paragraph>
      )}

      <Alert type={alert.type} showIcon style={{ marginBottom: 16 }} message={alert.message} />

      {!embedded && scopeEmpty ? (
        <Alert type="warning" showIcon style={{ marginBottom: 16 }} message={ownCabang.emptyMessage} />
      ) : null}

      <Form
        form={form}
        layout="inline"
        style={{ marginBottom: 16, rowGap: 8 }}
        onFinish={(v) => void load(v, cabang)}
        hidden={scopeEmpty}
      >
        {!embedded ? (
          <Form.Item label="Cabang">
            <CabangFilterSelect
              value={ownCabang.cabang}
              options={ownCabang.options}
              loading={ownCabang.loading}
              onChange={(kode) => ownCabang.setCabang(kode)}
            />
          </Form.Item>
        ) : null}
        <Form.Item name="asOf" label="Tanggal laporan">
          <DatePicker format="DD/MM/YYYY" allowClear={false} />
        </Form.Item>
        <Form.Item name="tglRange" label="Rentang JTO">
          <RangePicker format="DD/MM/YYYY" allowEmpty={[true, true]} />
        </Form.Item>
        <Form.Item name="minHariTunggak" label="Min. hari tunggak">
          <InputNumber min={0} style={{ width: 100 }} placeholder="0" />
        </Form.Item>
        <Form.Item name="kol" label="KOL">
          <Select
            allowClear
            style={{ width: 90 }}
            placeholder="Semua"
            options={[1, 2, 3, 4, 5].map((k) => ({ value: k, label: String(k) }))}
          />
        </Form.Item>
        <Form.Item name="kolCif" label="KOL CIF">
          <Select
            allowClear
            style={{ width: 90 }}
            placeholder="Semua"
            options={[1, 2, 3, 4, 5].map((k) => ({ value: k, label: String(k) }))}
          />
        </Form.Item>
        <Form.Item>
          <Space>
            <Button type="primary" htmlType="submit" loading={loading}>
              Terapkan filter
            </Button>
            <Button
              onClick={() => {
                if (!embedded) ownCabang.resetCabang()
                const resetAsOf = tanggalSistem ? dayjs(tanggalSistem) : undefined
                form.resetFields()
                if (resetAsOf) {
                  form.setFieldsValue({ asOf: resetAsOf })
                  void load({ asOf: resetAsOf }, cabang)
                } else {
                  void load({}, cabang)
                }
              }}
              disabled={loading}
            >
              Reset
            </Button>
            <Dropdown menu={{ items: exportMenu }} placement="bottomLeft">
              <Button disabled={loading || tableBlocked || !mode}>Ekspor</Button>
            </Dropdown>
          </Space>
        </Form.Item>
      </Form>

      {!tableBlocked ? (
        <Table
          rowKey="scheduleId"
          loading={loading}
          columns={columns}
          dataSource={rows}
          size="small"
          scroll={{ x: scrollX }}
          pagination={{
            showSizeChanger: true,
            showTotal: (total, range) => `${range[0]}–${range[1]} dari ${total} data`,
            defaultPageSize: 20,
            pageSizeOptions: ['10', '20', '50', '100'],
          }}
        />
      ) : null}
    </div>
  )
}
