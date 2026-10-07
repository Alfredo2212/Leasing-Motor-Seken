import { useEffect, useMemo, useState } from 'react'
import { Alert, App, Button, DatePicker, Space, Table, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import dayjs, { type Dayjs } from 'dayjs'
import {
  getTanggalSistem,
  listJurnal,
  type JournalEntry,
  type JournalLineRow,
} from '../api/pembukuan'
import { renderClampedText } from '../components/table/ClampedText'
import journalDenseStyles from '../components/table/journalDenseTable.module.css'
import { useCoaWarna } from '../hooks/useCoaWarna'

const { Title, Paragraph, Text } = Typography
const { RangePicker } = DatePicker

function formatRp(n: number | null | undefined) {
  if (n == null || Number.isNaN(Number(n))) return '—'
  return new Intl.NumberFormat('id-ID').format(n)
}

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '—'
  const d = dayjs(iso)
  return d.isValid() ? d.format('DD/MM/YYYY') : '—'
}

/** HH:MM:SS:cs (centisecond 2 digit), Asia/Jakarta — selaras mutasi nasabah. */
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

function flattenJurnal(entries: JournalEntry[]): JournalLineRow[] {
  const rows: JournalLineRow[] = []
  for (const e of entries) {
    const kode = (e.kodeTransaksi ?? '').trim() || '—'
    const user = (e.createdByUsername ?? '').trim() || 'SISTEM'
    // SISTEM selalu tanpa otor (selaras helper backend + layar detail lain)
    const otor =
      user === 'SISTEM' ? '-' : (e.authorizedByUsername ?? '').trim() || '-'
    const lines = [...(e.lines ?? [])].sort((a, b) => a.lineNo - b.lineNo)
    for (const ln of lines) {
      const isDebet = ln.side === 'D'
      rows.push({
        key: `${e.id}-${ln.lineNo}`,
        entryId: e.id,
        kodeTransaksi: kode,
        businessDate: e.businessDate,
        createdAt: e.createdAt,
        user,
        otor,
        coaKode: ln.coaKode,
        coaNama: ln.coaNama,
        side: ln.side,
        debet: isDebet ? ln.nominal : null,
        kredit: isDebet ? null : ln.nominal,
        keteranganSistem: ln.keteranganSistem,
        keteranganUser: ln.keteranganUser,
      })
    }
  }
  return rows
}

