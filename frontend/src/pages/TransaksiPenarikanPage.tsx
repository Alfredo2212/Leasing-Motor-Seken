import { useEffect, useState } from 'react'
import {
  Alert,
  App,
  Button,
  Form,
  Input,
  InputNumber,
  Modal,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useAuth } from '../auth/AuthContext'
import type { KreditListItem } from '../api/kredit'
import { listKandidat, type OtorisasiKandidat } from '../api/otorisasi'
import {
  createPenarikan,
  fetchCoaSaldo,
  fetchKasTellerSaldo,
  listPenarikanBankOptions,
  listPenarikanByLoan,
  lookupRekeningPenarikan,
  type TransaksiRekeningLookup,
  type TransaksiWithdrawal,
} from '../api/transaksi'
import { LongLabelSelect } from '../components/form/LongLabelSelect'
import { RekeningKreditSearchInput } from '../components/form/RekeningKreditSearchInput'
import { TransaksiSaldoStrip } from '../components/transaksi/TransaksiSaldoStrip'
import journalDenseStyles from '../components/table/journalDenseTable.module.css'
import { formatRp } from '../utils/formatMoney'

const { Title, Paragraph, Text } = Typography

type FormValues = {
  nomorRekeningKredit: string
  nominal: number
  keterangan: string
  coaBankLeafId?: number | null
}

type OtorForm = {
  assigneeUserId?: number
  password?: string
}

function needsOtor(limitPenarikan: number | null | undefined, nominal: number): boolean {
  if (limitPenarikan == null) return true
  return nominal > limitPenarikan
}

function resolveMetode(coaBankLeafId: number | null | undefined): 'TUNAI' | 'NON_TUNAI' {
  return coaBankLeafId != null ? 'NON_TUNAI' : 'TUNAI'
}

function metodeLabel(metode: string) {
  if (metode === 'TRANSFER' || metode === 'NON_TUNAI') return 'NON TUNAI'
  return metode
}

