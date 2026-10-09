import { useEffect, useMemo, useState } from 'react'
import {
  App,
  Button,
  DatePicker,
  Dropdown,
  Select,
  Space,
  Table,
  Tag,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { MenuProps } from 'antd'
import dayjs, { type Dayjs } from 'dayjs'
import {
  getBukuBesar,
  getTanggalSistem,
  listGl,
  type BukuBesarItem,
  type BukuBesarResponse,
  type GlRow,
} from '../api/pembukuan'
import { renderClampedText } from '../components/table/ClampedText'
import journalDenseStyles from '../components/table/journalDenseTable.module.css'
import {
  exportLaporanBukuBesarExcel,
  exportLaporanBukuBesarPdf,
} from '../utils/laporanBukuBesarExport'
import { formatRp } from '../utils/formatMoney'

const { Title, Paragraph, Text } = Typography
const { RangePicker } = DatePicker

type TableRow = BukuBesarItem & { key: string }

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '—'
  const d = dayjs(iso)
  return d.isValid() ? d.format('DD/MM/YYYY') : '—'
}

/** HH:MM:SS:cs (centisecond 2 digit), Asia/Jakarta — selaras Jurnal/Mutasi. */
function formatWaktuMutasi(iso: string | null | undefined) {
  if (!iso) return '—'
  const dt = new Date(iso)
  if (Number.isNaN(dt.getTime())) return '—'
  const parts = new Intl.DateTimeFormat('en-GB', {
    timeZone: 'Asia/Jakarta',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hourCycle: 'h23',
  }).formatToParts(dt)
  const get = (type: Intl.DateTimeFormatPartTypes) =>
    parts.find((p) => p.type === type)?.value ?? '00'
  const cs = String(Math.floor(dt.getMilliseconds() / 10)).padStart(2, '0')
  return `${get('hour')}:${get('minute')}:${get('second')}:${cs}`
}

function natureHint(rootLabel: string | null | undefined): string {
  const root = (rootLabel ?? '').toUpperCase()
  if (root === 'ASET' || root === 'BEBAN') return 'Saldo = Debet − Kredit'
  if (root === 'KEWAJIBAN' || root === 'EKUITAS' || root === 'PENDAPATAN') {
    return 'Saldo = Kredit − Debet'
  }
  return 'Saldo mengikuti sifat akun'
}

function toTableRows(data: BukuBesarResponse | null): TableRow[] {
  if (!data?.items?.length) return []
  return data.items.map((item, index) => ({
    ...item,
    key:
      item.jenisBaris === 'SALDO_AWAL'
        ? 'saldo-awal'
        : `mutasi-${item.journalLineId ?? index}`,
  }))
}

