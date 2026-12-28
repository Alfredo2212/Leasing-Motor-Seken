import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  App,
  Button,
  Checkbox,
  DatePicker,
  Form,
  Input,
  InputNumber,
  Select,
  Space,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { PlusOutlined } from '@ant-design/icons'
import dayjs, { type Dayjs } from 'dayjs'
import { useAuth } from '../auth/AuthContext'
import { useBusinessDay } from '../businessDay/BusinessDayContext'
import { listKandidat, type OtorisasiKandidat } from '../api/otorisasi'
import type { CoaNode } from '../api/coa'
import { LongLabelSelect } from '../components/form/LongLabelSelect'
import {
  OtorisasiRequestModal,
  type OtorisasiRequestSubmitValues,
} from '../components/otorisasi/OtorisasiRequestModal'
import {
  createLedgerLokal,
  fetchCoaSaldo,
  fetchKasTellerSaldo,
  fetchLedgerLokalDemandHint,
  fetchLedgerLokalDepositoHint,
  fetchLedgerLokalPersediaanHint,
  listLedgerLokalCoaLeaves,
  listLedgerLokalHistori,
  type CoaSaldo,
  type LedgerLokalDemandHint,
  type LedgerLokalDepositoAktifOption,
  type LedgerLokalDepositoHint,
  type LedgerLokalLinePayload,
  type LedgerLokalPersediaanHint,
  type TransaksiLedgerLokal,
  type TransaksiLedgerLokalLine,
} from '../api/transaksi'
import { listMasterCabang, type MasterCabang } from '../api/masterCabang'
import { TransaksiSaldoStrip } from '../components/transaksi/TransaksiSaldoStrip'
import { wouldGoNegative } from '../utils/coaSaldoNature'
import journalDenseStyles from '../components/table/journalDenseTable.module.css'
import { formatRp } from '../utils/formatMoney'
import { PrintValidasiModal } from '../printValidasi/PrintValidasiModal'
import { usePrintValidasi } from '../printValidasi/usePrintValidasi'
import type { PrintValidasiHeader } from '../printValidasi/types'
import {
  PESAN_DUPLIKAT_JUAL,
  applyJualKreditLine,
  duplicateJualIds,
  findUnitOption,
  isJualPersediaan,
  jualKreditComplete,
  jualUnitMarker,
} from './ledgerLokalPersediaanJual'

const { Title, Paragraph, Text } = Typography

type LineForm = {
  coaId?: number
  kodeCabang?: string
  nominal?: number
  keterangan?: string
  nomorRekening?: string
  bungaPa?: number
  penutupanRekening?: boolean
  jangkaWaktuBulan?: number
  tanggalBuka?: Dayjs | null
  rincianAbaId?: number
  persediaanId?: number
}

type FormValues = {
  debet: LineForm[]
  kredit: LineForm[]
}

type PendingPayload = {
  lines: LedgerLokalLinePayload[]
  total: number
}

