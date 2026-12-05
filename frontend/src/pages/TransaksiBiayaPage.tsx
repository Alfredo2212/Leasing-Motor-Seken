import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  Alert,
  App,
  Button,
  Divider,
  Form,
  Input,
  InputNumber,
  Modal,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useAuth } from '../auth/AuthContext'
import { listKandidat, type OtorisasiKandidat } from '../api/otorisasi'
import { type KreditListItem } from '../api/kredit'
import {
  createBiaya,
  fetchCoaSaldo,
  fetchKasTellerSaldo,
  listBiayaBankOptions,
  listBiayaHistori,
  listBiayaSumberOptions,
  lookupRekeningBiaya,
  type TransaksiExpense,
  type TransaksiRekeningLookup,
} from '../api/transaksi'
import { listMasterCabang, type MasterCabang } from '../api/masterCabang'
import { LongLabelSelect } from '../components/form/LongLabelSelect'
import { RekeningKreditSearchInput } from '../components/form/RekeningKreditSearchInput'
import { TransaksiSaldoStrip } from '../components/transaksi/TransaksiSaldoStrip'
import { wouldGoNegative } from '../utils/coaSaldoNature'
import journalDenseStyles from '../components/table/journalDenseTable.module.css'
import { formatRp } from '../utils/formatMoney'

const { Title, Paragraph, Text } = Typography

type FormValues = {
  nomorRekeningKredit?: string
  coaBankLeafId?: number | null
  coaSumberId?: number
  kodeCabang?: string
  nominal: number
  keterangan: string
}

type OtorForm = {
  assigneeUserId?: number
  password?: string
}

function needsOtor(limit: number | null | undefined, nominal: number): boolean {
  if (limit == null) return true
  return nominal > limit
}

function resolveChannel(
  norek: string | null | undefined,
  coaBankLeafId: number | null | undefined,
): 'TITIPAN' | 'TUNAI' | 'NON_TUNAI' {
  const hasNorek = !!(norek && norek.trim())
  const hasBank = coaBankLeafId != null
  if (hasNorek) return 'TITIPAN'
  if (hasBank) return 'NON_TUNAI'
  return 'TUNAI'
}

function channelLabel(channel: 'TITIPAN' | 'TUNAI' | 'NON_TUNAI') {
  switch (channel) {
    case 'TITIPAN':
      return 'Biaya via Titipan Nasabah'
    case 'NON_TUNAI':
      return 'Biaya Non Tunai'
    default:
      return 'Biaya Tunai'
  }
}

function channelHistoriLabel(channel: string) {
  if (channel === 'TITIPAN') return 'Titipan'
  if (channel === 'NON_TUNAI') return 'Non Tunai'
  return 'Tunai'
}

