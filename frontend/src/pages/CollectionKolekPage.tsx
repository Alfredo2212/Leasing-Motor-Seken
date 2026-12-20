import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import {
  Alert,
  App,
  Button,
  Card,
  Col,
  DatePicker,
  Dropdown,
  Form,
  InputNumber,
  Row,
  Select,
  Space,
  Statistic,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { MenuProps } from 'antd'
import dayjs, { type Dayjs } from 'dayjs'
import {
  listKolek,
  type KolekAsOfMode,
  type KolekListItem,
  type KolekNplSummary,
} from '../api/collection'
import { CabangFilterSelect } from '../components/CabangFilterSelect'
import { useCabangFilter } from '../hooks/useCabangFilter'
import type { CollectionEmbeddedCabangProps } from './CollectionJtoPage'
import {
  exportLaporanAngsuranKolekExcel,
  exportLaporanAngsuranKolekPdf,
} from '../utils/laporanAngsuranExport'
import journalDenseStyles from '../components/table/journalDenseTable.module.css'
import { formatRp } from '../utils/formatMoney'

const { Title, Paragraph, Text } = Typography

type FilterValues = {
  asOf?: Dayjs | null
  kol?: number | null
  kolCif?: number | null
  minHariTunggak?: number | null
}

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '-'
  const [y, m, d] = iso.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

function mapNum(
  map: KolekNplSummary['bakiPerKol'] | KolekNplSummary['countPerKol'] | null | undefined,
  key: number,
): number {
  if (!map) return 0
  const raw =
    (map as Record<string | number, number>)[key] ??
    (map as Record<string, number>)[String(key)]
  const n = Number(raw)
  return Number.isFinite(n) ? n : 0
}

function formatNplPct(ratio: number | null | undefined) {
  if (ratio == null || Number.isNaN(Number(ratio))) return '-'
  return `${(Number(ratio) * 100).toLocaleString('id-ID', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}%`
}

function modeAlert(
  mode: KolekAsOfMode | null,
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
      message: `Proyeksi — asumsi tidak ada pembayaran hingga tanggal ${t} — ${rowCount} kontrak`,
    }
  }
  if (mode === 'SNAPSHOT') {
    return {
      type: 'info',
      message: `Posisi historis EOD per tanggal ${t} — ${rowCount} kontrak (tanggal sistem: ${s})`,
    }
  }
  return {
    type: 'info',
    message: `Tanggal laporan: ${t} (live) — tanggal sistem: ${s} — ${rowCount} kontrak`,
  }
}

