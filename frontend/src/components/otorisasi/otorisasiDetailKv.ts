import type { OtorisasiDetail } from '../../api/otorisasi'
import { formatOtorisasiDt, formatOtorisasiRp, jenisOtorisasiLabel } from './otorisasiUi'

export type OtorisasiKvRow = { label: string; value: string }

function formatRpUnknown(n: unknown) {
  if (n == null || n === '') return '-'
  const num = typeof n === 'number' ? n : Number(n)
  if (Number.isNaN(num)) return String(n)
  return `Rp ${num.toLocaleString('id-ID')}`
}

export function parseOtorisasiSnapshot(
  json: string | null | undefined,
): Record<string, unknown> | null {
  if (!json) return null
  try {
    const v = JSON.parse(json) as unknown
    if (v && typeof v === 'object' && !Array.isArray(v)) {
      return v as Record<string, unknown>
    }
    return null
  } catch {
    return null
  }
}

/** Keys already covered by detail header / primary grid — skip in snapshot extras. */
const SKIP_SNAPSHOT_KEYS = new Set([
  'pengajuId',
  'pengajuUsername',
  'pengajuNama',
  'assigneeId',
  'assigneeUsername',
  'assigneeNama',
  'jenis',
])

const MONEY_KEYS = new Set([
  'plafon',
  'nominal',
  'pokokComponent',
  'sisaPokokEf',
  'bungaComponent',
  'dasarPenalty',
  'penaltyAmount',
  'dendaComponent',
  'total',
  'totalJadwal',
  'harga',
  'hargaLama',
  'hargaBaru',
  'nilaiTaksasi',
])

const SNAPSHOT_LABELS: Record<string, string> = {
  loanId: 'ID Kredit',
  loanContractId: 'ID Kredit',
  noReferensiInternal: 'No. Referensi',
  nomorKontrak: 'No. Kontrak',
  nomorRekeningKredit: 'No. Rekening Kredit',
  debtorId: 'ID Debitur',
  plafon: 'Plafon',
  tenorBulan: 'Tenor (bulan)',
  sukuBungaFlat: 'Bunga flat (% p.a.)',
  statusSaatAjukan: 'Status saat diajukan',
  nominal: 'Nominal',
  metode: 'Metode pembayaran',
  keterangan: 'Keterangan transaksi',
  tanggalSistem: 'Tanggal sistem',
  limitJenis: 'Jenis limit / transaksi',
  alasan: 'Alasan',
  kode: 'Kode transaksi',
  sourceTxnCode: 'Kode transaksi asal',
  sourceTable: 'Tabel sumber',
  sourceId: 'ID sumber',
  reversalId: 'ID Reversal',
  earlyPayoffId: 'ID Pelunasan',
  modeBunga: 'Mode bunga',
  modePenalty: 'Mode penalty',
  penaltyPct: 'Penalty (%)',
  pokokComponent: 'Komponen pokok',
  sisaPokokEf: 'Sisa Pokok Ef.',
  bungaComponent: 'Komponen bunga',
  dasarPenalty: 'Dasar penalty',
  penaltyAmount: 'Jumlah penalty',
  dendaComponent: 'Komponen denda',
  total: 'Total pelunasan',
  cutoffJto: 'Cutoff JTO',
  n: 'Hari proporsional (n)',
  N: 'Hari periode (N)',
  coaBankLeafId: 'COA Bank (leaf)',
  nomorRekening: 'Nomor rekening',
  bungaPa: 'Bunga (% p.a.)',
  pembukaanRekening: 'Pembukaan rekening',
  penutupanRekening: 'Penutupan rekening',
  inventarisJenis: 'Jenis inventaris',
  inventarisJenisLabel: 'Jenis inventaris',
  transaksiJenisLabel: 'Jenis transaksi',
  jangkaWaktuBulan: 'Jangka waktu (bulan)',
  amorMulai: 'Amor mulai',
  amorMulaiLabel: 'Amor mulai',
  modeAmor: 'Mode amortisasi',
  coaPair1DebetId: 'COA Pair 1 Debet',
  coaPair1KreditId: 'COA Pair 1 Kredit',
  coaPair2DebetId: 'COA Pair 2 Debet',
  coaPair2KreditId: 'COA Pair 2 Kredit',
  masterParentCoaId: 'Induk COA Master',
  jtPertama: 'JT pertama',
  jtTerakhir: 'JT terakhir',
  totalJadwal: 'Total jadwal amor',
  persediaanId: 'ID Persediaan',
  hargaLama: 'Harga lama',
  hargaBaru: 'Harga baru',
  nilaiTaksasi: 'Nilai taksasi',
  coaDebetKeluarId: 'COA Debet keluar',
  coaTitipanId: 'COA Titipan Nasabah',
  coaTitipanLabel: 'COA Titipan Nasabah',
  kodeCabangPersediaan: 'Cabang persediaan',
  kodeCabangNorek: 'Cabang rekening',
  coaKreditPersediaanId: 'COA Kredit Persediaan',
  label: 'Label',
  subjek: 'Subjek',
}

function labelFor(key: string) {
  return SNAPSHOT_LABELS[key] ?? key
}

function formatSnapValue(key: string, value: unknown): string {
  if (value == null) return '-'
  if (MONEY_KEYS.has(key)) return formatRpUnknown(value)
  if (key === 'tenorBulan' || key === 'jangkaWaktuBulan') return `${value} bulan`
  if (key === 'sukuBungaFlat' || key === 'penaltyPct') return `${value}%`
  if (typeof value === 'boolean') return value ? 'Ya' : 'Tidak'
  if (typeof value === 'object') {
    try {
      return JSON.stringify(value)
    } catch {
      return String(value)
    }
  }
  return String(value)
}