function emptyLine(defaultKodeCabang: string): LineForm {
  return {
    coaId: undefined,
    kodeCabang: defaultKodeCabang,
    nominal: undefined,
    keterangan: undefined,
    nomorRekening: undefined,
    bungaPa: undefined,
    penutupanRekening: false,
    jangkaWaktuBulan: undefined,
    tanggalBuka: undefined,
    rincianAbaId: undefined,
    persediaanId: undefined,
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

function formatDateId(v: string | Dayjs | null | undefined) {
  if (v == null) return '-'
  const d = dayjs(v)
  return d.isValid() ? d.format('DD/MM/YYYY') : '-'
}

function toIsoDate(v: Dayjs | string | null | undefined): string | null {
  if (v == null) return null
  if (typeof v === 'string') {
    const d = dayjs(v)
    return d.isValid() ? d.format('YYYY-MM-DD') : null
  }
  return v.isValid() ? v.format('YYYY-MM-DD') : null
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

/** Label jenis demand-deposit untuk UI. shared by Tabungan & Giro. */
function demandJenisLabel(jenis: LedgerLokalDemandHint['jenis']): string {
  if (jenis === 'GIRO') return 'Giro'
  if (jenis === 'TABUNGAN') return 'Tabungan'
  return 'rekening'
}

/** Debet + leaf under Tabungan/Giro + belum ada AKTIF → pembukaan. shared by Tabungan & Giro. */
function isPembukaan(hint: LedgerLokalDemandHint | undefined, side: 'D' | 'C'): boolean {
  return side === 'D' && !!hint?.leafUnderDemand && !hint.hasAktif
}

/** Kredit + leaf under Tabungan/Giro + ada AKTIF + nominal == saldo → boleh penutupan. */
function canShowPenutupan(
  hint: LedgerLokalDemandHint | undefined,
  side: 'D' | 'C',
  nominal: number | undefined,
): boolean {
  if (side !== 'C' || !hint?.leafUnderDemand || !hint.hasAktif) return false
  if (typeof nominal !== 'number' || !Number.isFinite(nominal)) return false
  return money(nominal) === money(hint.saldo)
}

function isPenempatanDeposito(
  hint: LedgerLokalDepositoHint | undefined,
  side: 'D' | 'C',
): boolean {
  return side === 'D' && !!hint?.leafUnderDeposito
}

function isPencairanDeposito(
  hint: LedgerLokalDepositoHint | undefined,
  side: 'D' | 'C',
): boolean {
  return side === 'C' && !!hint?.leafUnderDeposito
}

function findAktifOption(
  hint: LedgerLokalDepositoHint | undefined,
  id: number | undefined,
): LedgerLokalDepositoAktifOption | undefined {
  if (id == null || !hint?.aktif?.length) return undefined
  return hint.aktif.find((a) => a.id === id)
}

function computeJatuhTempoPreview(
  tanggalBuka: Dayjs | null | undefined,
  jangkaWaktuBulan: number | undefined,
): string {
  if (
    tanggalBuka == null ||
    !tanggalBuka.isValid() ||
    typeof jangkaWaktuBulan !== 'number' ||
    !Number.isFinite(jangkaWaktuBulan) ||
    jangkaWaktuBulan < 1
  ) {
    return '-'
  }
  return tanggalBuka.add(Math.trunc(jangkaWaktuBulan), 'month').format('DD/MM/YYYY')
}

function duplicatePencairanIds(rows: LineForm[] | undefined): Set<number> {
  const seen = new Set<number>()
  const dup = new Set<number>()
  for (const r of rows ?? []) {
    if (r?.rincianAbaId == null) continue
    if (seen.has(r.rincianAbaId)) dup.add(r.rincianAbaId)
    else seen.add(r.rincianAbaId)
  }
  return dup
}

function rowsComplete(
  rows: LineForm[] | undefined,
  side: 'D' | 'C',
  hints: Record<number, LedgerLokalDemandHint | undefined>,
  depositoHints: Record<number, LedgerLokalDepositoHint | undefined>,
  persediaanHints: Record<number, LedgerLokalPersediaanHint | undefined>,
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
    const dHint = depositoHints[r.coaId]
    if (isPenempatanDeposito(dHint, side)) {
      const norek = typeof r.nomorRekening === 'string' ? r.nomorRekening.trim() : ''
      if (!norek) return false
      if (typeof r.bungaPa !== 'number' || !Number.isFinite(r.bungaPa) || r.bungaPa < 0) {
        return false
      }
      if (
        typeof r.jangkaWaktuBulan !== 'number' ||
        !Number.isFinite(r.jangkaWaktuBulan) ||
        r.jangkaWaktuBulan < 1
      ) {
        return false
      }
      if (toIsoDate(r.tanggalBuka) == null) return false
      return true
    }
    if (isPencairanDeposito(dHint, side)) {
      if (r.rincianAbaId == null) return false
      const opted = findAktifOption(dHint, r.rincianAbaId)
      if (!opted) return false
      return money(r.nominal) === money(opted.nominal)
    }
    const pHint = persediaanHints[r.coaId]
    if (isJualPersediaan(pHint, side)) {
      return jualKreditComplete(r, pHint)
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
  hints: Record<number, LedgerLokalDemandHint | undefined>,
  depositoHints: Record<number, LedgerLokalDepositoHint | undefined>,
  persediaanHints: Record<number, LedgerLokalPersediaanHint | undefined>,
): PendingPayload['lines'] {
  const debet = (values.debet ?? []).map((r) => {
    const coaId = r.coaId as number
    const base: LedgerLokalLinePayload = {
      side: 'D',
      coaId,
      nominal: money(r.nominal as number),
      keterangan: (r.keterangan as string).trim(),
      kodeCabang: (r.kodeCabang as string | undefined)?.trim() || undefined,
    }
    if (isPenempatanDeposito(depositoHints[coaId], 'D')) {
      base.nomorRekening = (r.nomorRekening as string).trim()
      base.bungaPa = r.bungaPa as number
      base.jangkaWaktuBulan = Math.trunc(r.jangkaWaktuBulan as number)
      base.tanggalBuka = toIsoDate(r.tanggalBuka)
      return base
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
      kodeCabang: (r.kodeCabang as string | undefined)?.trim() || undefined,
    }
    if (isPencairanDeposito(depositoHints[coaId], 'C')) {
      base.rincianAbaId = r.rincianAbaId as number
      return base
    }
    if (isJualPersediaan(persediaanHints[coaId], 'C')) {
      return applyJualKreditLine(base, r.persediaanId, persediaanHints[coaId])
    }
    if (canShowPenutupan(hints[coaId], 'C', nominal) && r.penutupanRekening) {
      base.penutupanRekening = true
    }
    return base
  })
  return [...debet, ...kredit]
}

function abaMarker(ln: LedgerLokalLinePayload): string {
  const jual = jualUnitMarker(ln.persediaanId)
  if (jual) return jual
  if (ln.rincianAbaId != null) return `Pencairan #${ln.rincianAbaId}`
  if (ln.jangkaWaktuBulan != null && ln.nomorRekening) {
    return `Penempatan ${ln.nomorRekening}`
  }
  if (ln.nomorRekening) return `Buka ${ln.nomorRekening}`
  if (ln.penutupanRekening) return 'Penutupan'
  return '-'
}

export function TransaksiLedgerLokalPage() {
  const { message } = App.useApp()
  const { user } = useAuth()
  const { tanggalSistem } = useBusinessDay()
  const printValidasi = usePrintValidasi()
  const [histori, setHistori] = useState<TransaksiLedgerLokal[]>([])
  const [leaves, setLeaves] = useState<CoaNode[]>([])
  const [saving, setSaving] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [pending, setPending] = useState<PendingPayload | null>(null)
  const [hints, setHints] = useState<Record<number, LedgerLokalDemandHint | undefined>>({})
  const [depositoHints, setDepositoHints] = useState<
    Record<number, LedgerLokalDepositoHint | undefined>
  >({})
  const [persediaanHints, setPersediaanHints] = useState<
    Record<number, LedgerLokalPersediaanHint | undefined>
  >({})
  const [coaSaldoById, setCoaSaldoById] = useState<Record<number, CoaSaldo | undefined>>({})
  const [loadingSaldoIds, setLoadingSaldoIds] = useState<Record<number, boolean>>({})
  const [kasTellerMeta, setKasTellerMeta] = useState<CoaSaldo | null>(null)
  const [hasKasTeller, setHasKasTeller] = useState(true)
  const [form] = Form.useForm<FormValues>()
  const [cabangList, setCabangList] = useState<MasterCabang[]>([])
  const limitLedger = user?.limits?.limitLedger ?? null
  const defaultKodeCabang = (user?.homeBranch?.trim() || '001') as string
  const cabangLineOptions = useMemo(() => {
    const aktif = cabangList.filter((c) => c.aktif)
    return aktif.map((c) => ({
      value: c.kodeCabang,
      label: c.nama?.trim() ? `${c.kodeCabang} — ${c.nama}` : c.kodeCabang,
    }))
  }, [cabangList])

  const watchedDebet = Form.useWatch('debet', form) as LineForm[] | undefined
  const watchedKredit = Form.useWatch('kredit', form) as LineForm[] | undefined

  const sumD = useMemo(() => sumNominal(watchedDebet), [watchedDebet])
  const sumK = useMemo(() => sumNominal(watchedKredit), [watchedKredit])
  const balance = useMemo(() => balanceStatus(sumD, sumK), [sumD, sumK])
  const pencairanDupIds = useMemo(
    () => duplicatePencairanIds(watchedKredit),
    [watchedKredit],
  )
  const jualDupIds = useMemo(() => duplicateJualIds(watchedKredit), [watchedKredit])

  const selectedCoaIds = useMemo(() => {
    const ids: number[] = []
    const seen = new Set<number>()
    for (const row of [...(watchedDebet ?? []), ...(watchedKredit ?? [])]) {
      if (typeof row?.coaId === 'number' && !seen.has(row.coaId)) {
        seen.add(row.coaId)
        ids.push(row.coaId)
      }
    }
    return ids
  }, [watchedDebet, watchedKredit])

  const mutasiByCoa = useMemo(() => {
    const map = new Map<number, { debet: number; kredit: number }>()
    const add = (rows: LineForm[] | undefined, side: 'D' | 'C') => {
      for (const r of rows ?? []) {
        if (typeof r?.coaId !== 'number') continue
        if (typeof r.nominal !== 'number' || !Number.isFinite(r.nominal) || r.nominal <= 0) continue
        const cur = map.get(r.coaId) ?? { debet: 0, kredit: 0 }
        if (side === 'D') cur.debet = money(cur.debet + money(r.nominal))
        else cur.kredit = money(cur.kredit + money(r.nominal))
        map.set(r.coaId, cur)
      }
    }
    add(watchedDebet, 'D')
    add(watchedKredit, 'C')
    return map
  }, [watchedDebet, watchedKredit])

  const insufficientCoaIds = useMemo(() => {
    const bad = new Set<number>()
    for (const [coaId, mut] of mutasiByCoa) {
      const meta = coaSaldoById[coaId]
      const kode = meta?.kode ?? leaves.find((l) => l.id === coaId)?.kode
      const saldo = meta?.saldo ?? null
      const allowZero =
        meta?.transaksiSaldoNol === true ||
        leaves.find((l) => l.id === coaId)?.transaksiSaldoNol === true
      if (!allowZero && wouldGoNegative(saldo, kode, mut.debet, mut.kredit)) {
        bad.add(coaId)
      }
    }
    return bad
  }, [mutasiByCoa, coaSaldoById, leaves])

  const formReady =
    balance.klop &&
    pencairanDupIds.size === 0 &&
    jualDupIds.size === 0 &&
    insufficientCoaIds.size === 0 &&
    rowsComplete(watchedDebet, 'D', hints, depositoHints, persediaanHints) &&
    rowsComplete(watchedKredit, 'C', hints, depositoHints, persediaanHints)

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
      // Choice: /demand-hint (jenis + flags) shared by Tabungan & Giro; not /tabungan-hint.
      try {
        const hint = await fetchLedgerLokalDemandHint(coaId)
        setHints((prev) => ({ ...prev, [coaId]: hint }))
      } catch (err) {
        setHints((prev) => ({ ...prev, [coaId]: undefined }))
        message.error(err instanceof Error ? err.message : 'Gagal memuat hint rekening demand')
      }
      try {
        const hint = await fetchLedgerLokalDepositoHint(coaId)
        setDepositoHints((prev) => ({ ...prev, [coaId]: hint }))
      } catch (err) {
        setDepositoHints((prev) => ({ ...prev, [coaId]: undefined }))
        message.error(err instanceof Error ? err.message : 'Gagal memuat hint Deposito')
      }
      try {
        const hint = await fetchLedgerLokalPersediaanHint(coaId)
        setPersediaanHints((prev) => ({ ...prev, [coaId]: hint }))
      } catch (err) {
        setPersediaanHints((prev) => ({ ...prev, [coaId]: undefined }))
        message.error(err instanceof Error ? err.message : 'Gagal memuat hint persediaan')
      }
    },
    [message],
  )

  const loadKasTellerMeta = useCallback(async () => {
    try {
      const res = await fetchKasTellerSaldo()
      if (res.coaId == null) {
        setHasKasTeller(false)
        setKasTellerMeta(null)
      } else {
        setHasKasTeller(true)
        setKasTellerMeta(res)
        setCoaSaldoById((prev) => ({ ...prev, [res.coaId as number]: res }))
      }
    } catch (err) {
      setHasKasTeller(false)
      setKasTellerMeta(null)
      message.error(err instanceof Error ? err.message : 'Gagal memuat saldo kas teller')
    }
  }, [message])

  const loadCoaSaldo = useCallback(
    async (coaId: number) => {
      setLoadingSaldoIds((prev) => ({ ...prev, [coaId]: true }))
      try {
        const res = await fetchCoaSaldo(coaId)
        setCoaSaldoById((prev) => ({ ...prev, [coaId]: res }))
      } catch (err) {
        setCoaSaldoById((prev) => ({ ...prev, [coaId]: undefined }))
        message.error(err instanceof Error ? err.message : 'Gagal memuat saldo COA')
      } finally {
        setLoadingSaldoIds((prev) => ({ ...prev, [coaId]: false }))
      }
    },
    [message],
  )

  useEffect(() => {
    void listMasterCabang()
      .then(setCabangList)
      .catch(() => setCabangList([]))
  }, [])

  useEffect(() => {
    void (async () => {
      try {
        setLeaves(await listLedgerLokalCoaLeaves())
      } catch (err) {
        setLeaves([])
        message.error(err instanceof Error ? err.message : 'Gagal memuat daftar COA leaf')
      }
    })()
    void loadKasTellerMeta()
  }, [message, loadKasTellerMeta])

  useEffect(() => {
    void reloadHistori()
  }, [reloadHistori])

  useEffect(() => {
    for (const coaId of selectedCoaIds) {
      void loadCoaSaldo(coaId)
    }
  }, [selectedCoaIds, loadCoaSaldo])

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

  // Default tanggal buka penempatan = tanggal sistem; bersihkan pick pencairan / jual yang usang.
  useEffect(() => {
    const defaultTgl =
      tanggalSistem && dayjs(tanggalSistem).isValid() ? dayjs(tanggalSistem) : null
    ;(watchedDebet ?? []).forEach((row, index) => {
      if (row?.coaId == null) return
      if (!isPenempatanDeposito(depositoHints[row.coaId], 'D')) return
      if (row.tanggalBuka == null && defaultTgl != null) {
        form.setFieldValue(['debet', index, 'tanggalBuka'], defaultTgl)
      }
    })
    ;(watchedKredit ?? []).forEach((row, index) => {
      if (row?.coaId == null) return
      const dHint = depositoHints[row.coaId]
      if (!isPencairanDeposito(dHint, 'C')) {
        if (row.rincianAbaId != null) {
          form.setFieldValue(['kredit', index, 'rincianAbaId'], undefined)
        }
      } else if (row.rincianAbaId != null) {
        const opted = findAktifOption(dHint, row.rincianAbaId)
        if (!opted) {
          form.setFieldValue(['kredit', index, 'rincianAbaId'], undefined)
          form.setFieldValue(['kredit', index, 'nominal'], undefined)
        } else if (
          typeof row.nominal !== 'number' ||
          money(row.nominal) !== money(opted.nominal)
        ) {
          form.setFieldValue(['kredit', index, 'nominal'], money(opted.nominal))
        }
      }

      const pHint = persediaanHints[row.coaId]
      if (!isJualPersediaan(pHint, 'C')) {
        if (row.persediaanId != null) {
          form.setFieldValue(['kredit', index, 'persediaanId'], undefined)
          form.setFieldValue(['kredit', index, 'kodeCabang'], defaultKodeCabang)
        }
        return
      }
      if (row.persediaanId == null) return
      const unit = findUnitOption(pHint, row.persediaanId)
      if (!unit || !Number.isFinite(unit.harga)) {
        form.setFieldValue(['kredit', index, 'persediaanId'], undefined)
        form.setFieldValue(['kredit', index, 'nominal'], undefined)
        form.setFieldValue(['kredit', index, 'kodeCabang'], defaultKodeCabang)
        return
      }
      const harga = money(unit.harga)
      if (typeof row.nominal !== 'number' || money(row.nominal) !== harga) {
        form.setFieldValue(['kredit', index, 'nominal'], harga)
      }
      const cabang = unit.kodeCabang.trim()
      if ((row.kodeCabang ?? '').trim() !== cabang) {
        form.setFieldValue(['kredit', index, 'kodeCabang'], cabang)
      }
    })
  }, [watchedDebet, watchedKredit, depositoHints, persediaanHints, tanggalSistem, defaultKodeCabang, form])

  const resetForm = () => {
    form.setFieldsValue({
      debet: [emptyLine(defaultKodeCabang)],
      kredit: [emptyLine(defaultKodeCabang)],
    })
  }

  const refreshAfterPost = async () => {
    await reloadHistori()
    resetForm()
    setHints({})
    setDepositoHints({})
    setPersediaanHints({})
    setCoaSaldoById({})
    await loadKasTellerMeta()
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

  const openOtorWindow = async (payload: PendingPayload) => {
    try {
      const list = await listKandidat('OTOR_TRANSAKSI', payload.total, 'LEDGER')
      setKandidat(list)
      setPending(payload)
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
    if (duplicatePencairanIds(values.kredit).size > 0) {
      message.error(
        'Deposito yang sama tidak boleh dicairkan lebih dari sekali dalam satu jurnal.',
      )
      return
    }
    if (duplicateJualIds(values.kredit).size > 0) {
      message.error(PESAN_DUPLIKAT_JUAL)
      return
    }
    if (insufficientCoaIds.size > 0) {
      return
    }
    const lines = toLinesPayload(values, hints, depositoHints, persediaanHints)
    const total = sumNominal(values.debet)
    if (!balance.klop || total <= 0) {
      message.error('Jumlah Debet dan Kredit harus sama dan lebih dari 0')
      return
    }
    const payload: PendingPayload = { lines, total }
    printValidasi.discard()
    if (needsOtor(limitLedger, total)) {
      await openOtorWindow(payload)
      return
    }
    setSaving(true)
    try {
      const res = await createLedgerLokal({ lines })
      message.success(res.message)
      offerPrintIfPosted(res.status, res.printValidasi)
      await refreshAfterPost()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan Ledger Lokal')
    } finally {
      setSaving(false)
    }
  }

  const submitWithOtor = async (
    jalur: 'REMOTE' | 'MEJA',
    v: OtorisasiRequestSubmitValues,
  ) => {
    if (!pending) return
    printValidasi.discard()
    try {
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
      offerPrintIfPosted(res.status, res.printValidasi)
      if (res.status === 'POSTED') {
        await refreshAfterPost()
      } else {
        resetForm()
        setHints({})
        setDepositoHints({})
        setPersediaanHints({})
      }
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const clearDepositoFields = (listName: 'debet' | 'kredit', index: number) => {
    form.setFieldValue([listName, index, 'nomorRekening'], undefined)
    form.setFieldValue([listName, index, 'bungaPa'], undefined)
    form.setFieldValue([listName, index, 'jangkaWaktuBulan'], undefined)
    form.setFieldValue([listName, index, 'tanggalBuka'], undefined)
    form.setFieldValue([listName, index, 'rincianAbaId'], undefined)
    form.setFieldValue([listName, index, 'persediaanId'], undefined)
    form.setFieldValue([listName, index, 'penutupanRekening'], false)
  }

  const onCoaChange = (listName: 'debet' | 'kredit', index: number, coaId: number | null) => {
    const hadUnit = form.getFieldValue([listName, index, 'persediaanId']) != null
    clearDepositoFields(listName, index)
    if (hadUnit) {
      form.setFieldValue([listName, index, 'kodeCabang'], defaultKodeCabang)
    }
    if (listName === 'kredit') {
      // Nominal pencairan / jual terkunci ke pilihan lama — reset saat COA berganti.
      form.setFieldValue([listName, index, 'nominal'], undefined)
    }
    void loadHint(coaId)
  }

  const onPencairanPick = (
    index: number,
    rincianAbaId: number | null,
    hint: LedgerLokalDepositoHint | undefined,
  ) => {
    if (rincianAbaId == null) {
      form.setFieldValue(['kredit', index, 'rincianAbaId'], undefined)
      form.setFieldValue(['kredit', index, 'nominal'], undefined)
      return
    }
    const opted = findAktifOption(hint, rincianAbaId)
    form.setFieldValue(['kredit', index, 'rincianAbaId'], rincianAbaId)
    if (opted) {
      form.setFieldValue(['kredit', index, 'nominal'], money(opted.nominal))
    }
  }

  const onJualPick = (
    index: number,
    persediaanId: number | null,
    hint: LedgerLokalPersediaanHint | undefined,
  ) => {
    if (persediaanId == null) {
      form.setFieldValue(['kredit', index, 'persediaanId'], undefined)
      form.setFieldValue(['kredit', index, 'nominal'], undefined)
      form.setFieldValue(['kredit', index, 'kodeCabang'], defaultKodeCabang)
      return
    }
    const unit = findUnitOption(hint, persediaanId)
    form.setFieldValue(['kredit', index, 'persediaanId'], persediaanId)
    if (unit && Number.isFinite(unit.harga)) {
      form.setFieldValue(['kredit', index, 'nominal'], money(unit.harga))
      form.setFieldValue(['kredit', index, 'kodeCabang'], unit.kodeCabang.trim())
    }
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
                const dHint = row?.coaId != null ? depositoHints[row.coaId] : undefined
                const pHint = row?.coaId != null ? persediaanHints[row.coaId] : undefined
                // Demand open/close (Tabungan|Giro) never on Deposito leaves.
                const showOpen = isPembukaan(hint, side) && !dHint?.leafUnderDeposito
                const showClose =
                  canShowPenutupan(hint, side, row?.nominal) && !dHint?.leafUnderDeposito
                const demandLabel = demandJenisLabel(hint?.jenis ?? null)
                const showPenempatan = isPenempatanDeposito(dHint, side)
                const showPencairan = isPencairanDeposito(dHint, side)
                const showJual = isJualPersediaan(pHint, side)
                const selectedAktif = findAktifOption(dHint, row?.rincianAbaId)
                const selectedUnit = findUnitOption(pHint, row?.persediaanId)
                const pencairanOptions = (dHint?.aktif ?? []).map((a) => {
                  const takenElsewhere = (watchedKredit ?? []).some(
                    (other, oi) => oi !== field.name && other?.rincianAbaId === a.id,
                  )
                  return {
                    value: a.id,
                    label: `${a.nomorRekening} — ${formatRp(a.nominal)}`,
                    disabled: takenElsewhere,
                  }
                })
                const jualOptions = (pHint?.units ?? []).map((u) => {
                  const takenElsewhere = (watchedKredit ?? []).some(
                    (other, oi) => oi !== field.name && other?.persediaanId === u.id,
                  )
                  return {
                    value: u.id,
                    label: `${u.ringkasan} — ${formatRp(u.harga)}`,
                    disabled: takenElsewhere,
                  }
                })
                const kodeUnit = selectedUnit?.kodeCabang.trim()
                const cabangOptionsForRow =
                  kodeUnit && !cabangLineOptions.some((o) => o.value === kodeUnit)
                    ? [...cabangLineOptions, { value: kodeUnit, label: kodeUnit }]
                    : cabangLineOptions
                const nominalTerkunci =
                  (showPencairan && row?.rincianAbaId != null) ||
                  (showJual && row?.persediaanId != null)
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
                        name={[field.name, 'kodeCabang']}
                        rules={[{ required: true, message: 'Cabang wajib dipilih' }]}
                        style={{ marginBottom: 0, width: 150 }}
                      >
                        <Select
                          showSearch
                          optionFilterProp="label"
                          options={cabangOptionsForRow}
                          placeholder="Cabang"
                          disabled={showJual && row?.persediaanId != null}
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
                          disabled={nominalTerkunci}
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
                        <Text strong style={{ display: 'block', marginBottom: 4 }}>
                          Pembukaan rekening {demandLabel}
                        </Text>
                        <Text type="secondary" style={{ display: 'block', marginBottom: 8, fontSize: 12 }}>
                          Cabang baris Debet = cabang kartu Rincian ABA (sumber dana di Kredit boleh
                          beda cabang).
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
                              {
                                required: true,
                                message: `Nomor rekening wajib diisi (Pembukaan ${demandLabel})`,
                              },
                              {
                                validator: async (_, v: string | undefined) => {
                                  if (v != null && String(v).trim().length === 0) {
                                    throw new Error(
                                      `Nomor rekening wajib diisi (Pembukaan ${demandLabel})`,
                                    )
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
                            rules={[
                              {
                                required: true,
                                message: `Bunga (% p.a.) wajib diisi (Pembukaan ${demandLabel})`,
                              },
                            ]}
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
                            Penutupan rekening {demandLabel} (saldo COA{' '}
                            {formatRp(hint?.saldo)})
                          </Checkbox>
                        </Form.Item>
                      </div>
                    )}

                    {showPenempatan && (
                      <div
                        style={{
                          marginTop: 8,
                          padding: '8px 12px',
                          background: 'rgba(82, 196, 26, 0.08)',
                          borderRadius: 6,
                        }}
                      >
                        <Text strong style={{ display: 'block', marginBottom: 4 }}>
                          Penempatan Deposito
                        </Text>
                        <Text type="secondary" style={{ display: 'block', marginBottom: 8, fontSize: 12 }}>
                          Cabang baris Debet = cabang kartu Rincian ABA (sumber dana di Kredit boleh
                          beda cabang).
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
                              {
                                required: true,
                                message: 'Nomor rekening wajib diisi (Penempatan Deposito)',
                              },
                              {
                                validator: async (_, v: string | undefined) => {
                                  if (v != null && String(v).trim().length === 0) {
                                    throw new Error(
                                      'Nomor rekening wajib diisi (Penempatan Deposito)',
                                    )
                                  }
                                },
                              },
                            ]}
                            style={{ marginBottom: 0, flex: '1 1 180px', minWidth: 150 }}
                          >
                            <Input placeholder="Nomor rekening deposito" maxLength={64} />
                          </Form.Item>
                          <Form.Item
                            {...field}
                            name={[field.name, 'bungaPa']}
                            rules={[
                              {
                                required: true,
                                message: 'Bunga (% p.a.) wajib diisi (Penempatan Deposito)',
                              },
                            ]}
                            style={{ marginBottom: 0, width: 150 }}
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
                          <Form.Item
                            {...field}
                            name={[field.name, 'jangkaWaktuBulan']}
                            rules={[
                              {
                                required: true,
                                message:
                                  'Jangka waktu (bulan) wajib diisi minimal 1 (Penempatan Deposito)',
                              },
                              {
                                type: 'number',
                                min: 1,
                                message:
                                  'Jangka waktu (bulan) wajib diisi minimal 1 (Penempatan Deposito)',
                              },
                            ]}
                            style={{ marginBottom: 0, width: 150 }}
                          >
                            <InputNumber
                              style={{ width: '100%' }}
                              min={1}
                              step={1}
                              precision={0}
                              placeholder="Jangka (bln)"
                              addonAfter="bln"
                            />
                          </Form.Item>
                          <Form.Item
                            {...field}
                            name={[field.name, 'tanggalBuka']}
                            rules={[
                              {
                                required: true,
                                message: 'Tanggal buka wajib diisi (Penempatan Deposito)',
                              },
                            ]}
                            style={{ marginBottom: 0, width: 170 }}
                          >
                            <DatePicker
                              style={{ width: '100%' }}
                              format="DD/MM/YYYY"
                              placeholder="Tanggal buka"
                              allowClear={false}
                            />
                          </Form.Item>
                        </div>
                        <Text type="secondary" style={{ display: 'block', marginTop: 6 }}>
                          Jatuh tempo (otomatis):{' '}
                          {computeJatuhTempoPreview(row?.tanggalBuka, row?.jangkaWaktuBulan)}
                        </Text>
                      </div>
                    )}

                    {showPencairan && (
                      <div
                        style={{
                          marginTop: 8,
                          padding: '8px 12px',
                          background: 'rgba(250, 173, 20, 0.1)',
                          borderRadius: 6,
                        }}
                      >
                        <Text strong style={{ display: 'block', marginBottom: 8 }}>
                          Pencairan Deposito
                        </Text>
                        <Form.Item
                          {...field}
                          name={[field.name, 'rincianAbaId']}
                          rules={[
                            {
                              required: true,
                              message: 'Deposito aktif wajib dipilih (Pencairan Deposito)',
                            },
                            {
                              validator: async (_, v: number | undefined) => {
                                if (v == null) return
                                const usedElsewhere = (watchedKredit ?? []).some(
                                  (other, oi) =>
                                    oi !== field.name && other?.rincianAbaId === v,
                                )
                                if (usedElsewhere) {
                                  throw new Error(
                                    'Deposito yang sama tidak boleh dicairkan lebih dari sekali dalam satu jurnal.',
                                  )
                                }
                              },
                            },
                          ]}
                          style={{ marginBottom: selectedAktif ? 8 : 0, maxWidth: 420 }}
                        >
                          <Select
                            showSearch
                            optionFilterProp="label"
                            allowClear
                            placeholder={
                              (dHint?.aktif?.length ?? 0) === 0
                                ? 'Tidak ada Deposito AKTIF pada leaf ini'
                                : 'Pilih nomor rekening Deposito AKTIF'
                            }
                            options={pencairanOptions}
                            disabled={(dHint?.aktif?.length ?? 0) === 0}
                            onChange={(v) =>
                              onPencairanPick(
                                field.name,
                                typeof v === 'number' ? v : null,
                                dHint,
                              )
                            }
                          />
                        </Form.Item>
                        {selectedAktif && (
                          <div style={{ fontSize: 13, lineHeight: 1.6 }}>
                            <div>No Rek: {selectedAktif.nomorRekening}</div>
                            <div>Nominal: {formatRp(selectedAktif.nominal)}</div>
                            <div>Bunga: {selectedAktif.bungaPa} % p.a.</div>
                            <div>Jangka waktu: {selectedAktif.jangkaWaktuBulan} bln</div>
                            <div>Tgl buka: {formatDateId(selectedAktif.tanggalBuka)}</div>
                            <div>
                              Jatuh tempo: {formatDateId(selectedAktif.tanggalJatuhTempo)}
                            </div>
                            <Text type="secondary">
                              Nominal Kredit terkunci ke nominal penempatan.
                            </Text>
                          </div>
                        )}
                      </div>
                    )}

                    {showJual && (
                      <div
                        style={{
                          marginTop: 8,
                          padding: '8px 12px',
                          background: 'rgba(19, 194, 194, 0.1)',
                          borderRadius: 6,
                        }}
                      >
                        <Text strong style={{ display: 'block', marginBottom: 8 }}>
                          Jual kendaraan
                        </Text>
                        <Form.Item
                          {...field}
                          name={[field.name, 'persediaanId']}
                          rules={[
                            {
                              required: true,
                              message: 'Unit kendaraan wajib dipilih (Jual Tunai)',
                            },
                            {
                              validator: async (_, v: number | undefined) => {
                                if (v == null) return
                                const usedElsewhere = (watchedKredit ?? []).some(
                                  (other, oi) =>
                                    oi !== field.name && other?.persediaanId === v,
                                )
                                if (usedElsewhere) {
                                  throw new Error(PESAN_DUPLIKAT_JUAL)
                                }
                              },
                            },
                          ]}
                          style={{ marginBottom: selectedUnit ? 8 : 0, maxWidth: 480 }}
                        >
                          <LongLabelSelect
                            showSearch
                            optionFilterProp="label"
                            allowClear
                            placeholder={
                              (pHint?.units?.length ?? 0) === 0
                                ? 'Tidak ada unit AKTIF pada leaf ini'
                                : 'Pilih unit kendaraan AKTIF'
                            }
                            options={jualOptions}
                            disabled={(pHint?.units?.length ?? 0) === 0}
                            onChange={(v) =>
                              onJualPick(
                                field.name,
                                typeof v === 'number' ? v : null,
                                pHint,
                              )
                            }
                          />
                        </Form.Item>
                        {selectedUnit && (
                          <div style={{ fontSize: 13, lineHeight: 1.6 }}>
                            <div>Unit: {selectedUnit.ringkasan}</div>
                            <div>Harga buku: {formatRp(selectedUnit.harga)}</div>
                            <div>Cabang: {selectedUnit.kodeCabang}</div>
                            <Text type="secondary">
                              Nominal Kredit terkunci ke harga buku. Cabang baris terkunci ke
                              cabang unit.
                            </Text>
                          </div>
                        )}
                      </div>
                    )}
                  </div>
                )
              })}
              <Button
                type="dashed"
                onClick={() => add(emptyLine(defaultKodeCabang))}
                icon={<PlusOutlined />}
              >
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
      width: 190,
      render: (v: string | null) =>
        v ? (
          <Text
            copyable={{ text: v, tooltips: ['Salin kode', 'Disalin'] }}
            style={{ whiteSpace: 'nowrap', fontVariantNumeric: 'tabular-nums' }}
          >
            {v}
          </Text>
        ) : (
          '-'
        ),
    },
    {
      title: 'Total',
      dataIndex: 'nominal',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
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

  const stripItems = useMemo(() => {
    const items: {
      key: string
      label: string
      saldo: number | null
      loading?: boolean
      tone?: 'default' | 'danger'
    }[] = []
    const seen = new Set<number>()

    if (selectedCoaIds.length === 0) {
      items.push({
        key: 'kas-teller',
        label: hasKasTeller ? 'Saldo Kas Teller' : 'Tidak ada Kas Teller',
        saldo: kasTellerMeta?.saldo ?? null,
        tone: hasKasTeller ? 'default' : 'danger',
      })
      return items
    }

    for (const coaId of selectedCoaIds) {
      if (seen.has(coaId)) continue
      seen.add(coaId)
      const meta = coaSaldoById[coaId]
      const leaf = leaves.find((l) => l.id === coaId)
      const label = meta?.nama ?? leaf?.nama ?? `COA #${coaId}`
      items.push({
        key: `coa-${coaId}`,
        label,
        saldo: meta?.saldo ?? null,
        loading: !!loadingSaldoIds[coaId] && meta == null,
        tone: insufficientCoaIds.has(coaId) ? 'danger' : 'default',
      })
    }
    return items
  }, [
    selectedCoaIds,
    hasKasTeller,
    kasTellerMeta,
    coaSaldoById,
    leaves,
    loadingSaldoIds,
    insufficientCoaIds,
  ])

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
        <Title level={3} style={{ marginTop: 0, marginBottom: 0 }}>
          Transaksi Ledger Lokal
        </Title>
        <div style={{ textAlign: 'right' }}>
          <TransaksiSaldoStrip items={stripItems} />
          {insufficientCoaIds.size > 0 && (
            <Text type="danger" style={{ display: 'block', fontSize: 12, marginTop: 4 }}>
              *Saldo tidak cukup
            </Text>
          )}
        </div>
      </div>
      <Paragraph type="secondary">
        Jurnal lokal multi Debet / multi Kredit pada COA leaf aktif. Hanya entry jurnal (saldo COA
        ikut bergeser). Kode transaksi 15*. Limit Ledger Anda:{' '}
        {limitLedger == null ? 'kosong (semua wajib otor)' : formatRp(limitLedger)}
      </Paragraph>

      <Form
        form={form}
        layout="vertical"
        style={{ maxWidth: 840 }}
        initialValues={{
          debet: [emptyLine(defaultKodeCabang)],
          kredit: [emptyLine(defaultKodeCabang)],
        }}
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
          {pencairanDupIds.size > 0 && (
            <Text type="danger">
              Deposito yang sama tidak boleh dicairkan lebih dari sekali dalam satu jurnal.
            </Text>
          )}
          {jualDupIds.size > 0 && <Text type="danger">{PESAN_DUPLIKAT_JUAL}</Text>}
        </Space>

        <Button
          type="primary"
          loading={saving}
          disabled={!formReady}
          onClick={() => void onSubmit()}
        >
          Posting
        </Button>
        {printValidasi.canPrint && !printValidasi.modalOpen && (
          <Button style={{ marginLeft: 8 }} onClick={printValidasi.reopen}>
            Cetak validasi
          </Button>
        )}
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
        scroll={{ x: 800 }}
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
                  width: 150,
                  align: 'right',
                  className: journalDenseStyles.amountCell,
                  onCell: () => ({ className: journalDenseStyles.amountCell }),
                  render: (v: number) => formatRp(v),
                },
                {
                  title: 'Keterangan',
                  dataIndex: 'keterangan',
                  ellipsis: true,
                  render: (v: string, ln: TransaksiLedgerLokalLine) => {
                    const mark = jualUnitMarker(ln.persediaanId)
                    if (!mark) return v
                    return (
                      <>
                        {v} <Text type="secondary">({mark})</Text>
                      </>
                    )
                  },
                },
              ]}
            />
          ),
        }}
      />

      <OtorisasiRequestModal
        title="Window otor — Ledger Lokal"
        open={otorOpen}
        onCancel={() => setOtorOpen(false)}
        width={640}
        kandidat={kandidat}
        loading={saving}
        assigneePlaceholder="User ber-hak otorisasi transaksi + limit Ledger ≥ total"
        onRemote={(v) => void submitWithOtor('REMOTE', v)}
        onMeja={(v) => void submitWithOtor('MEJA', v)}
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
                title: 'Cabang',
                dataIndex: 'kodeCabang',
                width: 80,
                render: (v: string | null | undefined) => v?.trim() || '—',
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
              {
                title: 'Keterangan',
                dataIndex: 'keterangan',
                ellipsis: true,
              },
              {
                title: 'ABA',
                key: 'aba',
                width: 180,
                render: (_: unknown, ln: LedgerLokalLinePayload) => abaMarker(ln),
              },
            ]}
          />
        )}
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
