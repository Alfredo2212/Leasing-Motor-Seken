import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  Alert,
  App,
  Button,
  Form,
  Input,
  InputNumber,
  Space,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useAuth } from '../auth/AuthContext'
import { listKandidat, type OtorisasiKandidat } from '../api/otorisasi'
import {
  createKasKasanah,
  fetchKasKasanahSaldo,
  fetchKasKasanahVault,
  fetchKasTellerSaldo,
  listKasKasanahHistori,
  type KasKasanahVaultPecahan,
  type TransaksiKasKasanah,
} from '../api/transaksi'
import {
  OtorisasiRequestModal,
  type OtorisasiRequestSubmitValues,
} from '../components/otorisasi/OtorisasiRequestModal'
import { TransaksiSaldoStrip } from '../components/transaksi/TransaksiSaldoStrip'
import journalDenseStyles from '../components/table/journalDenseTable.module.css'
import { PrintValidasiModal } from '../printValidasi/PrintValidasiModal'
import { usePrintValidasi } from '../printValidasi/usePrintValidasi'
import type { PrintValidasiHeader } from '../printValidasi/types'
import { formatRp } from '../utils/formatMoney'

const { Title, Paragraph, Text } = Typography

type FormValues = {
  keterangan: string
}

type PendingValues = {
  keterangan: string
  items: { denominasiId: number; qty: number }[]
  nominal: number
}

function needsOtor(limit: number | null | undefined, nominal: number): boolean {
  if (limit == null) return true
  return nominal > limit
}

function jenisLabel(jenis: string) {
  if (jenis === 'PENERIMAAN') return 'Penerimaan'
  if (jenis === 'PENGEMBALIAN') return 'Pengembalian'
  return jenis
}

