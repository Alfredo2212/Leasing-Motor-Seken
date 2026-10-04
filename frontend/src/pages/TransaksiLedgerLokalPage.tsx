import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  App,
  Button,
  Checkbox,
  Form,
  Input,
  InputNumber,
  Modal,
  Space,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { PlusOutlined } from '@ant-design/icons'
import { useAuth } from '../auth/AuthContext'
import { listKandidat, type OtorisasiKandidat } from '../api/otorisasi'
import { listCoaLeaves, type CoaNode } from '../api/coa'
import { LongLabelSelect } from '../components/form/LongLabelSelect'
import {
  createLedgerLokal,
  fetchLedgerLokalTabunganHint,
  listLedgerLokalHistori,
  type LedgerLokalLinePayload,
  type LedgerLokalTabunganHint,
  type TransaksiLedgerLokal,
  type TransaksiLedgerLokalLine,
} from '../api/transaksi'

const { Title, Paragraph, Text } = Typography

type LineForm = {
  coaId?: number
  nominal?: number
  keterangan?: string
  nomorRekening?: string
  bungaPa?: number
  penutupanRekening?: boolean
}

type FormValues = {
  debet: LineForm[]
  kredit: LineForm[]
}

type OtorForm = {
  assigneeUserId?: number
  password?: string
}

type PendingPayload = {
  lines: LedgerLokalLinePayload[]
  total: number
}

function emptyLine(): LineForm {
  return {
    coaId: undefined,
    nominal: undefined,
    keterangan: undefined,
    nomorRekening: undefined,
    bungaPa: undefined,
    penutupanRekening: false,
  }
}

function money(n: number): number {
  // Samakan dengan BE: HALF_UP scale 2 per nilai, lalu jumlah (hindari Klop palsu).
  return Math.round((n + Number.EPSILON) * 100) / 100
}

function sumNominal(rows: LineForm[] | undefined): number {
  if (!rows?.length) return 0
  let total = 0
  for (const r of rows) {
    if (typeof r?.nominal === 'number' && Number.isFinite(r.nominal) && r.nominal > 0) {
      total = money(total + money(r.nominal))
    }
  }
  return total
}

function countSide(lines: TransaksiLedgerLokalLine[] | undefined, side: 'D' | 'C'): number {
  return lines?.filter((l) => l.side === side).length ?? 0
}

function formatRp(n: number | null | undefined) {
  if (n == null) return '-'
  return `Rp ${n.toLocaleString('id-ID')}`
}

function needsOtor(limit: number | null | undefined, nominal: number): boolean {
  if (limit == null) return true
  return nominal > limit
}

function balanceStatus(sumD: number, sumK: number): { label: string; klop: boolean } {
  if (sumD > 0 && sumK > 0 && sumD === sumK) {
    return { label: 'Balance!', klop: true }
  }
  if (sumD < sumK) {
    return { label: `Debet kurang ${formatRp(money(sumK - sumD))}`, klop: false }
  }
  if (sumK < sumD) {
    return { label: `Kredit kurang ${formatRp(money(sumD - sumK))}`, klop: false }
  }
  return { label: 'Isi nominal Debet dan Kredit', klop: false }
}

function isPembukaan(hint: LedgerLokalTabunganHint | undefined, side: 'D' | 'C'): boolean {
  return side === 'D' && !!hint?.leafUnderTabungan && !hint.hasAktif
}

function canShowPenutupan(
  hint: LedgerLokalTabunganHint | undefined,
  side: 'D' | 'C',
  nominal: number | undefined,
): boolean {
  if (side !== 'C' || !hint?.leafUnderTabungan || !hint.hasAktif) return false
  if (typeof nominal !== 'number' || !Number.isFinite(nominal)) return false
  return money(nominal) === money(hint.saldo)
}

function rowsComplete(
  rows: LineForm[] | undefined,
  side: 'D' | 'C',
  hints: Record<number, LedgerLokalTabunganHint | undefined>,
): boolean {
  if (!rows?.length) return false
  return rows.every((r) => {
    if (
      r.coaId == null ||
      typeof r.nominal !== 'number' ||
      !Number.isFinite(r.nominal) ||
      money(r.nominal) <= 0 ||
      typeof r.keterangan !== 'string' ||
      r.keterangan.trim().length === 0
    ) {
      return false
    }
    if (isPembukaan(hints[r.coaId], side)) {
      const norek = typeof r.nomorRekening === 'string' ? r.nomorRekening.trim() : ''
      if (!norek) return false
      if (typeof r.bungaPa !== 'number' || !Number.isFinite(r.bungaPa) || r.bungaPa < 0) {
        return false
      }
    }
    return true
  })
}