export function CollectionKolekPage({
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
  const [rows, setRows] = useState<KolekListItem[]>([])
  const [npl, setNpl] = useState<KolekNplSummary | null>(null)
  const [tanggalSistem, setTanggalSistem] = useState<string | null>(null)
  const [asOfLoaded, setAsOfLoaded] = useState<string | null>(null)
  const [mode, setMode] = useState<KolekAsOfMode | null>(null)
  const [blockMessage, setBlockMessage] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const [form] = Form.useForm<FilterValues>()

  const load = useCallback(
    async (values?: FilterValues, activeCabang?: string | null) => {
      if (scopeEmpty) {
        setRows([])
        setNpl(null)
        return
      }
      const branch = activeCabang ?? cabang
      if (!branch) return
      setLoading(true)
      setBlockMessage(null)
      try {
        const v = values ?? form.getFieldsValue()
        const asOfDay = v.asOf
        const data = await listKolek({
          asOf: asOfDay?.isValid() ? asOfDay.format('YYYY-MM-DD') : undefined,
          kol: v.kol != null && !Number.isNaN(v.kol) ? v.kol : undefined,
          kolCif: v.kolCif != null && !Number.isNaN(v.kolCif) ? v.kolCif : undefined,
          minHariTunggak:
            v.minHariTunggak != null && !Number.isNaN(v.minHariTunggak)
              ? v.minHariTunggak
              : undefined,
          cabang: branch,
        })
      setTanggalSistem(data.tanggalSistem)
      setAsOfLoaded(data.asOf)
      setMode(data.mode)
      setRows(data.items)
      setNpl(data.npl)
      if (!asOfDay?.isValid()) {
        form.setFieldsValue({ asOf: dayjs(data.asOf) })
      }
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Gagal memuat list Kolek'
      setRows([])
      setNpl(null)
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
        setNpl(null)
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
        setNpl(null)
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
        try {
          await exportLaporanAngsuranKolekExcel(
            rows,
            {
              tanggalSistem,
              asOf: asOfLoaded,
              mode,
              cabang: cabang ?? '001',
              tab: 'kolek',
            },
            npl,
          )
          message.success('Excel Kolek berhasil diunduh')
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
        try {
          await exportLaporanAngsuranKolekPdf(
            rows,
            {
              tanggalSistem,
              asOf: asOfLoaded,
              mode,
              cabang: cabang ?? '001',
              tab: 'kolek',
            },
            npl,
          )
          message.success('PDF Kolek berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal ekspor PDF')
        }
      },
    },
  ]

  const columns: ColumnsType<KolekListItem> = useMemo(() => {
    const base: ColumnsType<KolekListItem> = [
    {
      title: 'No. Rekening',
      dataIndex: 'nomorRekeningKredit',
      width: 140,
      render: (v: string | null) => v || '-',
    },
    {
      title: 'No. Kontrak',
      dataIndex: 'nomorKontrak',
      width: 140,
      render: (v: string | null) => v || '-',
    },
    {
      title: 'Nama Debitur',
      dataIndex: 'debtorNama',
      ellipsis: true,
    },
    {
      title: 'KOL',
      dataIndex: 'kolSaatIni',
      width: 70,
      align: 'center',
      render: (v: number | null) => (v == null ? '-' : v),
    },
    {
      title: 'KOL CIF',
      dataIndex: 'kolCif',
      width: 80,
      align: 'center',
      render: (v: number | null) => (v == null ? '-' : v),
    },
    {
      title: 'Hari Tunggak (max)',
      dataIndex: 'maxHariTunggak',
      width: 140,
      align: 'right',
    },
    {
      title: 'Tgk Pokok',
      dataIndex: 'sisaPokok',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Tgk Bunga',
      dataIndex: 'sisaBunga',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Denda',
      dataIndex: 'denda',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Total Tgk',
      key: 'totalTgk',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (_: unknown, r: KolekListItem) =>
        formatRp(r.sisaPokok + r.sisaBunga + r.denda),
    },
    {
      title: 'Saldo Berjalan',
      dataIndex: 'saldoBerjalan',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
  ]
    if (showKolomCabang) {
      return [
        {
          title: 'Cabang',
          dataIndex: 'kodeCabang',
          width: 72,
          render: (v: string | null | undefined) => v?.trim() || '-',
        },
        ...base,
      ]
    }
    return base
  }, [showKolomCabang])

  const scrollX = showKolomCabang ? 1392 : 1320

  return (
    <div>
      {!embedded ? (
        <>
          <Title level={3} style={{ marginTop: 0 }}>
            Collection — Kolek
          </Title>
          <Paragraph type="secondary">
            Section 5.1.2: tampilan <Text strong>per kontrak</Text> (blueprint §5.9). Pilih{' '}
            <Text strong>Tanggal laporan</Text> untuk posisi live, historis EOD, atau proyeksi.
            Default: kontrak <Text strong>ACTIVE</Text>.
          </Paragraph>
        </>
      ) : (
        <Paragraph type="secondary" style={{ marginTop: 0 }}>
          Tampilan <Text strong>per kontrak</Text> per tanggal laporan. Default: kontrak{' '}
          <Text strong>ACTIVE</Text>.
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
        <Form.Item name="minHariTunggak" label="Min. hari tunggak">
          <InputNumber min={0} style={{ width: 100 }} placeholder="0" />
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
          rowKey="loanContractId"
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

      {!tableBlocked && npl ? (
        <Card
          size="small"
          title="Ringkasan NPL (group by KOL CIF)"
          style={{ marginTop: 16 }}
          extra={
            <Text type="secondary">
              Denominator: kontrak ACTIVE dengan baki debet &gt; 0
            </Text>
          }
        >
          <Row gutter={[16, 16]}>
            {[1, 2, 3, 4, 5].map((k) => (
              <Col xs={24} sm={12} md={8} lg={4} key={k}>
                <Statistic
                  title={`Baki KOL CIF ${k}`}
                  value={mapNum(npl.bakiPerKol, k)}
                  formatter={(v) => formatRp(Number(v))}
                  suffix={
                    <Text type="secondary" style={{ fontSize: 12 }}>
                      ({mapNum(npl.countPerKol, k)} kontrak)
                    </Text>
                  }
                />
              </Col>
            ))}
            <Col xs={24} sm={12} md={8} lg={4}>
              <Statistic
                title="Total portfolio"
                value={npl.totalBaki}
                formatter={(v) => formatRp(Number(v))}
              />
            </Col>
          </Row>
          <Row gutter={[16, 16]} style={{ marginTop: 16 }}>
            <Col xs={24} sm={12} md={8}>
              <Statistic
                title="Baki NPL (KOL CIF 3–5)"
                value={npl.bakiNpl}
                formatter={(v) => formatRp(Number(v))}
              />
            </Col>
            <Col xs={24} sm={12} md={8}>
              <Statistic title="Rasio NPL" value={formatNplPct(npl.nplRatio)} />
            </Col>
          </Row>
        </Card>
      ) : null}
    </div>
  )
}