/** Primary Info Transaksi rows (detail fields + key snapshot fields). */
export function buildOtorisasiPrimaryRows(
  detail: OtorisasiDetail,
  snap: Record<string, unknown> | null,
): OtorisasiKvRow[] {
  const rows: OtorisasiKvRow[] = [
    { label: 'Jenis', value: jenisOtorisasiLabel(detail.jenis) },
    { label: 'Status request', value: detail.status },
    { label: 'Jalur', value: detail.jalur || '-' },
    { label: 'Pengaju', value: detail.pengajuNama ?? '-' },
    { label: 'Assignee', value: detail.assigneeNama ?? '-' },
    { label: 'Diajukan', value: formatOtorisasiDt(detail.createdAt) },
  ]
  if (detail.decidedAt) {
    rows.push({ label: 'Diputus', value: formatOtorisasiDt(detail.decidedAt) })
  }

  const ref =
    detail.noReferensiInternal ??
    (snap?.noReferensiInternal != null ? String(snap.noReferensiInternal) : null)
  if (ref) rows.push({ label: 'No. Referensi', value: ref })

  if (detail.debtorNama) {
    rows.push({ label: 'Debitur / Nasabah', value: detail.debtorNama })
  }

  if (detail.jenis === 'DROPPING_KREDIT') {
    if (detail.plafon != null) rows.push({ label: 'Plafon', value: formatOtorisasiRp(detail.plafon) })
    if (detail.tenorBulan != null) {
      rows.push({ label: 'Tenor', value: `${detail.tenorBulan} bulan` })
    }
    if (detail.sukuBungaFlat != null) {
      rows.push({ label: 'Bunga flat', value: `${detail.sukuBungaFlat}% p.a.` })
    }
    if (detail.loanStatus) {
      rows.push({ label: 'Status kredit', value: detail.loanStatus })
    }
    if (detail.loanContractId != null) {
      rows.push({ label: 'ID Kredit', value: String(detail.loanContractId) })
    }
  } else {
    const nominal = snap?.nominal
    const total = snap?.total
    if (nominal != null) {
      rows.push({ label: 'Nominal', value: formatRpUnknown(nominal) })
    } else if (total != null) {
      rows.push({ label: 'Total', value: formatRpUnknown(total) })
    } else if (detail.plafon != null) {
      rows.push({ label: 'Plafon / nominal', value: formatOtorisasiRp(detail.plafon) })
    }

    const norek = snap?.nomorRekeningKredit
    if (norek != null) rows.push({ label: 'No. Rekening Kredit', value: String(norek) })

    const kontrak = snap?.nomorKontrak
    if (kontrak != null) rows.push({ label: 'No. Kontrak', value: String(kontrak) })

    const metode = snap?.metode
    if (metode != null) rows.push({ label: 'Metode', value: String(metode) })

    const limitJenis = snap?.limitJenis
    if (limitJenis != null) rows.push({ label: 'Jenis limit', value: String(limitJenis) })

    const inventarisJenisLabel = snap?.inventarisJenisLabel
    if (inventarisJenisLabel != null) {
      rows.push({ label: 'Jenis inventaris', value: String(inventarisJenisLabel) })
    }
    const transaksiJenisLabel = snap?.transaksiJenisLabel
    if (transaksiJenisLabel != null && inventarisJenisLabel == null) {
      rows.push({ label: 'Jenis transaksi', value: String(transaksiJenisLabel) })
    }

    const alasan = snap?.alasan
    if (alasan != null) rows.push({ label: 'Alasan', value: String(alasan) })

    if (detail.loanStatus) {
      rows.push({ label: 'Status kredit', value: detail.loanStatus })
    }
  }

  if (detail.lastOtorKeterangan) {
    rows.push({ label: 'Keterangan otor terakhir', value: detail.lastOtorKeterangan })
  }

  return rows
}

/** Snapshot extras not already shown in primary rows. */
export function buildOtorisasiSnapshotExtras(
  detail: OtorisasiDetail,
  snap: Record<string, unknown> | null,
): OtorisasiKvRow[] {
  if (!snap) return []

  const shown = new Set<string>(['noReferensiInternal', 'pengajuNama', 'assigneeNama'])
  if (detail.jenis === 'DROPPING_KREDIT') {
    shown.add('plafon')
    shown.add('tenorBulan')
    shown.add('sukuBungaFlat')
    shown.add('loanId')
    shown.add('loanContractId')
    shown.add('statusSaatAjukan')
    shown.add('debtorId')
  } else {
    shown.add('nominal')
    shown.add('total')
    shown.add('nomorRekeningKredit')
    shown.add('nomorKontrak')
    shown.add('metode')
    shown.add('limitJenis')
    shown.add('alasan')
    shown.add('inventarisJenis')
    shown.add('inventarisJenisLabel')
    shown.add('transaksiJenisLabel')
  }

  const extras: OtorisasiKvRow[] = []
  for (const [key, value] of Object.entries(snap)) {
    if (SKIP_SNAPSHOT_KEYS.has(key) || shown.has(key)) continue
    if (value == null || value === '') continue
    extras.push({ label: labelFor(key), value: formatSnapValue(key, value) })
  }
  return extras
}