export function TransaksiPenarikanPage() {
  const { message } = App.useApp()
  const { user } = useAuth()
  const [lookup, setLookup] = useState<TransaksiRekeningLookup | null>(null)
  const [histori, setHistori] = useState<TransaksiWithdrawal[]>([])
  const [looking, setLooking] = useState(false)
  const [saving, setSaving] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [pendingValues, setPendingValues] = useState<FormValues | null>(null)
  const [form] = Form.useForm<FormValues>()
  const [otorForm] = Form.useForm<OtorForm>()
  const [bankOptions, setBankOptions] = useState<{ value: number; label: string }[]>([])
  const [bankLoadError, setBankLoadError] = useState<string | null>(null)
  const [saldoKasTeller, setSaldoKasTeller] = useState<number | null>(null)
  const [kasTellerSaldoNol, setKasTellerSaldoNol] = useState(false)
  const [hasKasTeller, setHasKasTeller] = useState(true)
  const [saldoGiro, setSaldoGiro] = useState<number | null>(null)
  const [giroSaldoNol, setGiroSaldoNol] = useState(false)
  const [namaGiro, setNamaGiro] = useState<string | null>(null)
  const [loadingGiro, setLoadingGiro] = useState(false)
  const coaBankLeafId = Form.useWatch('coaBankLeafId', form)
  const nominalWatch = Form.useWatch('nominal', form)
  const metode = resolveMetode(coaBankLeafId)
  const nominal = typeof nominalWatch === 'number' ? nominalWatch : 0
  const missingKasTeller = metode === 'TUNAI' && !hasKasTeller
  const insufficientTunai =
    metode === 'TUNAI' &&
    hasKasTeller &&
    !kasTellerSaldoNol &&
    nominal > 0 &&
    saldoKasTeller != null &&
    nominal > saldoKasTeller
  const insufficientGiro =
    metode === 'NON_TUNAI' &&
    !giroSaldoNol &&
    nominal > 0 &&
    saldoGiro != null &&
    nominal > saldoGiro
  const insufficient = missingKasTeller || insufficientTunai || insufficientGiro

  const limitPenarikan = user?.limits?.limitPenarikan ?? null

  const loadSaldoKasTeller = async () => {
    try {
      const res = await fetchKasTellerSaldo()
      if (res.coaId == null) {
        setHasKasTeller(false)
        setSaldoKasTeller(null)
        setKasTellerSaldoNol(false)
      } else {
        setHasKasTeller(true)
        setSaldoKasTeller(res.saldo)
        setKasTellerSaldoNol(res.transaksiSaldoNol === true)
      }
    } catch (err) {
      setHasKasTeller(false)
      setSaldoKasTeller(null)
      setKasTellerSaldoNol(false)
      message.error(err instanceof Error ? err.message : 'Gagal memuat saldo kas teller')
    }
  }

  const loadSaldoGiro = async (coaId: number) => {
    setLoadingGiro(true)
    try {
      const res = await fetchCoaSaldo(coaId)
      setSaldoGiro(res.saldo)
      setGiroSaldoNol(res.transaksiSaldoNol === true)
      setNamaGiro(res.nama ?? res.kode ?? `COA #${coaId}`)
    } catch (err) {
      setSaldoGiro(null)
      setGiroSaldoNol(false)
      setNamaGiro(null)
      message.error(err instanceof Error ? err.message : 'Gagal memuat saldo giro')
    } finally {
      setLoadingGiro(false)
    }
  }

  const clearSaldoGiro = () => {
    setSaldoGiro(null)
    setGiroSaldoNol(false)
    setNamaGiro(null)
    setLoadingGiro(false)
  }

  const assertSaldoCukup = (values: FormValues): boolean => {
    const m = resolveMetode(values.coaBankLeafId)
    if (m === 'TUNAI' && !hasKasTeller) {
      message.error('Tidak ada Kas Teller')
      return false
    }
    if (
      m === 'TUNAI' &&
      !kasTellerSaldoNol &&
      values.nominal > 0 &&
      saldoKasTeller != null &&
      values.nominal > saldoKasTeller
    ) {
      message.error('Saldo kas teller anda tidak mencukupi')
      return false
    }
    if (
      m === 'NON_TUNAI' &&
      !giroSaldoNol &&
      values.nominal > 0 &&
      saldoGiro != null &&
      values.nominal > saldoGiro
    ) {
      message.error('Saldo giro tidak mencukupi')
      return false
    }
    return true
  }

  useEffect(() => {
    void loadSaldoKasTeller()
    void (async () => {
      try {
        const list = await listPenarikanBankOptions()
        setBankOptions(list.map((b) => ({ value: b.id, label: `${b.kode} — ${b.nama}` })))
        setBankLoadError(list.length === 0 ? 'COA Belum diatur' : null)
      } catch (err) {
        setBankOptions([])
        setBankLoadError(err instanceof Error ? err.message : 'COA Belum diatur')
      }
    })()
    // eslint-disable-next-line react-hooks/exhaustive-deps -- mount once
  }, [])

  useEffect(() => {
    if (coaBankLeafId == null) {
      clearSaldoGiro()
      return
    }
    void loadSaldoGiro(coaBankLeafId)
    // eslint-disable-next-line react-hooks/exhaustive-deps -- react to bank select only
  }, [coaBankLeafId])

  const doLookup = async (norekOverride?: string) => {
    const norek =
      (norekOverride ?? (form.getFieldValue('nomorRekeningKredit') as string | undefined))?.trim()
    if (!norek) {
      message.warning('Nomor rekening kredit wajib diisi')
      return
    }
    setLooking(true)
    try {
      const res = await lookupRekeningPenarikan(norek)
      setLookup(res)
      setHistori(await listPenarikanByLoan(res.loanContractId))
      form.setFieldsValue({ nomorRekeningKredit: res.nomorRekeningKredit })
    } catch (err) {
      setLookup(null)
      setHistori([])
      message.error(err instanceof Error ? err.message : 'Gagal lookup')
    } finally {
      setLooking(false)
    }
  }

  const onRekeningPicked = async (item: KreditListItem) => {
    const norek = item.nomorRekeningKredit?.trim()
    if (!norek) {
      message.warning('Rekening tidak memiliki nomor rekening kredit')
      return
    }
    form.setFieldsValue({ nomorRekeningKredit: norek })
    await doLookup(norek)
  }

  const onRekeningCleared = () => {
    setLookup(null)
    setHistori([])
  }

  const refreshAfterPost = async (norek: string) => {
    const refreshed = await lookupRekeningPenarikan(norek)
    setLookup(refreshed)
    setHistori(await listPenarikanByLoan(refreshed.loanContractId))
    form.setFieldsValue({ nominal: undefined, keterangan: undefined, coaBankLeafId: undefined })
    clearSaldoGiro()
    // Strip kembali ke Kas Teller setelah clear bank; refresh saldo teller.
    await loadSaldoKasTeller()
  }

  const openOtorWindow = async (values: FormValues) => {
    if (!assertSaldoCukup(values)) return
    try {
      const list = await listKandidat('OTOR_TRANSAKSI', values.nominal, 'PENARIKAN')
      setKandidat(list)
      setPendingValues(values)
      otorForm.resetFields()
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

  const onSubmit = async () => {
    const values = await form.validateFields()
    if (!lookup) {
      message.warning('Lookup rekening dulu sebelum tarik')
      return
    }
    if (values.nominal > lookup.saldoTitipan) {
      message.error(
        `Saldo titipan tidak mencukupi. Saldo: ${formatRp(lookup.saldoTitipan)}, nominal: ${formatRp(values.nominal)}.`,
      )
      return
    }
    if (!assertSaldoCukup(values)) return
    if (needsOtor(limitPenarikan, values.nominal)) {
      await openOtorWindow(values)
      return
    }
    const m = resolveMetode(values.coaBankLeafId)
    setSaving(true)
    try {
      const res = await createPenarikan({
        nomorRekeningKredit: lookup.nomorRekeningKredit,
        nominal: values.nominal,
        metode: m,
        keterangan: values.keterangan.trim(),
        coaBankLeafId: m === 'NON_TUNAI' ? values.coaBankLeafId : null,
      })
      message.success(res.message)
      await refreshAfterPost(lookup.nomorRekeningKredit)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal penarikan')
    } finally {
      setSaving(false)
    }
  }

  const submitWithOtor = async (jalur: 'REMOTE' | 'MEJA') => {
    if (!lookup || !pendingValues) return
    if (!assertSaldoCukup(pendingValues)) return
    try {
      const fields =
        jalur === 'MEJA' ? (['assigneeUserId', 'password'] as const) : (['assigneeUserId'] as const)
      const v = await otorForm.validateFields([...fields])
      const m = resolveMetode(pendingValues.coaBankLeafId)
      setSaving(true)
      const res = await createPenarikan({
        nomorRekeningKredit: lookup.nomorRekeningKredit,
        nominal: pendingValues.nominal,
        metode: m,
        keterangan: pendingValues.keterangan.trim(),
        coaBankLeafId: m === 'NON_TUNAI' ? pendingValues.coaBankLeafId : null,
        assigneeUserId: v.assigneeUserId,
        jalur,
        password: v.password,
      })
      message.success(res.message)
      setOtorOpen(false)
      setPendingValues(null)
      if (res.status === 'POSTED') {
        await refreshAfterPost(lookup.nomorRekeningKredit)
      } else {
        form.setFieldsValue({
          nominal: undefined,
          keterangan: undefined,
          coaBankLeafId: undefined,
        })
        clearSaldoGiro()
      }
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const columns: ColumnsType<TransaksiWithdrawal> = [
    { title: 'Tanggal', dataIndex: 'tanggalTarik', width: 120 },
    {
      title: 'Metode',
      dataIndex: 'metode',
      width: 110,
      render: (v: string) => metodeLabel(v),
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

  const stripItems =
    metode === 'NON_TUNAI'
      ? [
          {
            key: 'giro',
            label: namaGiro ?? 'Saldo Giro',
            saldo: saldoGiro,
            loading: loadingGiro,
            tone: insufficientGiro ? ('danger' as const) : ('default' as const),
          },
        ]
      : [
          {
            key: 'kas-teller',
            label: hasKasTeller ? 'Saldo Kas Teller' : 'Tidak ada Kas Teller',
            saldo: saldoKasTeller,
            tone:
              missingKasTeller || insufficientTunai
                ? ('danger' as const)
                : ('default' as const),
          },
        ]

  const alertMessage = missingKasTeller
    ? 'Tidak ada Kas Teller'
    : insufficientTunai
      ? 'Saldo kas teller anda tidak mencukupi'
      : insufficientGiro
        ? 'Saldo giro tidak mencukupi'
        : metode === 'TUNAI'
          ? 'Penarikan Tunai (Titipan Nasabah → Kas Teller)'
          : 'Penarikan Non Tunai'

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
          Transaksi Penarikan
        </Title>
        <TransaksiSaldoStrip items={stripItems} />
      </div>
      <Paragraph type="secondary">
        Lookup rekening → nominal. Kosongkan bank = Penarikan Tunai (Titipan → Kas Teller); pilih
        bank = Non Tunai. Limit Penarikan Anda:{' '}
        {limitPenarikan == null ? 'kosong (semua wajib otor)' : formatRp(limitPenarikan)}
      </Paragraph>

      <Form form={form} layout="vertical" style={{ maxWidth: 520 }}>
        <Form.Item
          name="nomorRekeningKredit"
          label="Nomor rekening kredit"
          extra="Cari no. rekening / nama / CIF (min. 4 karakter)."
          rules={[{ required: true, message: 'Nomor rekening kredit wajib diisi' }]}
        >
          <RekeningKreditSearchInput
            loading={looking}
            activeOnly
            onPicked={(item) => void onRekeningPicked(item)}
            onCleared={onRekeningCleared}
          />
        </Form.Item>

        {lookup && (
          <Alert
            type="info"
            showIcon
            style={{ marginBottom: 16 }}
            message={
              <div>
                <div>
                  Nasabah: {lookup.debtorCif ?? '-'} — {lookup.debtorNama ?? '-'}
                </div>
                <div>
                  Kontrak: {lookup.nomorKontrak ?? '-'} / {lookup.noReferensiInternal} [
                  {lookup.status}]
                </div>
                <div>
                  <Text strong>Saldo titipan: {formatRp(lookup.saldoTitipan)}</Text>
                </div>
                <div>Tanggal sistem: {lookup.tanggalSistem} (auto, read-only)</div>
              </div>
            }
          />
        )}

        <Form.Item
          name="nominal"
          label="Nominal"
          rules={[{ required: true, message: 'Nominal wajib diisi' }]}
        >
          <InputNumber style={{ width: '100%' }} min={0.01} step={1000} />
        </Form.Item>

        <Form.Item
          name="coaBankLeafId"
          label="COA bank (opsional)"
          extra={
            bankLoadError
              ? bankLoadError
              : 'Kosong = Tunai (Kas Teller). Terisi = Non Tunai (leaf dari Tabungan/Giro/Deposito).'
          }
          validateStatus={bankLoadError ? 'warning' : undefined}
        >
          <LongLabelSelect
            allowClear
            showSearch
            optionFilterProp="label"
            options={bankOptions}
            placeholder="Kosongkan untuk penarikan tunai"
            disabled={bankOptions.length === 0}
          />
        </Form.Item>

        <Alert
          type={insufficient ? 'error' : metode === 'TUNAI' ? 'success' : 'info'}
          showIcon
          style={{ marginBottom: 16 }}
          message={alertMessage}
        />

        <Form.Item
          name="keterangan"
          label="Keterangan"
          rules={[{ required: true, message: 'Keterangan wajib diisi' }]}
        >
          <Input.TextArea rows={2} maxLength={1000} />
        </Form.Item>

        <Button
          type="primary"
          loading={saving}
          disabled={insufficient}
          onClick={() => void onSubmit()}
        >
          Tarik
        </Button>
      </Form>

      {lookup && (
        <>
          <Title level={5} style={{ marginTop: 32 }}>
            Histori penarikan
          </Title>
          <Table
            rowKey="id"
            size="small"
            pagination={{ pageSize: 8 }}
            columns={columns}
            dataSource={histori}
            scroll={{ x: 680 }}
          />
        </>
      )}

      <Modal
        title="Window otor — Penarikan overlimit"
        open={otorOpen}
        onCancel={() => setOtorOpen(false)}
        footer={null}
        destroyOnClose
      >
        <Paragraph type="secondary">
          Nominal: {pendingValues ? formatRp(pendingValues.nominal) : '-'} ·{' '}
          {pendingValues ? resolveMetode(pendingValues.coaBankLeafId) : ''}
        </Paragraph>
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
                  : 'User ber-hak otorisasi transaksi + limit penarikan ≥ nominal'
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