export function GlPage() {
  const { message } = App.useApp()
  const [leafOptions, setLeafOptions] = useState<GlRow[]>([])
  const [coaId, setCoaId] = useState<number | null>(null)
  const [range, setRange] = useState<[Dayjs, Dayjs] | null>(null)
  const [tanggalSistem, setTanggalSistem] = useState<string | null>(null)
  const [data, setData] = useState<BukuBesarResponse | null>(null)
  const [loadingLeaves, setLoadingLeaves] = useState(false)
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    void (async () => {
      setLoadingLeaves(true)
      try {
        const [leaves, st] = await Promise.all([listGl(), getTanggalSistem()])
        setLeafOptions(leaves)
        setTanggalSistem(st.tanggalSistem)
        const d = dayjs(st.tanggalSistem)
        setRange([d, d])
      } catch (err) {
        message.error(
          err instanceof Error ? err.message : 'Gagal memuat data awal Buku Besar',
        )
      } finally {
        setLoadingLeaves(false)
      }
    })()
  }, [message])

  const load = async () => {
    if (coaId == null) {
      message.warning('Pilih akun COA leaf terlebih dahulu.')
      return
    }
    let fromTo = range
    if (!fromTo?.[0] || !fromTo?.[1]) {
      try {
        const st = await getTanggalSistem()
        const d = dayjs(st.tanggalSistem)
        fromTo = [d, d]
        setRange(fromTo)
        setTanggalSistem(st.tanggalSistem)
      } catch (err) {
        message.error(
          err instanceof Error ? err.message : 'Gagal memuat tanggal sistem',
        )
        return
      }
    }
    const from = fromTo[0].format('YYYY-MM-DD')
    const to = fromTo[1].format('YYYY-MM-DD')
    if (from > to) {
      message.error('Tanggal dari tidak boleh setelah tanggal sampai.')
      return
    }

    setLoading(true)
    try {
      const res = await getBukuBesar(coaId, from, to)
      setData(res)
      setTanggalSistem(res.tanggalSistem)
    } catch (err) {
      setData(null)
      message.error(err instanceof Error ? err.message : 'Gagal memuat Buku Besar')
    } finally {
      setLoading(false)
    }
  }

  const rows = useMemo(() => toTableRows(data), [data])

  const selectOptions = useMemo(
    () =>
      leafOptions.map((r) => ({
        value: r.coaId,
        label: `${r.kode} — ${r.nama}`,
        kode: r.kode,
        nama: r.nama,
        rootLabel: r.rootLabel,
      })),
    [leafOptions],
  )

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      disabled: !data,
      onClick: async () => {
        if (!data) {
          message.warning('Muat Buku Besar terlebih dahulu sebelum mengekspor.')
          return
        }
        try {
          await exportLaporanBukuBesarExcel(data)
          message.success('Excel Buku Besar berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export Excel')
        }
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      disabled: !data,
      onClick: async () => {
        if (!data) {
          message.warning('Muat Buku Besar terlebih dahulu sebelum mengekspor.')
          return
        }
        try {
          await exportLaporanBukuBesarPdf(data)
          message.success('PDF Buku Besar berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export PDF')
        }
      },
    },
  ]

  const columns: ColumnsType<TableRow> = useMemo(
    () => [
      {
        title: 'Tanggal',
        dataIndex: 'tanggal',
        width: 96,
        render: (v: string | null, r) =>
          r.jenisBaris === 'SALDO_AWAL' ? '—' : formatDateId(v),
      },
      {
        title: 'Waktu',
        dataIndex: 'createdAt',
        width: 118,
        className: journalDenseStyles.amountCell,
        onCell: () => ({ className: journalDenseStyles.amountCell }),
        render: (v: string | null, r) =>
          r.jenisBaris === 'SALDO_AWAL' ? '—' : formatWaktuMutasi(v),
      },
      {
        title: 'No. Transaksi',
        dataIndex: 'noBukti',
        width: 170,
        ellipsis: { showTitle: false },
        render: (v: string | null, r) =>
          r.jenisBaris === 'SALDO_AWAL' ? '—' : renderClampedText(v?.trim() || '—'),
      },
      {
        title: 'User',
        dataIndex: 'createdByUsername',
        width: 110,
        ellipsis: { showTitle: false },
        render: (v: string | null, r) =>
          r.jenisBaris === 'SALDO_AWAL' ? '—' : renderClampedText(v?.trim() || 'SISTEM'),
      },
      {
        title: 'Otor',
        dataIndex: 'authorizedByUsername',
        width: 110,
        ellipsis: { showTitle: false },
        render: (v: string | null, r) =>
          r.jenisBaris === 'SALDO_AWAL' ? '—' : renderClampedText(v?.trim() || '-'),
      },
      {
        title: 'Keterangan Sistem',
        dataIndex: 'keteranganSistem',
        width: 240,
        ellipsis: { showTitle: false },
        render: (v: string | null, r) =>
          renderClampedText(
            r.jenisBaris === 'SALDO_AWAL' ? 'Saldo Awal' : v?.trim() || '—',
          ),
      },
      {
        title: 'Keterangan User',
        dataIndex: 'keteranganUser',
        width: 220,
        ellipsis: { showTitle: false },
        render: (v: string | null, r) =>
          r.jenisBaris === 'SALDO_AWAL' ? '—' : renderClampedText(v),
      },
      {
        title: 'Debet',
        dataIndex: 'debet',
        width: 150,
        align: 'right',
        className: journalDenseStyles.headerDebet,
        onHeaderCell: () => ({ className: journalDenseStyles.headerDebet }),
        onCell: () => ({ className: journalDenseStyles.amountCell }),
        render: (v: number | null, r) => {
          if (r.jenisBaris === 'SALDO_AWAL' || v == null) return '—'
          return (
            <span className={`${journalDenseStyles.amountCell} ${journalDenseStyles.debetAmount}`}>
              {formatRp(v)}
            </span>
          )
        },
      },
      {
        title: 'Kredit',
        dataIndex: 'kredit',
        width: 150,
        align: 'right',
        className: journalDenseStyles.headerKredit,
        onHeaderCell: () => ({ className: journalDenseStyles.headerKredit }),
        onCell: () => ({ className: journalDenseStyles.amountCell }),
        render: (v: number | null, r) => {
          if (r.jenisBaris === 'SALDO_AWAL' || v == null) return '—'
          return (
            <span
              className={`${journalDenseStyles.amountCell} ${journalDenseStyles.kreditAmount}`}
            >
              {formatRp(v)}
            </span>
          )
        },
      },
      {
        title: 'Saldo',
        dataIndex: 'saldoRunning',
        width: 160,
        align: 'right',
        onCell: () => ({ className: journalDenseStyles.amountCell }),
        render: (v: number) => (
          <span className={journalDenseStyles.amountCell}>{formatRp(v)}</span>
        ),
      },
    ],
    [],
  )

  return (
    <div>
      <div
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'flex-start',
          gap: 16,
          flexWrap: 'wrap',
          marginBottom: 8,
        }}
      >
        <div>
          <Title level={3} style={{ marginTop: 0, marginBottom: 8 }}>
            Laporan Buku Besar
          </Title>
          <Paragraph type="secondary" style={{ marginBottom: 0, maxWidth: 640 }}>
            Pilih akun leaf dan periode untuk melihat mutasi + saldo awal/akhir.
          </Paragraph>
        </div>
        <Dropdown menu={{ items: exportMenu }} placement="bottomRight" disabled={!data}>
          <Button type="primary" disabled={!data}>
            Export
          </Button>
        </Dropdown>
      </div>

      <Space wrap style={{ marginBottom: 16 }} size="middle">
        <Select
          style={{ minWidth: 320, maxWidth: 480, width: '100%' }}
          placeholder="Pilih COA leaf"
          showSearch
          optionFilterProp="label"
          loading={loadingLeaves}
          value={coaId}
          onChange={(v) => {
            setCoaId(v ?? null)
            setData(null)
          }}
          options={selectOptions}
          allowClear
        />
        <RangePicker
          value={range}
          onChange={(v) => {
            if (v?.[0] && v?.[1]) setRange([v[0], v[1]])
          }}
          format="DD/MM/YYYY"
          allowClear={false}
        />
        <Button type="primary" loading={loading} onClick={() => void load()}>
          Muat
        </Button>
      </Space>

      {data ? (
        <Paragraph style={{ marginBottom: 12 }}>
          <Text strong>
            {data.kode} — {data.nama}
          </Text>
          {' · '}
          <Tag>{data.rootLabel}</Tag>
          <Text type="secondary">{natureHint(data.rootLabel)}</Text>
          <br />
          <Text type="secondary">
            Periode {formatDateId(data.from)} – {formatDateId(data.to)}
            {tanggalSistem
              ? ` · Tanggal sistem ${formatDateId(tanggalSistem)}`
              : null}
          </Text>
        </Paragraph>
      ) : null}

      <div className={`${journalDenseStyles.root} ${journalDenseStyles.clampCells}`}>
        <Table
          rowKey="key"
          loading={loading}
          dataSource={rows}
          size="small"
          pagination={false}
          scroll={{ x: 1520 }}
          columns={columns}
          locale={{
            emptyText: data
              ? 'Tidak ada baris'
              : 'Pilih COA leaf dan periode, lalu klik Muat.',
          }}
          summary={() => {
            if (!data) return null
            return (
              <Table.Summary fixed>
                <Table.Summary.Row>
                  <Table.Summary.Cell index={0} colSpan={3}>
                    <Text strong>Saldo Akhir</Text>
                  </Table.Summary.Cell>
                  <Table.Summary.Cell index={3} colSpan={4} />
                  <Table.Summary.Cell index={7} align="right">
                    <span
                      className={`${journalDenseStyles.amountCell} ${journalDenseStyles.debetAmount}`}
                    >
                      <Text strong>{formatRp(data.totalDebet)}</Text>
                    </span>
                  </Table.Summary.Cell>
                  <Table.Summary.Cell index={8} align="right">
                    <span
                      className={`${journalDenseStyles.amountCell} ${journalDenseStyles.kreditAmount}`}
                    >
                      <Text strong>{formatRp(data.totalKredit)}</Text>
                    </span>
                  </Table.Summary.Cell>
                  <Table.Summary.Cell index={9} align="right">
                    <span className={journalDenseStyles.amountCell}>
                      <Text strong>{formatRp(data.saldoAkhir)}</Text>
                    </span>
                  </Table.Summary.Cell>
                </Table.Summary.Row>
              </Table.Summary>
            )
          }}
        />
      </div>
    </div>
  )
}