export function JurnalPage() {
  const { message } = App.useApp()
  const { colorFor } = useCoaWarna()
  const [rows, setRows] = useState<JournalLineRow[]>([])
  const [loading, setLoading] = useState(false)
  const [range, setRange] = useState<[Dayjs, Dayjs] | null>(null)

  const load = async (r: [Dayjs, Dayjs] | null) => {
    setLoading(true)
    try {
      let fromTo = r
      if (!fromTo) {
        const st = await getTanggalSistem()
        const today = dayjs(st.tanggalSistem)
        fromTo = [today, today]
        setRange(fromTo)
      }
      const from = fromTo[0].format('YYYY-MM-DD')
      const to = fromTo[1].format('YYYY-MM-DD')
      if (from > to) {
        message.error('Tanggal dari tidak boleh setelah tanggal sampai.')
        return
      }
      const entries = await listJurnal(from, to)
      setRows(flattenJurnal(entries))
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat jurnal')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load(null)
  }, [])

  const columns: ColumnsType<JournalLineRow> = useMemo(
    () => [
      {
        title: 'Kode Transaksi',
        dataIndex: 'kodeTransaksi',
        width: 170,
        ellipsis: { showTitle: false },
        render: (v: string) => renderClampedText(v),
      },
      {
        title: 'Tanggal',
        dataIndex: 'businessDate',
        width: 96,
        render: (v: string) => formatDateId(v),
      },
      {
        title: 'Waktu',
        dataIndex: 'createdAt',
        width: 118,
        className: journalDenseStyles.amountCell,
        onCell: () => ({ className: journalDenseStyles.amountCell }),
        render: (v: string | null) => formatWaktuMutasi(v),
      },
      {
        title: 'User',
        dataIndex: 'user',
        width: 110,
        ellipsis: { showTitle: false },
        render: (v: string) => renderClampedText(v),
      },
      {
        title: 'Otor',
        dataIndex: 'otor',
        width: 110,
        ellipsis: { showTitle: false },
        render: (v: string) => renderClampedText(v),
      },
      {
        title: 'COA',
        key: 'coa',
        width: 220,
        ellipsis: { showTitle: false },
        render: (_, r) => {
          const label =
            r.coaKode || r.coaNama
              ? `${r.coaKode ?? '—'} — ${r.coaNama ?? ''}`.trim()
              : '—'
          const accent = r.coaKode ? colorFor(r.coaKode, 5) : undefined
          return (
            <span
              className={journalDenseStyles.coaCell}
              style={accent ? { color: accent } : undefined}
            >
              {renderClampedText(label)}
            </span>
          )
        },
      },
      {
        title: 'Debet',
        dataIndex: 'debet',
        width: 120,
        align: 'right',
        className: journalDenseStyles.headerDebet,
        onHeaderCell: () => ({ className: journalDenseStyles.headerDebet }),
        onCell: () => ({ className: journalDenseStyles.amountCell }),
        render: (v: number | null) =>
          v == null ? (
            '—'
          ) : (
            <span className={`${journalDenseStyles.amountCell} ${journalDenseStyles.debetAmount}`}>
              {formatRp(v)}
            </span>
          ),
      },
      {
        title: 'Kredit',
        dataIndex: 'kredit',
        width: 120,
        align: 'right',
        className: journalDenseStyles.headerKredit,
        onHeaderCell: () => ({ className: journalDenseStyles.headerKredit }),
        onCell: () => ({ className: journalDenseStyles.amountCell }),
        render: (v: number | null) =>
          v == null ? (
            '—'
          ) : (
            <span className={`${journalDenseStyles.amountCell} ${journalDenseStyles.kreditAmount}`}>
              {formatRp(v)}
            </span>
          ),
      },
      {
        title: 'Keterangan Sistem',
        dataIndex: 'keteranganSistem',
        ellipsis: { showTitle: false },
        render: (v: string | null) => renderClampedText(v),
      },
      {
        title: 'Keterangan User',
        dataIndex: 'keteranganUser',
        ellipsis: { showTitle: false },
        render: (v: string | null) => renderClampedText(v),
      },
    ],
    [colorFor],
  )

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Laporan Jurnal
      </Title>
      <Paragraph type="secondary">
        Daftar jurnal <Text strong>AUTO</Text> (tidak ada input manual). Filter default = tanggal
        sistem (dari–sampai hari yang sama). Urut terbaru di atas.
      </Paragraph>

      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16, maxWidth: 720 }}
        message="Jurnal dibuat otomatis dari mapping Master Transaksi / Master Kredit + nominal transaksi."
      />

      <Space wrap style={{ marginBottom: 16 }}>
        <RangePicker
          value={range}
          onChange={(v) => {
            if (v?.[0] && v?.[1]) setRange([v[0], v[1]])
          }}
          format="DD/MM/YYYY"
          allowClear={false}
        />
        <Button type="primary" loading={loading} onClick={() => void load(range)}>
          Muat
        </Button>
      </Space>

      <div className={`${journalDenseStyles.root} ${journalDenseStyles.clampCells}`}>
        <Table
          rowKey="key"
          loading={loading}
          dataSource={rows}
          size="small"
          pagination={{ pageSize: 50, showSizeChanger: true }}
          columns={columns}
          onRow={(r) => {
            const accent = r.coaKode ? colorFor(r.coaKode, 5) : undefined
            if (!accent) return {}
            return {
              className: journalDenseStyles.coaAccentRow,
              style: { ['--coa-accent' as string]: accent },
            }
          }}
        />
      </div>
    </div>
  )
}