export function TransaksiBiayaPage() {
  const { message } = App.useApp()
  const { user } = useAuth()
  const [lookup, setLookup] = useState<TransaksiRekeningLookup | null>(null)
  const [histori, setHistori] = useState<TransaksiExpense[]>([])
  const [looking, setLooking] = useState(false)
  const [saving, setSaving] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [pendingValues, setPendingValues] = useState<FormValues | null>(null)
  const [form] = Form.useForm<FormValues>()
  const [otorForm] = Form.useForm<OtorForm>()
  const [bankOptions, setBankOptions] = useState<{ value: number; label: string }[]>([])
  const [bankLoadError, setBankLoadError] = useState<string | null>(null)
  const [sumberOptions, setSumberOptions] = useState<{ value: number; label: string }[]>([])
  const [sumberLoading, setSumberLoading] = useState(false)
  const [saldoKasTeller, setSaldoKasTeller] = useState<number | null>(null)
  const [kasTellerSaldoNol, setKasTellerSaldoNol] = useState(false)
  const [hasKasTeller, setHasKasTeller] = useState(true)
  const [saldoGiro, setSaldoGiro] = useState<number | null>(null)
  const [giroSaldoNol, setGiroSaldoNol] = useState(false)
  const [namaGiro, setNamaGiro] = useState<string | null>(null)
  const [kodeGiro, setKodeGiro] = useState<string | null>(null)
  const [loadingGiro, setLoadingGiro] = useState(false)
  const [saldoSumber, setSaldoSumber] = useState<number | null>(null)
  const [sumberSaldoNol, setSumberSaldoNol] = useState(false)
  const [namaSumber, setNamaSumber] = useState<string | null>(null)
  const [kodeSumber, setKodeSumber] = useState<string | null>(null)
  const [loadingSumberSaldo, setLoadingSumberSaldo] = useState(false)
  const [cabangList, setCabangList] = useState<MasterCabang[]>([])

  const defaultKodeCabang = (user?.homeBranch?.trim() || '001') as string
  const cabangBiayaOptions = useMemo(() => {
    const aktif = cabangList.filter((c) => c.aktif)
    const current = form.getFieldValue('kodeCabang') as string | undefined
    const opts = aktif.map((c) => ({
      value: c.kodeCabang,
      label: c.nama?.trim() ? `${c.kodeCabang} — ${c.nama}` : c.kodeCabang,
    }))
    if (current && !opts.some((o) => o.value === current)) {
      const row = cabangList.find((c) => c.kodeCabang === current)
      opts.unshift({
        value: current,
        label: `${current} — ${row?.nama?.trim() || '(nonaktif)'}`,
      })
    }
    return opts
  }, [cabangList, form])

  const coaBankLeafId = Form.useWatch('coaBankLeafId', form)
  const norekWatch = Form.useWatch('nomorRekeningKredit', form)
  const nominalWatch = Form.useWatch('nominal', form)
  const coaSumberId = Form.useWatch('coaSumberId', form)
  const channel = resolveChannel(lookup?.nomorRekeningKredit ?? norekWatch, coaBankLeafId)
  const nominal = typeof nominalWatch === 'number' ? nominalWatch : 0
  const missingKasTeller = channel === 'TUNAI' && !hasKasTeller
  const insufficientTunai =
    channel === 'TUNAI' &&
    hasKasTeller &&
    !kasTellerSaldoNol &&
    nominal > 0 &&
    saldoKasTeller != null &&
    nominal > saldoKasTeller
  const insufficientGiro =
    channel === 'NON_TUNAI' &&
    !giroSaldoNol &&
    nominal > 0 &&
    saldoGiro != null &&
    nominal > saldoGiro
  const insufficientTitipan =
    channel === 'TITIPAN' &&
    lookup != null &&
    nominal > 0 &&
    nominal > lookup.saldoTitipan
  const insufficientSumber =
    coaSumberId != null &&
    !sumberSaldoNol &&
    nominal > 0 &&
    wouldGoNegative(saldoSumber, kodeSumber, nominal, 0)
  const insufficient =
    missingKasTeller ||
    insufficientTunai ||
    insufficientGiro ||
    insufficientTitipan ||
    insufficientSumber
  const limitBiaya = user?.limits?.limitBiaya ?? null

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
      setKodeGiro(res.kode)
    } catch (err) {
      setSaldoGiro(null)
      setGiroSaldoNol(false)
      setNamaGiro(null)
      setKodeGiro(null)
      message.error(err instanceof Error ? err.message : 'Gagal memuat saldo giro')
    } finally {
      setLoadingGiro(false)
    }
  }

  const clearSaldoGiro = () => {
    setSaldoGiro(null)
    setGiroSaldoNol(false)
    setNamaGiro(null)
    setKodeGiro(null)
    setLoadingGiro(false)
  }

  const loadSaldoSumber = async (coaId: number) => {
    setLoadingSumberSaldo(true)
    try {
      const res = await fetchCoaSaldo(coaId)
      setSaldoSumber(res.saldo)
      setSumberSaldoNol(res.transaksiSaldoNol === true)
      setNamaSumber(res.nama ?? res.kode ?? `COA #${coaId}`)
      setKodeSumber(res.kode)
    } catch (err) {
      setSaldoSumber(null)
      setSumberSaldoNol(false)
      setNamaSumber(null)
      setKodeSumber(null)
      message.error(err instanceof Error ? err.message : 'Gagal memuat saldo COA sumber')
    } finally {
      setLoadingSumberSaldo(false)
    }
  }

  const clearSaldoSumber = () => {
    setSaldoSumber(null)
    setSumberSaldoNol(false)
    setNamaSumber(null)
    setKodeSumber(null)
    setLoadingSumberSaldo(false)
  }

  const assertSaldoCukup = (values: FormValues): boolean => {
    const ch = resolveChannel(
      lookup?.nomorRekeningKredit ?? values.nomorRekeningKredit,
      values.coaBankLeafId,
    )
    if (ch === 'TUNAI' && !hasKasTeller) {
      message.error('Tidak ada Kas Teller')
      return false
    }
    if (
      ch === 'TUNAI' &&
      !kasTellerSaldoNol &&
      values.nominal > 0 &&
      saldoKasTeller != null &&
      values.nominal > saldoKasTeller
    ) {
      message.error('Saldo kas teller anda tidak mencukupi')
      return false
    }
    if (
      ch === 'NON_TUNAI' &&
      !giroSaldoNol &&
      values.nominal > 0 &&
      saldoGiro != null &&
      values.nominal > saldoGiro
    ) {
      message.error('Saldo giro tidak mencukupi')
      return false
    }
    if (
      ch === 'TITIPAN' &&
      lookup != null &&
      values.nominal > lookup.saldoTitipan
    ) {
      message.error(
        `Saldo titipan tidak mencukupi. Saldo: ${formatRp(lookup.saldoTitipan)}, nominal: ${formatRp(values.nominal)}.`,
      )
      return false
    }
    if (
      values.coaSumberId != null &&
      !sumberSaldoNol &&
      values.nominal > 0 &&
      wouldGoNegative(saldoSumber, kodeSumber, values.nominal, 0)
    ) {
      message.error(
        `Saldo ${namaSumber ?? 'COA sumber'} tidak mencukupi`,
      )
      return false
    }
    return true
  }

  const reloadHistori = useCallback(async (loanContractId?: number | null) => {
    setHistori(await listBiayaHistori(loanContractId ?? null))
  }, [])

  const reloadSumber = useCallback(async () => {
    setSumberLoading(true)
    try {
      const bankId = form.getFieldValue('coaBankLeafId') as number | null | undefined
      const list = await listBiayaSumberOptions({
        norek: lookup ? lookup.nomorRekeningKredit : null,
        coaBankLeafId: lookup ? null : (bankId ?? null),
      })
      setSumberOptions(list.map((b) => ({ value: b.id, label: `${b.kode} — ${b.nama}` })))
    } catch (err) {
      setSumberOptions([])
      message.error(err instanceof Error ? err.message : 'Gagal memuat sumber')
    } finally {
      setSumberLoading(false)
    }
  }, [form, lookup])

  useEffect(() => {
    void loadSaldoKasTeller()
    void (async () => {
      try {
        const list = await listBiayaBankOptions()
        setBankOptions(list.map((b) => ({ value: b.id, label: `${b.kode} — ${b.nama}` })))
        setBankLoadError(list.length === 0 ? 'COA Belum diatur' : null)
      } catch (err) {
        setBankOptions([])
        setBankLoadError(err instanceof Error ? err.message : 'COA Belum diatur')
      }
    })()
    void reloadHistori(null)
    void listMasterCabang()
      .then(setCabangList)
      .catch(() => undefined)
    form.setFieldsValue({ kodeCabang: defaultKodeCabang })
    // eslint-disable-next-line react-hooks/exhaustive-deps -- mount once
  }, [reloadHistori])

  useEffect(() => {
    void reloadSumber()
  }, [reloadSumber, coaBankLeafId, lookup])

  useEffect(() => {
    if (coaBankLeafId == null) {
      clearSaldoGiro()
      return
    }
    void loadSaldoGiro(coaBankLeafId)
    // eslint-disable-next-line react-hooks/exhaustive-deps -- react to bank select only
  }, [coaBankLeafId])

  useEffect(() => {
    if (coaSumberId == null) {
      clearSaldoSumber()
      return
    }
    void loadSaldoSumber(coaSumberId)
    // eslint-disable-next-line react-hooks/exhaustive-deps -- react to sumber select only
  }, [coaSumberId])

  const doLookup = async (norekOverride?: string) => {
    const norek =
      (norekOverride ?? (form.getFieldValue('nomorRekeningKredit') as string | undefined))?.trim()
    if (!norek) {
      message.warning('Nomor rekening kredit wajib diisi untuk penempatan titipan')
      return
    }
    setLooking(true)
    try {
      const res = await lookupRekeningBiaya(norek)
      setLookup(res)
      form.setFieldsValue({
        nomorRekeningKredit: res.nomorRekeningKredit,
        coaBankLeafId: undefined,
        coaSumberId: undefined,
      })
      await reloadHistori(res.loanContractId)
    } catch (err) {
      setLookup(null)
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

  const clearTitipanPenempatan = () => {
    setLookup(null)
    form.setFieldsValue({ nomorRekeningKredit: undefined, coaSumberId: undefined })
    void reloadHistori(null)
  }

  const onBankChange = (v: number | null | undefined) => {
    if (v != null) {
      setLookup(null)
      form.setFieldsValue({
        nomorRekeningKredit: undefined,
        coaBankLeafId: v,
        coaSumberId: undefined,
      })
      void reloadHistori(null)
    } else {
      form.setFieldsValue({ coaBankLeafId: undefined, coaSumberId: undefined })
    }
  }

  const refreshAfterPost = async () => {
    if (lookup) {
      const refreshed = await lookupRekeningBiaya(lookup.nomorRekeningKredit)
      setLookup(refreshed)
      await reloadHistori(refreshed.loanContractId)
    } else {
      await reloadHistori(null)
    }
    form.setFieldsValue({
      nominal: undefined,
      keterangan: undefined,
      coaSumberId: undefined,
    })
    void reloadSumber()
    await loadSaldoKasTeller()
    const bankId = form.getFieldValue('coaBankLeafId') as number | null | undefined
    if (bankId != null) {
      await loadSaldoGiro(bankId)
    } else {
      clearSaldoGiro()
    }
  }

  const openOtorWindow = async (values: FormValues) => {
    if (!assertSaldoCukup(values)) return
    try {
      const list = await listKandidat('OTOR_TRANSAKSI', values.nominal, 'BIAYA')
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

  const buildPayload = (values: FormValues) => {
    const ch = resolveChannel(
      lookup?.nomorRekeningKredit ?? values.nomorRekeningKredit,
      values.coaBankLeafId,
    )
    if (ch === 'TITIPAN' && values.coaBankLeafId != null) {
      throw new Error('Penempatan dana tidak boleh mengisi norek dan bank sekaligus.')
    }
    if (!values.coaSumberId) {
      throw new Error('COA sumber dana wajib dipilih')
    }
    const kodeCabang = values.kodeCabang?.trim() || defaultKodeCabang
    return {
      nomorRekeningKredit: ch === 'TITIPAN' ? lookup!.nomorRekeningKredit : null,
      coaBankLeafId: ch === 'NON_TUNAI' ? values.coaBankLeafId : null,
      coaSumberId: values.coaSumberId,
      kodeCabang,
      nominal: values.nominal,
      keterangan: values.keterangan.trim(),
    }
  }

  const onSubmit = async () => {
    const values = await form.validateFields()
    const ch = resolveChannel(
      lookup?.nomorRekeningKredit ?? values.nomorRekeningKredit,
      values.coaBankLeafId,
    )
    if (ch === 'TITIPAN' && !lookup) {
      message.warning('Lookup rekening dulu untuk penempatan titipan')
      return
    }
    if (ch === 'TITIPAN' && lookup && values.nominal > lookup.saldoTitipan) {
      message.error(
        `Saldo titipan tidak mencukupi. Saldo: ${formatRp(lookup.saldoTitipan)}, nominal: ${formatRp(values.nominal)}.`,
      )
      return
    }
    if (!assertSaldoCukup(values)) return
    if (needsOtor(limitBiaya, values.nominal)) {
      await openOtorWindow(values)
      return
    }
    setSaving(true)
    try {
      const res = await createBiaya(buildPayload(values))
      message.success(res.message)
      await refreshAfterPost()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal biaya')
    } finally {
      setSaving(false)
    }
  }

  const submitWithOtor = async (jalur: 'REMOTE' | 'MEJA') => {
    if (!pendingValues) return
    if (!assertSaldoCukup(pendingValues)) return
    try {
      const fields =
        jalur === 'MEJA' ? (['assigneeUserId', 'password'] as const) : (['assigneeUserId'] as const)
      const v = await otorForm.validateFields([...fields])
      setSaving(true)
      const res = await createBiaya({
        ...buildPayload(pendingValues),
        assigneeUserId: v.assigneeUserId,
        jalur,
        password: v.password,
      })
      message.success(res.message)
      setOtorOpen(false)
      setPendingValues(null)
      if (res.status === 'POSTED') {
        await refreshAfterPost()
      } else {
        form.setFieldsValue({
          nominal: undefined,
          keterangan: undefined,
          coaSumberId: undefined,
        })
      }
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const columns: ColumnsType<TransaksiExpense> = [
    { title: 'Tanggal', dataIndex: 'tanggalTransaksi', width: 120 },
    {
      title: 'Penempatan',
      dataIndex: 'channel',
      width: 110,
      render: (v: string) => channelHistoriLabel(v),
    },
    {
      title: 'Norek',
      dataIndex: 'nomorRekeningKredit',
      width: 120,
      render: (v: string | null) => v ?? '-',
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

  const bankDisabled = !!lookup || bankOptions.length === 0
  const norekDisabled = coaBankLeafId != null

  const stripItems = [
    ...(channel === 'TITIPAN'
      ? [
          {
            key: 'titipan',
            label: 'Saldo Titipan',
            saldo: lookup?.saldoTitipan ?? null,
            tone: insufficientTitipan ? ('danger' as const) : ('default' as const),
          },
        ]
      : channel === 'NON_TUNAI'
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
          ]),
    ...(coaSumberId != null
      ? [
          {
            key: 'sumber',
            label: namaSumber ?? 'Saldo COA Sumber',
            saldo: saldoSumber,
            loading: loadingSumberSaldo,
            tone: insufficientSumber ? ('danger' as const) : ('default' as const),
          },
        ]
      : []),
  ]

  const alertMessage = missingKasTeller
    ? 'Tidak ada Kas Teller'
    : insufficientTunai
      ? 'Saldo kas teller anda tidak mencukupi'
      : insufficientGiro
        ? 'Saldo giro tidak mencukupi'
        : insufficientTitipan
          ? 'Saldo titipan tidak mencukupi'
          : insufficientSumber
            ? `Saldo ${namaSumber ?? 'COA sumber'} tidak mencukupi`
            : channelLabel(channel)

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
          Transaksi Biaya
        </Title>
        <TransaksiSaldoStrip items={stripItems} />
      </div>
      <Paragraph type="secondary">
        Penempatan dana (norek / bank / kosong=tunai) + sumber dana (COA leaf). Limit Biaya Anda:{' '}
        {limitBiaya == null ? 'kosong (semua wajib otor)' : formatRp(limitBiaya)}
      </Paragraph>

      <Form form={form} layout="vertical" style={{ maxWidth: 560 }}>
        <Divider orientation="left">Penempatan dana</Divider>

        <Form.Item
          name="nomorRekeningKredit"
          label="Nomor rekening (opsional — kredit titipan)"
          extra="Terisi = via Titipan. Kosongkan jika Tunai atau Non Tunai."
          style={{ marginBottom: lookup ? 8 : undefined }}
        >
          <RekeningKreditSearchInput
            loading={looking}
            activeOnly
            disabled={norekDisabled}
            onPicked={(item) => void onRekeningPicked(item)}
            onCleared={clearTitipanPenempatan}
          />
        </Form.Item>
        {lookup && (
          <Button
            type="link"
            onClick={clearTitipanPenempatan}
            style={{ padding: 0, marginBottom: 16, display: 'block' }}
          >
            Hapus
          </Button>
        )}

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
              </div>
            }
          />
        )}

        <Form.Item
          name="coaBankLeafId"
          label="COA bank (opsional — Non Tunai)"
          extra={
            bankLoadError
              ? bankLoadError
              : 'Terisi = Non Tunai. Tidak bisa digabung dengan norek. Kosong + tanpa norek = Tunai.'
          }
          validateStatus={bankLoadError ? 'warning' : undefined}
        >
          <LongLabelSelect
            allowClear
            showSearch
            optionFilterProp="label"
            options={bankOptions}
            placeholder="Kosongkan kecuali Non Tunai"
            disabled={bankDisabled}
            onChange={(v) => onBankChange(v ?? null)}
          />
        </Form.Item>

        <Alert
          type={insufficient ? 'error' : channel === 'TUNAI' ? 'success' : 'info'}
          showIcon
          style={{ marginBottom: 16 }}
          message={alertMessage}
        />

        <Divider orientation="left">Sumber dana</Divider>

        <Form.Item
          name="kodeCabang"
          label="Cabang biaya"
          rules={[{ required: true, message: 'Cabang biaya wajib dipilih' }]}
          extra="Tag cabang sisi debet (COA biaya). Default = cabang home Anda."
          initialValue={defaultKodeCabang}
        >
          <LongLabelSelect
            showSearch
            optionFilterProp="label"
            options={cabangBiayaOptions}
            placeholder={cabangBiayaOptions.length === 0 ? 'Memuat cabang…' : 'Pilih cabang'}
            disabled={cabangBiayaOptions.length === 0}
          />
        </Form.Item>

        <Form.Item
          name="coaSumberId"
          label="COA sumber (debet)"
          rules={[{ required: true, message: 'COA sumber dana wajib dipilih' }]}
          extra="Leaf bebas kecuali Titipan, COA penempatan, Kas Kasanah, Kas Teller milik teller lain, dan pohon Setoran Non Tunai."
        >
          <LongLabelSelect
            showSearch
            optionFilterProp="label"
            options={sumberOptions}
            placeholder={sumberLoading ? 'Memuat…' : 'Pilih COA leaf'}
            loading={sumberLoading}
            disabled={sumberOptions.length === 0}
          />
        </Form.Item>

        <Form.Item
          name="nominal"
          label="Nominal"
          rules={[{ required: true, message: 'Nominal wajib diisi' }]}
        >
          <InputNumber style={{ width: '100%' }} min={0.01} step={1000} />
        </Form.Item>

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
          Catat biaya
        </Button>
      </Form>

      <Title level={5} style={{ marginTop: 32 }}>
        {lookup ? 'Histori biaya (rekening ini)' : 'Histori biaya hari ini'}
      </Title>
      <Table
        rowKey="id"
        size="small"
        pagination={{ pageSize: 8 }}
        columns={columns}
        dataSource={histori}
        scroll={{ x: 780 }}
      />

      <Modal
        title="Window otor — Biaya overlimit"
        open={otorOpen}
        onCancel={() => setOtorOpen(false)}
        footer={null}
        destroyOnClose
      >
        <Paragraph type="secondary">
          Nominal: {pendingValues ? formatRp(pendingValues.nominal) : '-'} ·{' '}
          {pendingValues
            ? channelLabel(
                resolveChannel(
                  lookup?.nomorRekeningKredit ?? pendingValues.nomorRekeningKredit,
                  pendingValues.coaBankLeafId,
                ),
              )
            : ''}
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
                  : 'User ber-hak otorisasi transaksi + limit biaya ≥ nominal'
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
