import { useEffect, useState } from 'react'
import { DollarOutlined } from '@ant-design/icons'
import {
  Alert,
  App,
  Button,
  DatePicker,
  Form,
  Input,
  InputNumber,
  Select,
  Space,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType, TableRowSelection } from 'antd/es/table'
import type { Dayjs } from 'dayjs'
import {
  executeManualDebet,
  listManualDebet,
  type ManualDebetListItem,
} from '../../api/manualDebet'
import { SettingPageLayout } from '../setting/SettingPageLayout'

const { Text } = Typography
const { RangePicker } = DatePicker

type FilterValues = {
  search?: string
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

function formatRp(n: number | null | undefined) {
  if (n == null) return '-'
  return n.toLocaleString('id-ID')
}

function formatRpLabel(n: number) {
  return `Rp${n.toLocaleString('id-ID')}`
}

function outstandingTotal(row: ManualDebetListItem) {
  return (row.sisaPokok ?? 0) + (row.sisaBunga ?? 0) + (row.denda ?? 0)
}

/** Mirror AutoDebetService.eligibleSorted — OVERDUE dulu, lalu JTO / hari tunggak / noAngsuran. */
function compareEligibleSorted(a: ManualDebetListItem, b: ManualDebetListItem) {
  const bucket = (s: string) => (s === 'OVERDUE' ? 0 : 1)
  const byBucket = bucket(a.status) - bucket(b.status)
  if (byBucket !== 0) return byBucket
  if (a.tglJatuhTempo < b.tglJatuhTempo) return -1
  if (a.tglJatuhTempo > b.tglJatuhTempo) return 1
  if (a.hariTunggak !== b.hariTunggak) return b.hariTunggak - a.hariTunggak
  return a.noAngsuran - b.noAngsuran
}

function loanEligibleSorted(
  catalog: ManualDebetListItem[],
  loanContractId: number,
): ManualDebetListItem[] {
  return catalog.filter((r) => r.loanContractId === loanContractId).sort(compareEligibleSorted)
}

type SelectGateResult =
  | { ok: false; message: string }
  | { ok: true; addIds: number[]; partialMessage: string | null }

/**
 * Contiguity + titipan gates (mirror ManualDebetService.validateContiguityAndTitipan).
 * Saat check baris N: auto-include prior 0..N; prior harus tertutup penuh; N boleh parsial jika titipan > 0.
 */
function evaluateCheck(
  catalog: ManualDebetListItem[],
  target: ManualDebetListItem,
): SelectGateResult {
  const loanRows = loanEligibleSorted(catalog, target.loanContractId)
  const idx = loanRows.findIndex((r) => r.scheduleId === target.scheduleId)
  if (idx < 0) {
    return { ok: false, message: 'Angsuran tidak eligible.' }
  }

  const norek = target.nomorRekeningKredit?.trim() || '-'
  const prefix = loanRows.slice(0, idx + 1)
  let running = target.saldoTitipan ?? 0

  for (let i = 0; i < prefix.length; i++) {
    const row = prefix[i]
    const outstanding = outstandingTotal(row)
    const isLast = i === prefix.length - 1
    if (isLast) {
      if (running <= 0) {
        return { ok: false, message: `Saldo titipan rekening ${norek} 0` }
      }
      const partial = running < outstanding
      return {
        ok: true,
        addIds: prefix.map((r) => r.scheduleId),
        partialMessage: partial
          ? `Saldo titipan rekening ${norek} ${formatRpLabel(target.saldoTitipan ?? 0)}. Pemotongan parsial`
          : null,
      }
    }
    if (running < outstanding) {
      return {
        ok: false,
        message: `Saldo titipan rekening ${norek} tidak cukup untuk pembayaran angsuran #${row.noAngsuran}.`,
      }
    }
    running -= outstanding
  }

  return { ok: false, message: 'Pemilihan angsuran tidak valid.' }
}

function estimateTotalPotong(catalog: ManualDebetListItem[], selected: Set<number>) {
  const byLoan = new Map<number, ManualDebetListItem[]>()
  for (const id of selected) {
    const row = catalog.find((r) => r.scheduleId === id)
    if (!row) continue
    const list = byLoan.get(row.loanContractId) ?? []
    list.push(row)
    byLoan.set(row.loanContractId, list)
  }

  let total = 0
  for (const [loanId, picked] of byLoan) {
    const ordered = loanEligibleSorted(catalog, loanId).filter((r) =>
      picked.some((p) => p.scheduleId === r.scheduleId),
    )
    if (!ordered.length) continue
    let titipan = ordered[0].saldoTitipan ?? 0
    for (const row of ordered) {
      if (titipan <= 0) break
      const cut = Math.min(titipan, outstandingTotal(row))
      total += cut
      titipan -= cut
    }
  }
  return { total, loanCount: byLoan.size, rowCount: selected.size }
}

export function ManualDebetPage() {
  const { message, modal } = App.useApp()
  const [catalog, setCatalog] = useState<ManualDebetListItem[]>([])
  const [displayRows, setDisplayRows] = useState<ManualDebetListItem[]>([])
  const [tanggalSistem, setTanggalSistem] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [selectedIds, setSelectedIds] = useState<Set<number>>(() => new Set())
  const [form] = Form.useForm<FilterValues>()

  /**
   * Catalog selalu full eligible (tanpa filter API) agar cascade prior/later per loan
   * tetap benar saat filter tampilan menyembunyikan baris. Filter hanya mempersempit display.
   */
  const loadCatalog = async () => {
    setLoading(true)
    try {
      const data = await listManualDebet({})
      setTanggalSistem(data.tanggalSistem)
      setCatalog(data.items)
      applyDisplayFilter(data.items, form.getFieldsValue())
    } catch (err) {
      setCatalog([])
      setDisplayRows([])
      message.error(err instanceof Error ? err.message : 'Gagal memuat daftar Manual Debet')
    } finally {
      setLoading(false)
    }
  }

  const applyDisplayFilter = (source: ManualDebetListItem[], values: FilterValues) => {
    const search = values.search?.trim().toLowerCase() ?? ''
    const range = values.tglRange
    const tglFrom = range?.[0]?.isValid() ? range[0].format('YYYY-MM-DD') : null
    const tglTo = range?.[1]?.isValid() ? range[1].format('YYYY-MM-DD') : null
    const minHari =
      values.minHariTunggak != null && !Number.isNaN(values.minHariTunggak)
        ? values.minHariTunggak
        : null
    const kol = values.kol != null && !Number.isNaN(values.kol) ? values.kol : null
    const kolCif = values.kolCif != null && !Number.isNaN(values.kolCif) ? values.kolCif : null

    const filtered = source.filter((row) => {
      if (search) {
        const norek = (row.nomorRekeningKredit ?? '').toLowerCase()
        const nama = (row.debtorNama ?? '').toLowerCase()
        if (!norek.includes(search) && !nama.includes(search)) return false
      }
      if (tglFrom && row.tglJatuhTempo < tglFrom) return false
      if (tglTo && row.tglJatuhTempo > tglTo) return false
      if (minHari != null && row.hariTunggak < minHari) return false
      if (kol != null && row.kolSaatIni !== kol) return false
      if (kolCif != null && row.kolCif !== kolCif) return false
      return true
    })
    setDisplayRows(filtered)
  }

  useEffect(() => {
    void loadCatalog()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const onCheck = (row: ManualDebetListItem) => {
    const gate = evaluateCheck(catalog, row)
    if (!gate.ok) {
      message.warning(gate.message)
      return
    }
    setSelectedIds((prev) => {
      const next = new Set(prev)
      for (const id of gate.addIds) next.add(id)
      return next
    })
    if (gate.partialMessage) {
      message.warning(gate.partialMessage)
    }
  }

  const onUncheck = (row: ManualDebetListItem) => {
    const loanRows = loanEligibleSorted(catalog, row.loanContractId)
    const idx = loanRows.findIndex((r) => r.scheduleId === row.scheduleId)
    if (idx < 0) return
    const removeIds = new Set(loanRows.slice(idx).map((r) => r.scheduleId))
    setSelectedIds((prev) => {
      const next = new Set<number>()
      for (const id of prev) {
        if (!removeIds.has(id)) next.add(id)
      }
      return next
    })
  }

  const rowSelection: TableRowSelection<ManualDebetListItem> = {
    selectedRowKeys: Array.from(selectedIds),
    hideSelectAll: true,
    onSelect: (record, selected) => {
      if (selected) onCheck(record)
      else onUncheck(record)
    },
    getCheckboxProps: (record) => ({
      // Titipan 0: masih bisa diklik agar toast muncul; disable hanya jika outstanding 0 (shouldn't appear).
      disabled: outstandingTotal(record) <= 0,
    }),
  }

  const onSubmit = () => {
    if (selectedIds.size === 0) {
      message.warning('Pilih minimal satu angsuran.')
      return
    }
    const est = estimateTotalPotong(catalog, selectedIds)
    if (est.total <= 0) {
      message.warning('Estimasi potong Rp0. Periksa saldo titipan.')
      return
    }

    modal.confirm({
      title: 'Konfirmasi Manual Debet',
      content: (
        <div>
          <p style={{ marginBottom: 8 }}>
            Memotong <Text strong>{est.rowCount}</Text> angsuran dari{' '}
            <Text strong>{est.loanCount}</Text> rekening.
          </p>
          <p style={{ marginBottom: 0 }}>
            Estimasi total potong: <Text strong>{formatRpLabel(est.total)}</Text>
          </p>
          <p style={{ marginTop: 8, marginBottom: 0, color: 'var(--mk-muted, #6b7280)' }}>
            Pemotongan langsung tanpa otorisasi. Lanjutkan?
          </p>
        </div>
      ),
      okText: 'Proses',
      cancelText: 'Batal',
      onOk: async () => {
        setSubmitting(true)
        try {
          const res = await executeManualDebet(Array.from(selectedIds))
          const paidOff = res.loans.filter((l) => l.paidOff).length
          const partial = res.loans.filter((l) => l.partial).length
          const parts = [
            `Manual Debet berhasil: ${res.loansProcessed} rekening, total ${formatRpLabel(res.totalPotong)}.`,
          ]
          if (partial > 0) parts.push(`${partial} rekening potong parsial.`)
          if (paidOff > 0) parts.push(`${paidOff} rekening lunas (PAID_OFF).`)
          message.success(parts.join(' '))
          setSelectedIds(new Set())
          await loadCatalog()
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal menjalankan Manual Debet')
          throw err
        } finally {
          setSubmitting(false)
        }
      },
    })
  }

  const columns: ColumnsType<ManualDebetListItem> = [
    {
      title: 'No. Rekening',
      dataIndex: 'nomorRekeningKredit',
      width: 140,
      render: (v: string | null) => v || '-',
    },
    {
      title: 'Nama Debitur',
      dataIndex: 'debtorNama',
      ellipsis: true,
      render: (v: string) => v || '-',
    },
    {
      title: 'No. Angs.',
      dataIndex: 'noAngsuran',
      width: 90,
      align: 'right',
    },
    {
      title: 'Tgl JTO',
      dataIndex: 'tglJatuhTempo',
      width: 110,
      render: (v: string) => formatDateId(v),
    },
    {
      title: 'Hari Tunggak',
      dataIndex: 'hariTunggak',
      width: 110,
      align: 'right',
    },
    {
      title: 'Status',
      dataIndex: 'status',
      width: 100,
    },
    {
      title: 'Tgk Pokok',
      dataIndex: 'sisaPokok',
      width: 120,
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Tgk Bunga',
      dataIndex: 'sisaBunga',
      width: 120,
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Denda',
      dataIndex: 'denda',
      width: 110,
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Total Tgk',
      key: 'totalTgk',
      width: 120,
      align: 'right',
      render: (_: unknown, r: ManualDebetListItem) => formatRp(outstandingTotal(r)),
    },
    {
      title: 'Saldo Titipan',
      dataIndex: 'saldoTitipan',
      width: 130,
      align: 'right',
      render: (v: number) => formatRp(v),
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
  ]

  const est = estimateTotalPotong(catalog, selectedIds)

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Admin Kredit', to: '/proses' },
        { label: 'Manual Debet Angsuran' },
      ]}
      title="Manual Debet Angsuran"
      description="Pemotongan angsuran dari saldo titipan secara manual (tanpa otorisasi), memakai mesin yang sama dengan Auto Debet EOD."
      icon={<DollarOutlined />}
      actions={
        <Space>
          <Button onClick={() => void loadCatalog()} disabled={loading || submitting}>
            Muat ulang
          </Button>
          <Button
            type="primary"
            onClick={onSubmit}
            loading={submitting}
            disabled={loading || selectedIds.size === 0}
          >
            Proses Debet ({selectedIds.size})
          </Button>
        </Space>
      }
    >
      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16 }}
        message={
          tanggalSistem
            ? `Tanggal sistem: ${formatDateId(tanggalSistem)} — ${displayRows.length} baris ditampilkan (${catalog.length} eligible). Dipilih: ${selectedIds.size} angsuran / ${est.loanCount} rekening${selectedIds.size ? ` · estimasi ${formatRpLabel(est.total)}` : ''}.`
            : 'Memuat daftar angsuran eligible…'
        }
      />

      <Form
        form={form}
        layout="inline"
        style={{ marginBottom: 16, rowGap: 8 }}
        onFinish={(v) => applyDisplayFilter(catalog, v)}
      >
        <Form.Item name="search" label="Cari">
          <Input allowClear placeholder="Norek / nama" style={{ width: 180 }} />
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
            <Button type="primary" htmlType="submit" disabled={loading}>
              Terapkan filter
            </Button>
            <Button
              onClick={() => {
                form.resetFields()
                applyDisplayFilter(catalog, {})
              }}
              disabled={loading}
            >
              Reset
            </Button>
          </Space>
        </Form.Item>
      </Form>

      <Table
        rowKey="scheduleId"
        loading={loading}
        columns={columns}
        dataSource={displayRows}
        size="small"
        scroll={{ x: 1500 }}
        pagination={{ pageSize: 20, showSizeChanger: true }}
        rowSelection={rowSelection}
      />
    </SettingPageLayout>
  )
}