export function TransaksiKasKasanahPage() {
  const { message } = App.useApp()
  const { user } = useAuth()
  const printValidasi = usePrintValidasi()
  const [histori, setHistori] = useState<TransaksiKasKasanah[]>([])
  const [saving, setSaving] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [pendingJenis, setPendingJenis] = useState<'PENERIMAAN' | 'PENGEMBALIAN' | null>(null)
  const [pendingValues, setPendingValues] = useState<PendingValues | null>(null)
  const [saldoKasTeller, setSaldoKasTeller] = useState<number | null>(null)
  const [kasTellerSaldoNol, setKasTellerSaldoNol] = useState(false)
  const [saldoKasKasanah, setSaldoKasKasanah] = useState<number | null>(null)
  const [kasKasanahSaldoNol, setKasKasanahSaldoNol] = useState(false)
  const [vaultPecahan, setVaultPecahan] = useState<KasKasanahVaultPecahan[]>([])
  const [vaultCabang, setVaultCabang] = useState<string | null>(null)
  const [pendingOtor, setPendingOtor] = useState(false)
  const [qtyById, setQtyById] = useState<Record<number, number>>({})
  const [invalidPecahanIds, setInvalidPecahanIds] = useState<number[]>([])
  const [denominasiWarning, setDenominasiWarning] = useState(false)
  const [form] = Form.useForm<FormValues>()
  const limitKasKasanah = user?.limits?.limitKasKasanah ?? null

  const nominal = useMemo(() => {
    return vaultPecahan.reduce((sum, row) => sum + row.nilai * (qtyById[row.denominasiId] ?? 0), 0)
  }, [vaultPecahan, qtyById])

  const vaultTotal = useMemo(() => {
    return vaultPecahan.reduce((sum, row) => sum + row.nilai * row.qty, 0)
  }, [vaultPecahan])

  const stokTidakKlop =
    saldoKasKasanah != null && Math.abs(vaultTotal - Number(saldoKasKasanah)) > 0.001

  const insufficientPenerimaan =
    !kasKasanahSaldoNol && nominal > 0 && saldoKasKasanah != null && nominal > saldoKasKasanah
  const insufficientPengembalian =
    !kasTellerSaldoNol && nominal > 0 && saldoKasTeller != null && nominal > saldoKasTeller

  const loadSaldoKasTeller = async () => {
    try {
      const res = await fetchKasTellerSaldo()
      setSaldoKasTeller(res.coaId == null ? null : res.saldo)
      setKasTellerSaldoNol(res.transaksiSaldoNol === true)
    } catch (err) {
      setSaldoKasTeller(null)
      setKasTellerSaldoNol(false)
      message.error(err instanceof Error ? err.message : 'Gagal memuat saldo kas teller')
    }
  }

  const loadSaldoKasKasanah = async () => {
    try {
      const res = await fetchKasKasanahSaldo()
      setSaldoKasKasanah(res.saldo)
      setKasKasanahSaldoNol(res.transaksiSaldoNol === true)
    } catch (err) {
      setSaldoKasKasanah(null)
      setKasKasanahSaldoNol(false)
      message.error(err instanceof Error ? err.message : 'Gagal memuat saldo kas kasanah')
    }
  }

  const loadVault = async () => {
    try {
      const res = await fetchKasKasanahVault()
      setVaultCabang(res.kodeCabang)
      setPendingOtor(res.pendingOtorKasKasanah)
      setVaultPecahan(res.pecahan)
      setQtyById((prev) => {
        const next: Record<number, number> = {}
        for (const row of res.pecahan) {
          next[row.denominasiId] = prev[row.denominasiId] ?? 0
        }
        return next
      })
    } catch (err) {
      setVaultCabang(null)
      setPendingOtor(false)
      setVaultPecahan([])
      message.error(err instanceof Error ? err.message : 'Gagal memuat vault Kas Kasanah')
    }
  }

  const loadBothSaldos = async () => {
    await Promise.all([loadSaldoKasTeller(), loadSaldoKasKasanah(), loadVault()])
  }

  const reloadHistori = useCallback(async () => {
    setHistori(await listKasKasanahHistori())
  }, [])

  useEffect(() => {
    void loadBothSaldos()
    void reloadHistori()
    // eslint-disable-next-line react-hooks/exhaustive-deps -- mount once
  }, [reloadHistori])

  const buildItems = () =>
    vaultPecahan
      .map((row) => ({
        denominasiId: row.denominasiId,
        qty: qtyById[row.denominasiId] ?? 0,
      }))
      .filter((row) => row.qty > 0)

  const clearFormQty = () => {
    setQtyById((prev) => {
      const next: Record<number, number> = {}
      for (const id of Object.keys(prev)) {
        next[Number(id)] = 0
      }
      return next
    })
    setInvalidPecahanIds([])
    setDenominasiWarning(false)
    form.setFieldsValue({ keterangan: undefined })
  }

  const refreshAfterPost = async () => {
    await reloadHistori()
    clearFormQty()
    await loadBothSaldos()
  }

  const offerPrintIfPosted = (
    status: string,
    header: PrintValidasiHeader | null | undefined,
  ) => {
    if (status !== 'POSTED') {
      printValidasi.discard()
      return
    }
    if (!header) {
      printValidasi.discard()
      message.error('Header cetak validasi gagal disusun. Transaksi tetap berhasil.')
      return
    }
    printValidasi.offer(header)
  }

  const markPenerimaanInvalid = (items: { denominasiId: number; qty: number }[]): boolean => {
    const vaultMap = new Map(vaultPecahan.map((row) => [row.denominasiId, row.qty]))
    const kurang = items
      .filter((item) => item.qty > (vaultMap.get(item.denominasiId) ?? 0))
      .map((item) => item.denominasiId)
    if (kurang.length > 0) {
      setInvalidPecahanIds(kurang)
      setDenominasiWarning(true)
      message.error('Jumlah denominasi tidak valid')
      return false
    }
    setInvalidPecahanIds([])
    setDenominasiWarning(false)
    return true
  }

  const assertSaldoCukup = (jenis: 'PENERIMAAN' | 'PENGEMBALIAN', n: number): boolean => {
    if (jenis === 'PENERIMAAN') {
      if (!kasKasanahSaldoNol && n > 0 && saldoKasKasanah != null && n > saldoKasKasanah) {
        message.error('Saldo kas kasanah tidak mencukupi')
        return false
      }
      return true
    }
    if (!kasTellerSaldoNol && n > 0 && saldoKasTeller != null && n > saldoKasTeller) {
      message.error('Saldo kas teller anda tidak mencukupi')
      return false
    }
    return true
  }

  const openOtorWindow = async (
    jenis: 'PENERIMAAN' | 'PENGEMBALIAN',
    values: PendingValues,
  ) => {
    if (!assertSaldoCukup(jenis, values.nominal)) return
    try {
      const list = await listKandidat('OTOR_TRANSAKSI', values.nominal, 'KAS_KASANAH')
      setKandidat(list)
      setPendingJenis(jenis)
      setPendingValues(values)
      setOtorOpen(true)
      if (list.length === 0) {
        message.warning('Tidak ada tukang otor dengan limit mencukupi.')
      } else {
        message.info('Nominal melebihi limit transaksi. Pilih tukang otor.')
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat kandidat otor')
    }
  }

  const submitJenis = async (jenis: 'PENERIMAAN' | 'PENGEMBALIAN') => {
    const values = await form.validateFields()
    const items = buildItems()
    if (items.length === 0) {
      message.error('Minimal satu pecahan dengan qty lebih dari 0.')
      return
    }
    if (pendingOtor) {
      message.error(
        'Cabang ini memiliki otorisasi Kas Kasanah yang masih menunggu. Transaksi Kas Kasanah baru tidak dapat dilakukan.',
      )
      return
    }
    if (stokTidakKlop) {
      message.error('Total denominasi harus sama dengan saldo Kas Kasanah.')
      return
    }
    if (jenis === 'PENERIMAAN' && !markPenerimaanInvalid(items)) {
      return
    }
    setInvalidPecahanIds([])
    setDenominasiWarning(false)
    if (!assertSaldoCukup(jenis, nominal)) return

    const pending: PendingValues = {
      keterangan: values.keterangan.trim(),
      items,
      nominal,
    }
    printValidasi.discard()
    if (needsOtor(limitKasKasanah, nominal)) {
      await openOtorWindow(jenis, pending)
      return
    }
    setSaving(true)
    try {
      const res = await createKasKasanah({
        jenis,
        items,
        keterangan: pending.keterangan,
      })
      message.success(res.message)
      offerPrintIfPosted(res.status, res.printValidasi)
      await refreshAfterPost()
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Gagal menyimpan Kas Kasanah'
      if (msg === 'Jumlah denominasi tidak valid' && jenis === 'PENERIMAAN') {
        const vaultMap = new Map(vaultPecahan.map((row) => [row.denominasiId, row.qty]))
        setInvalidPecahanIds(
          items
            .filter((item) => item.qty > (vaultMap.get(item.denominasiId) ?? 0))
            .map((item) => item.denominasiId),
        )
        setDenominasiWarning(true)
      }
      message.error(msg)
    } finally {
      setSaving(false)
    }
  }

  const submitWithOtor = async (
    jalur: 'REMOTE' | 'MEJA',
    v: OtorisasiRequestSubmitValues,
  ) => {
    if (!pendingValues || !pendingJenis) return
    printValidasi.discard()
    try {
      setSaving(true)
      const res = await createKasKasanah({
        jenis: pendingJenis,
        items: pendingValues.items,
        keterangan: pendingValues.keterangan,
        assigneeUserId: v.assigneeUserId,
        jalur,
        password: v.password,
      })
      message.success(res.message)
      setOtorOpen(false)
      setPendingValues(null)
      setPendingJenis(null)
      offerPrintIfPosted(res.status, res.printValidasi)
      if (res.status === 'POSTED') {
        await refreshAfterPost()
      } else {
        clearFormQty()
        await loadVault()
      }
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const inputColumns: ColumnsType<KasKasanahVaultPecahan> = [
    {
      title: 'Pecahan',
      dataIndex: 'nilai',
      width: 160,
      render: (nilai: number) => formatRp(nilai),
    },
    {
      title: 'Qty',
      dataIndex: 'qty',
      width: 140,
      render: (_, row) => (
        <InputNumber
          min={0}
          precision={0}
          disabled={pendingOtor || saving || stokTidakKlop}
          status={invalidPecahanIds.includes(row.denominasiId) ? 'error' : undefined}
          value={qtyById[row.denominasiId] ?? 0}
          onChange={(v) => {
            setInvalidPecahanIds((prev) => prev.filter((id) => id !== row.denominasiId))
            setDenominasiWarning(false)
            setQtyById((prev) => ({
              ...prev,
              [row.denominasiId]: v == null ? 0 : Math.max(0, Math.trunc(Number(v))),
            }))
          }}
        />
      ),
    },
    {
      title: 'Subtotal',
      key: 'subtotal',
      width: 160,
      align: 'right',
      render: (_, row) => formatRp(row.nilai * (qtyById[row.denominasiId] ?? 0)),
    },
  ]

  const vaultRefColumns: ColumnsType<KasKasanahVaultPecahan> = [
    {
      title: 'Pecahan',
      dataIndex: 'nilai',
      width: 160,
      render: (nilai: number) => formatRp(nilai),
    },
    {
      title: 'Qty vault',
      dataIndex: 'qty',
      width: 120,
      align: 'right',
    },
    {
      title: 'Nilai',
      key: 'nilaiVault',
      width: 160,
      align: 'right',
      render: (_, row) => formatRp(row.nilai * row.qty),
    },
  ]

  const historiColumns: ColumnsType<TransaksiKasKasanah> = [
    { title: 'Tanggal', dataIndex: 'tanggalTransaksi', width: 120 },
    {
      title: 'Jenis',
      dataIndex: 'jenis',
      width: 130,
      render: (v: string) => jenisLabel(v),
    },
    {
      title: 'Kode XX',
      dataIndex: 'txnCode',
      width: 80,
    },
    {
      title: 'Nominal',
      dataIndex: 'nominal',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    { title: 'Status', dataIndex: 'status', width: 100 },
    { title: 'Keterangan', dataIndex: 'keterangan' },
  ]

  const blockTrx = pendingOtor || stokTidakKlop

  return (
    <div>
      <div
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'baseline',
          gap: 16,
          flexWrap: 'wrap',
          marginBottom: 8,
        }}
      >
        <Title level={3} style={{ marginTop: 0, marginBottom: 0 }}>
          Transaksi Kas Kasanah
        </Title>
        <TransaksiSaldoStrip
          items={[
            {
              key: 'kas-teller',
              label: 'Saldo Kas Teller',
              saldo: saldoKasTeller,
              tone: insufficientPengembalian ? 'danger' : 'default',
            },
            {
              key: 'kas-kasanah',
              label: 'Saldo Kas Kasanah',
              saldo: saldoKasKasanah,
              tone: insufficientPenerimaan ? 'danger' : 'default',
            },
          ]}
        />
      </div>
      <Paragraph type="secondary">
        Mutasi antara Kas Kasanah cabang Anda dan Kas Teller. Nominal dihitung dari pecahan.
        Penerimaan: Dr Kas Teller / Cr Kas Kasanah. Pengembalian: sebaliknya. Limit Kas Kasanah
        Anda:{' '}
        {limitKasKasanah == null ? 'kosong (semua wajib otor)' : formatRp(limitKasKasanah)}
      </Paragraph>

      {pendingOtor && (
        <Alert
          type="error"
          showIcon
          style={{ marginBottom: 16 }}
          message="Cabang ini memiliki otorisasi Kas Kasanah yang masih menunggu. Transaksi Kas Kasanah baru tidak dapat dilakukan."
        />
      )}

      {stokTidakKlop && !pendingOtor && (
        <Alert
          type="error"
          showIcon
          style={{ marginBottom: 16 }}
          message="Total denominasi harus sama dengan saldo Kas Kasanah. Lakukan Set Denominasi di Master Transaksi terlebih dahulu."
        />
      )}

      <Form form={form} layout="vertical" style={{ maxWidth: 640 }}>
        <Table
          rowKey="denominasiId"
          size="small"
          pagination={false}
          columns={inputColumns}
          dataSource={vaultPecahan}
          style={{ marginBottom: 16 }}
          locale={{ emptyText: 'Belum ada pecahan denominasi. Atur di Master Transaksi → Denominasi.' }}
          onRow={(row) =>
            invalidPecahanIds.includes(row.denominasiId)
              ? { style: { background: '#fff2f0' } }
              : {}
          }
        />

        <div style={{ marginBottom: 16 }}>
          <Text>
            Nominal: <Text strong>{formatRp(nominal)}</Text>
          </Text>
        </div>

        {denominasiWarning && (
          <Alert
            type="error"
            showIcon
            style={{ marginBottom: 16 }}
            message="Jumlah denominasi tidak valid"
          />
        )}

        <Form.Item
          name="keterangan"
          label="Keterangan"
          rules={[{ required: true, message: 'Keterangan wajib diisi' }]}
          extra="Keterangan transaksi (input Anda). Keterangan sistem dibuat otomatis di jurnal."
        >
          <Input.TextArea rows={2} maxLength={1000} disabled={blockTrx} />
        </Form.Item>

        {insufficientPenerimaan && !insufficientPengembalian && (
          <Alert
            type="warning"
            showIcon
            style={{ marginBottom: 16 }}
            message="Hanya dapat transaksi pengembalian ke kas kasanah"
          />
        )}
        {!insufficientPenerimaan && insufficientPengembalian && (
          <Alert
            type="warning"
            showIcon
            style={{ marginBottom: 16 }}
            message="Hanya dapat transaksi penerimaan dari kas kasanah"
          />
        )}
        {insufficientPenerimaan && insufficientPengembalian && (
          <Alert
            type="error"
            showIcon
            style={{ marginBottom: 16 }}
            message="Tidak dapat transaksi pengembalian/penerimaan karena kas teller dan kas kasanah tidak cukup"
          />
        )}

        <Space wrap>
          <Button
            type="primary"
            loading={saving}
            disabled={blockTrx || insufficientPenerimaan || nominal <= 0}
            onClick={() => void submitJenis('PENERIMAAN')}
          >
            Penerimaan
          </Button>
          <Button
            type="primary"
            loading={saving}
            disabled={blockTrx || insufficientPengembalian || nominal <= 0}
            onClick={() => void submitJenis('PENGEMBALIAN')}
          >
            Pengembalian
          </Button>
          {printValidasi.canPrint && !printValidasi.modalOpen && (
            <Button onClick={printValidasi.reopen}>Cetak validasi</Button>
          )}
        </Space>
      </Form>

      <Title level={5} style={{ marginTop: 24 }}>
        Referensi vault cabang {vaultCabang ?? '—'}
      </Title>
      <Paragraph type="secondary" style={{ marginBottom: 8 }}>
        Qty Kas Kasanah home cabang Anda. Tidak menampilkan vault cabang lain.
      </Paragraph>
      <Table
        rowKey="denominasiId"
        size="small"
        pagination={false}
        columns={vaultRefColumns}
        dataSource={vaultPecahan}
        style={{ maxWidth: 480, marginBottom: 8 }}
        locale={{ emptyText: 'Belum ada pecahan.' }}
        summary={() => (
          <Table.Summary.Row>
            <Table.Summary.Cell index={0}>Total</Table.Summary.Cell>
            <Table.Summary.Cell index={1} />
            <Table.Summary.Cell index={2} align="right">
              {formatRp(vaultTotal)}
            </Table.Summary.Cell>
          </Table.Summary.Row>
        )}
      />

      <Title level={5} style={{ marginTop: 32 }}>
        Histori Kas Kasanah hari ini
      </Title>
      <Table
        rowKey="id"
        size="small"
        pagination={{ pageSize: 8 }}
        columns={historiColumns}
        dataSource={histori}
        scroll={{ x: 720 }}
      />

      <OtorisasiRequestModal
        title={`Window otor — Kas Kasanah ${pendingJenis ? jenisLabel(pendingJenis) : ''}`.trim()}
        open={otorOpen}
        onCancel={() => setOtorOpen(false)}
        kandidat={kandidat}
        loading={saving}
        assigneePlaceholder="User ber-hak otorisasi transaksi + limit Kas Kasanah ≥ nominal"
        onRemote={(v) => void submitWithOtor('REMOTE', v)}
        onMeja={(v) => void submitWithOtor('MEJA', v)}
      >
        <Paragraph type="secondary">
          Nominal: {pendingValues ? formatRp(pendingValues.nominal) : '-'}
        </Paragraph>
      </OtorisasiRequestModal>

      <PrintValidasiModal
        open={printValidasi.modalOpen}
        header={printValidasi.header}
        onNanti={printValidasi.onNanti}
        onPrinted={printValidasi.onPrinted}
      />
    </div>
  )
}