function toLinesPayload(
  values: FormValues,
  hints: Record<number, LedgerLokalTabunganHint | undefined>,
): PendingPayload['lines'] {
  const debet = (values.debet ?? []).map((r) => {
    const coaId = r.coaId as number
    const base: LedgerLokalLinePayload = {
      side: 'D',
      coaId,
      nominal: money(r.nominal as number),
      keterangan: (r.keterangan as string).trim(),
    }
    if (isPembukaan(hints[coaId], 'D')) {
      base.nomorRekening = (r.nomorRekening as string).trim()
      base.bungaPa = r.bungaPa as number
    }
    return base
  })
  const kredit = (values.kredit ?? []).map((r) => {
    const coaId = r.coaId as number
    const nominal = money(r.nominal as number)
    const base: LedgerLokalLinePayload = {
      side: 'C',
      coaId,
      nominal,
      keterangan: (r.keterangan as string).trim(),
    }
    if (canShowPenutupan(hints[coaId], 'C', nominal) && r.penutupanRekening) {
      base.penutupanRekening = true
    }
    return base
  })
  return [...debet, ...kredit]
}

export function TransaksiLedgerLokalPage() {
  const { message } = App.useApp()
  const { user } = useAuth()
  const [histori, setHistori] = useState<TransaksiLedgerLokal[]>([])
  const [leaves, setLeaves] = useState<CoaNode[]>([])
  const [saving, setSaving] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [pending, setPending] = useState<PendingPayload | null>(null)
  const [hints, setHints] = useState<Record<number, LedgerLokalTabunganHint | undefined>>({})
  const [form] = Form.useForm<FormValues>()
  const [otorForm] = Form.useForm<OtorForm>()
  const limitLedger = user?.limits?.limitLedger ?? null

  const watchedDebet = Form.useWatch('debet', form) as LineForm[] | undefined
  const watchedKredit = Form.useWatch('kredit', form) as LineForm[] | undefined

  const sumD = useMemo(() => sumNominal(watchedDebet), [watchedDebet])
  const sumK = useMemo(() => sumNominal(watchedKredit), [watchedKredit])
  const balance = useMemo(() => balanceStatus(sumD, sumK), [sumD, sumK])
  const formReady =
    balance.klop &&
    rowsComplete(watchedDebet, 'D', hints) &&
    rowsComplete(watchedKredit, 'C', hints)

  const leafOptions = useMemo(
    () =>
      leaves
        .filter((l) => !l.coaLabaRugi && !l.coaLabaRugiTahunLalu)
        .map((l) => ({
          value: l.id,
          label: `${l.kode} — ${l.nama}`,
        })),
    [leaves],
  )

  const coaLabel = useCallback(
    (id: number | null | undefined) => {
      if (id == null) return '-'
      const found = leaves.find((l) => l.id === id)
      return found ? `${found.kode} — ${found.nama}` : String(id)
    },
    [leaves],
  )

  const reloadHistori = useCallback(async () => {
    setHistori(await listLedgerLokalHistori())
  }, [])

  const loadHint = useCallback(
    async (coaId: number | null | undefined) => {
      if (coaId == null) return
      try {
        const hint = await fetchLedgerLokalTabunganHint(coaId)
        setHints((prev) => ({ ...prev, [coaId]: hint }))
      } catch (err) {
        setHints((prev) => ({ ...prev, [coaId]: undefined }))
        message.error(err instanceof Error ? err.message : 'Gagal memuat hint Tabungan')
      }
    },
    [message],
  )

  useEffect(() => {
    void (async () => {
      try {
        setLeaves(await listCoaLeaves())
      } catch (err) {
        setLeaves([])
        message.error(err instanceof Error ? err.message : 'Gagal memuat daftar COA leaf')
      }
    })()
  }, [])

  useEffect(() => {
    void reloadHistori()
  }, [reloadHistori])

  // Bersihkan checkbox penutupan jika nominal ≠ saldo.
  useEffect(() => {
    const kredit = watchedKredit ?? []
    kredit.forEach((row, index) => {
      if (!row?.penutupanRekening || row.coaId == null) return
      if (!canShowPenutupan(hints[row.coaId], 'C', row.nominal)) {
        form.setFieldValue(['kredit', index, 'penutupanRekening'], false)
      }
    })
  }, [watchedKredit, hints, form])

  const resetForm = () => {
    form.setFieldsValue({
      debet: [emptyLine()],
      kredit: [emptyLine()],
    })
  }

  const refreshAfterPost = async () => {
    await reloadHistori()
    resetForm()
    setHints({})
  }

  const openOtorWindow = async (payload: PendingPayload) => {
    try {
      const list = await listKandidat('OTOR_TRANSAKSI', payload.total, 'LEDGER')
      setKandidat(list)
      setPending(payload)
      otorForm.resetFields()
      setOtorOpen(true)
      if (list.length === 0) {
        message.warning('Tidak ada tukang otor dengan limit mencukupi.')
      } else {
        message.info('Total melebihi limit transaksi. Pilih tukang otor.')
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat kandidat otor')
    }
  }

  const onSubmit = async () => {
    const values = await form.validateFields()
    const lines = toLinesPayload(values, hints)
    const total = sumNominal(values.debet)
    if (!balance.klop || total <= 0) {
      message.error('Jumlah Debet dan Kredit harus sama dan lebih dari 0')
      return
    }
    const payload: PendingPayload = { lines, total }
    if (needsOtor(limitLedger, total)) {
      await openOtorWindow(payload)
      return
    }
    setSaving(true)
    try {
      const res = await createLedgerLokal({ lines })
      message.success(res.message)
      await refreshAfterPost()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan Ledger Lokal')
    } finally {
      setSaving(false)
    }
  }

  const submitWithOtor = async (jalur: 'REMOTE' | 'MEJA') => {
    if (!pending) return
    try {
      const fields =
        jalur === 'MEJA' ? (['assigneeUserId', 'password'] as const) : (['assigneeUserId'] as const)
      const v = await otorForm.validateFields([...fields])
      setSaving(true)
      const res = await createLedgerLokal({
        lines: pending.lines,
        assigneeUserId: v.assigneeUserId,
        jalur,
        password: v.password,
      })
      message.success(res.message)
      setOtorOpen(false)
      setPending(null)
      if (res.status === 'POSTED') {
        await refreshAfterPost()
      } else {
        resetForm()
        setHints({})
      }
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const onCoaChange = (listName: 'debet' | 'kredit', index: number, coaId: number | null) => {
    form.setFieldValue([listName, index, 'nomorRekening'], undefined)
    form.setFieldValue([listName, index, 'bungaPa'], undefined)
    form.setFieldValue([listName, index, 'penutupanRekening'], false)
    void loadHint(coaId)
  }

  const renderLineBlock = (name: 'debet' | 'kredit', title: string) => {
    const side: 'D' | 'C' = name === 'debet' ? 'D' : 'C'
    const watched = name === 'debet' ? watchedDebet : watchedKredit
    return (
      <div style={{ marginBottom: 20 }}>
        <Title level={5} style={{ marginBottom: 8 }}>
          {title}
        </Title>
        <Form.List name={name}>
          {(fields, { add, remove }) => (
            <>
              {fields.map((field) => {
                const row = watched?.[field.name]
                const hint = row?.coaId != null ? hints[row.coaId] : undefined
                const showOpen = isPembukaan(hint, side)
                const showClose = canShowPenutupan(hint, side, row?.nominal)
                return (
                  <div key={field.key} style={{ marginBottom: 12 }}>
                    <div
                      style={{
                        display: 'flex',
                        flexWrap: 'wrap',
                        gap: 8,
                        alignItems: 'flex-start',
                      }}
                    >
                      <Form.Item
                        {...field}
                        name={[field.name, 'coaId']}
                        rules={[{ required: true, message: 'COA wajib dipilih' }]}
                        style={{ marginBottom: 0, flex: '1 1 220px', minWidth: 180 }}
                      >
                        <LongLabelSelect
                          showSearch
                          optionFilterProp="label"
                          options={leafOptions}
                          placeholder="Pilih COA leaf"
                          allowClear
                          onChange={(v) =>
                            onCoaChange(name, field.name, typeof v === 'number' ? v : null)
                          }
                        />
                      </Form.Item>
                      <Form.Item
                        {...field}
                        name={[field.name, 'nominal']}
                        rules={[{ required: true, message: 'Nominal wajib diisi' }]}
                        style={{ marginBottom: 0, width: 160 }}
                      >
                        <InputNumber
                          style={{ width: '100%' }}
                          min={0.01}
                          step={1000}
                          precision={2}
                          placeholder="Nominal"
                        />
                      </Form.Item>
                      <Form.Item
                        {...field}
                        name={[field.name, 'keterangan']}
                        rules={[
                          { required: true, message: 'Keterangan wajib diisi' },
                          {
                            validator: async (_, v: string | undefined) => {
                              if (v != null && String(v).trim().length === 0) {
                                throw new Error('Keterangan wajib diisi')
                              }
                            },
                          },
                        ]}
                        style={{ marginBottom: 0, flex: '1 1 200px', minWidth: 160 }}
                      >
                        <Input placeholder="Keterangan baris" maxLength={1000} />
                      </Form.Item>
                      <Button
                        type="link"
                        danger
                        disabled={fields.length <= 1}
                        onClick={() => remove(field.name)}
                        style={{ paddingInline: 4 }}
                      >
                        Hapus
                      </Button>
                    </div>

                    {showOpen && (
                      <div
                        style={{
                          marginTop: 8,
                          padding: '8px 12px',
                          background: 'rgba(22, 119, 255, 0.06)',
                          borderRadius: 6,
                        }}
                      >
                        <Text strong style={{ display: 'block', marginBottom: 8 }}>
                          Transaksi Pembukaan Rekening
                        </Text>
                        <div
                          style={{
                            display: 'flex',
                            flexWrap: 'wrap',
                            gap: 8,
                            alignItems: 'flex-start',
                          }}
                        >
                          <Form.Item
                            {...field}
                            name={[field.name, 'nomorRekening']}
                            rules={[
                              { required: true, message: 'Nomor rekening wajib diisi' },
                              {
                                validator: async (_, v: string | undefined) => {
                                  if (v != null && String(v).trim().length === 0) {
                                    throw new Error('Nomor rekening wajib diisi')
                                  }
                                },
                              },
                            ]}
                            style={{ marginBottom: 0, flex: '1 1 200px', minWidth: 160 }}
                          >
                            <Input placeholder="Nomor rekening" maxLength={64} />
                          </Form.Item>
                          <Form.Item
                            {...field}
                            name={[field.name, 'bungaPa']}
                            rules={[{ required: true, message: 'Bunga (% p.a.) wajib diisi' }]}
                            style={{ marginBottom: 0, width: 160 }}
                          >
                            <InputNumber
                              style={{ width: '100%' }}
                              min={0}
                              step={0.01}
                              precision={4}
                              placeholder="Bunga % p.a."
                              addonAfter="% p.a."
                            />
                          </Form.Item>
                        </div>
                      </div>
                    )}

                    {showClose && (
                      <div style={{ marginTop: 8 }}>
                        <Form.Item
                          {...field}
                          name={[field.name, 'penutupanRekening']}
                          valuePropName="checked"
                          style={{ marginBottom: 0 }}
                        >
                          <Checkbox>
                            Penutupan Rekening (saldo COA {formatRp(hint?.saldo)})
                          </Checkbox>
                        </Form.Item>
                      </div>
                    )}
                  </div>
                )
              })}
              <Button type="dashed" onClick={() => add(emptyLine())} icon={<PlusOutlined />}>
                Tambah baris {title}
              </Button>
            </>
          )}
        </Form.List>
      </div>
    )
  }

  const columns: ColumnsType<TransaksiLedgerLokal> = [
    { title: 'Tanggal', dataIndex: 'tanggalTransaksi', width: 110 },
    {
      title: 'Kode',
      dataIndex: 'kodeTransaksi',
      width: 150,
      render: (v: string | null) => v ?? '-',
    },
    {
      title: 'Total',
      dataIndex: 'nominal',
      width: 130,
      render: (v: number) => formatRp(v),
    },
    { title: 'Status', dataIndex: 'status', width: 110 },
    {
      title: 'Ringkas',
      key: 'ringkas',
      width: 90,
      render: (_: unknown, row) =>
        `${countSide(row.lines, 'D')}D/${countSide(row.lines, 'C')}K`,
    },
  ]

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Transaksi Ledger Lokal
      </Title>
      <Paragraph type="secondary">
        Jurnal lokal multi Debet / multi Kredit pada COA leaf aktif. Hanya entry jurnal (saldo COA
        ikut bergeser). Kode transaksi 15*. Limit Ledger Anda:{' '}
        {limitLedger == null ? 'kosong (semua wajib otor)' : formatRp(limitLedger)}
      </Paragraph>

      <Form
        form={form}
        layout="vertical"
        style={{ maxWidth: 840 }}
        initialValues={{ debet: [emptyLine()], kredit: [emptyLine()] }}
      >
        {renderLineBlock('debet', 'Debet')}
        {renderLineBlock('kredit', 'Kredit')}

        <Space direction="vertical" size={4} style={{ marginBottom: 16 }}>
          <Text>
            Total Debet: {formatRp(sumD)} · Total Kredit: {formatRp(sumK)}
          </Text>
          <Text type={balance.klop ? 'success' : 'warning'} strong>
            {balance.label}
          </Text>
        </Space>

        <Button
          type="primary"
          loading={saving}
          disabled={!formReady}
          onClick={() => void onSubmit()}
        >
          Posting
        </Button>
      </Form>

      <Title level={5} style={{ marginTop: 32 }}>
        Histori Ledger Lokal hari ini
      </Title>
      <Table
        rowKey="id"
        size="small"
        pagination={{ pageSize: 8 }}
        columns={columns}
        dataSource={histori}
        scroll={{ x: 700 }}
        expandable={{
          expandedRowRender: (row) => (
            <Table
              rowKey={(ln) => `${row.id}-${ln.lineNo}`}
              size="small"
              pagination={false}
              dataSource={row.lines ?? []}
              columns={[
                { title: '#', dataIndex: 'lineNo', width: 48 },
                {
                  title: 'Sisi',
                  dataIndex: 'side',
                  width: 72,
                  render: (s: string) => (s === 'D' ? 'Debet' : s === 'C' ? 'Kredit' : s),
                },
                {
                  title: 'COA',
                  key: 'coa',
                  ellipsis: true,
                  render: (_: unknown, ln: TransaksiLedgerLokalLine) => coaLabel(ln.coaId),
                },
                {
                  title: 'Nominal',
                  dataIndex: 'nominal',
                  width: 130,
                  render: (v: number) => formatRp(v),
                },
                {
                  title: 'Keterangan',
                  dataIndex: 'keterangan',
                  ellipsis: true,
                },
              ]}
            />
          ),
        }}
      />

      <Modal
        title="Window otor — Ledger Lokal"
        open={otorOpen}
        onCancel={() => setOtorOpen(false)}
        footer={null}
        destroyOnClose
        width={640}
      >
        <Paragraph type="secondary" style={{ marginBottom: 8 }}>
          Total: {pending ? formatRp(pending.total) : '-'}
          <br />
          Limit Ledger Anda:{' '}
          {limitLedger == null ? 'kosong (wajib otor)' : formatRp(limitLedger)}
        </Paragraph>
        {pending && (
          <Table
            size="small"
            pagination={false}
            rowKey={(_, i) => String(i)}
            style={{ marginBottom: 16 }}
            dataSource={pending.lines}
            columns={[
              {
                title: 'Sisi',
                dataIndex: 'side',
                width: 72,
                render: (s: string) => (s === 'D' ? 'Debet' : 'Kredit'),
              },
              {
                title: 'COA',
                dataIndex: 'coaId',
                ellipsis: true,
                render: (id: number) => coaLabel(id),
              },
              {
                title: 'Nominal',
                dataIndex: 'nominal',
                width: 120,
                render: (v: number) => formatRp(v),
              },
              {
                title: 'Keterangan',
                dataIndex: 'keterangan',
                ellipsis: true,
              },
              {
                title: 'ABA',
                key: 'aba',
                width: 140,
                render: (_: unknown, ln: LedgerLokalLinePayload) => {
                  if (ln.nomorRekening) {
                    return `Buka ${ln.nomorRekening}`
                  }
                  if (ln.penutupanRekening) {
                    return 'Penutupan'
                  }
                  return '-'
                },
              },
            ]}
          />
        )}
        <Form form={otorForm} layout="vertical">
          <Form.Item
            name="assigneeUserId"
            label="Tukang otor"
            rules={[{ required: true, message: 'Pilih assignee' }]}
          >
            <LongLabelSelect
              options={kandidat.map((k) => ({
                value: k.userId,
                label: `${k.fullName} (${k.username})`,
              }))}
              placeholder={
                kandidat.length === 0
                  ? 'Tidak ada tukang otor dengan limit mencukupi'
                  : 'User ber-hak otorisasi transaksi + limit Ledger ≥ total'
              }
              disabled={kandidat.length === 0}
            />
          </Form.Item>
          <Button
            type="default"
            loading={saving}
            disabled={kandidat.length === 0}
            onClick={() => void submitWithOtor('REMOTE')}
            block
          >
            Minta Otorisasi
          </Button>
          <Title level={5} style={{ marginTop: 16 }}>
            Otorisasi langsung
          </Title>
          <Form.Item name="password" label="Password login assignee">
            <Input.Password />
          </Form.Item>
          <Button
            type="primary"
            loading={saving}
            disabled={kandidat.length === 0}
            onClick={() => void submitWithOtor('MEJA')}
            block
          >
            Setuju
          </Button>
        </Form>
      </Modal>
    </div>
  )
}
