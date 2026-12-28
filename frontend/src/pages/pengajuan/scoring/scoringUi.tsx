import { Alert, InputNumber, Tag, Typography } from 'antd'
import type { ReactNode } from 'react'
import {
  ASPEK_5C,
  KATEGORI_KELAYAKAN,
  KATEGORI_KELAYAKAN_LABEL,
  MAKS_FAKTOR,
  MAKS_POS_DANA,
  MAKS_SUMBER_HARGA,
  fetchScoringPdfBlob,
  type Aspek5C,
  type DataPemohonInput,
  type FaktorInput,
  type IndikatorInput,
  type KategoriKelayakan,
  type KeuanganInput,
  type KeuanganTahunInput,
  type KolomBobot,
  type KonsumsiInput,
  type NilaiAgunanInput,
  type PosDanaInput,
  type ScoringHasil,
  type ScoringInput,
  type ScoringPdfJenis,
  type ScoringPesan,
  type ScoringStatus,
  type SumberHargaInput,
} from '../../../api/scoring'
import type { ScoringParameterData } from '../../../api/scoringParameter'

const { Text } = Typography

// ---------------------------------------------------------------- input wizard

/** ScoringInput tanpa blok null dan dengan jumlah baris tetap (seperti Excel). */
export type InputLengkap = {
  dataPemohon: DataPemohonInput
  nilaiAgunan: NilaiAgunanInput & {
    sumberHarga: SumberHargaInput[]
    faktorPengurang: FaktorInput[]
    faktorPenambah: FaktorInput[]
  }
  konsumsi: KonsumsiInput & { penghasilan: PosDanaInput[]; pengeluaran: PosDanaInput[] }
  keuangan: KeuanganInput & { tahunIni: KeuanganTahunInput; tahunLalu: KeuanganTahunInput }
  character: IndikatorInput[]
  capacity: IndikatorInput[]
  capital: IndikatorInput[]
  condition: IndikatorInput[]
  collateral: IndikatorInput[]
}

export type AspekKey = 'character' | 'capacity' | 'capital' | 'condition' | 'collateral'

export const ASPEK_KEY: Record<Aspek5C, AspekKey> = {
  CHARACTER: 'character',
  CAPACITY: 'capacity',
  CAPITAL: 'capital',
  CONDITION: 'condition',
  COLLATERAL: 'collateral',
}

export type Ubah = (fn: (d: InputLengkap) => void) => void

/** Penanda isian dari pesan /hitung untuk satu path field. */
export type StatusField = (path: string) => 'error' | 'warning' | undefined

export type StepProps = {
  input: InputLengkap
  param: ScoringParameterData
  hasil: ScoringHasil | null
  readOnly: boolean
  ubah: Ubah
  statusField: StatusField
}

function pad<T>(list: (T | null)[] | null | undefined, jumlah: number, kosong: () => T): T[] {
  const out = (list ?? []).slice(0, jumlah).map((v) => v ?? kosong())
  while (out.length < jumlah) out.push(kosong())
  return out
}

const tahunKosong = (): KeuanganTahunInput => ({
  jumlahAset: null,
  totalPendapatan: null,
  labaOperasional: null,
  labaBersih: null,
  angsuranPokok12Bulan: null,
  kewajibanBunga12Bulan: null,
})

const faktorKosong = (): FaktorInput => ({ label: null, penjelasan: null, persen: null })
const posKosong = (): PosDanaInput => ({ label: null, jumlah: null })
const indikatorKosong = (): IndikatorInput => ({ skala: null, keterangan: null })

/** Lengkapi input tersimpan (atau kosong) sesuai jumlah baris dan indikator parameter. */
export function lengkapiInput(
  input: ScoringInput | null,
  param: ScoringParameterData,
): InputLengkap {
  const p = input?.dataPemohon
  const na = input?.nilaiAgunan
  const k = input?.konsumsi
  const ku = input?.keuangan
  return {
    dataPemohon: {
      namaPemohon: p?.namaPemohon ?? null,
      pekerjaan: p?.pekerjaan ?? null,
      jenisPemohon: p?.jenisPemohon ?? null,
      jenisKredit: 'KONSUMSI',
      nominalPermohonan: p?.nominalPermohonan ?? null,
      jenisAgunan: p?.jenisAgunan ?? null,
      kepemilikanAgunan: p?.kepemilikanAgunan ?? null,
      skemaKredit: p?.skemaKredit ?? null,
    },
    nilaiAgunan: {
      namaAgunan: na?.namaAgunan ?? null,
      merek: na?.merek ?? null,
      tahunPembuatan: na?.tahunPembuatan ?? null,
      peruntukan: na?.peruntukan ?? null,
      sumberHarga: pad(na?.sumberHarga, MAKS_SUMBER_HARGA, () => ({
        namaSumber: null,
        harga: null,
      })),
      faktorPengurang: pad(na?.faktorPengurang, MAKS_FAKTOR, faktorKosong),
      faktorPenambah: pad(na?.faktorPenambah, MAKS_FAKTOR, faktorKosong),
      nilaiLikuidasiPersen: na?.nilaiLikuidasiPersen ?? null,
    },
    konsumsi: {
      penghasilan: pad(k?.penghasilan, MAKS_POS_DANA, posKosong),
      pengeluaran: pad(k?.pengeluaran, MAKS_POS_DANA, posKosong),
      danaTersediaPersen: k?.danaTersediaPersen ?? null,
      jangkaWaktuBulan: k?.jangkaWaktuBulan ?? null,
      sukuBungaFlatPerBulanPersen: k?.sukuBungaFlatPerBulanPersen ?? null,
      usulanPlafonOverride: k?.usulanPlafonOverride ?? false,
      usulanPlafon: k?.usulanPlafon ?? null,
    },
    keuangan: {
      tahunData: ku?.tahunData ?? null,
      tahunIni: { ...tahunKosong(), ...(ku?.tahunIni ?? {}) },
      tahunLalu: { ...tahunKosong(), ...(ku?.tahunLalu ?? {}) },
    },
    character: pad(input?.character, param.character.length, indikatorKosong),
    capacity: pad(input?.capacity, param.capacity.length, indikatorKosong),
    capital: pad(input?.capital, param.capital.length, indikatorKosong),
    condition: pad(input?.condition, param.condition.length, indikatorKosong),
    collateral: pad(input?.collateral, param.collateral.length, indikatorKosong),
  }
}

/** Scoring baru: nilai default parameter langsung terisi agar terlihat dan dapat diubah. */
export function inputBaru(param: ScoringParameterData): InputLengkap {
  const input = lengkapiInput(null, param)
  const d = param.defaultInput
  input.nilaiAgunan.nilaiLikuidasiPersen = d.nilaiLikuidasiPersen
  input.konsumsi.danaTersediaPersen = d.danaTersediaPersen
  input.konsumsi.jangkaWaktuBulan = d.jangkaWaktuBulan
  input.konsumsi.sukuBungaFlatPerBulanPersen = d.sukuBungaFlatPerBulanPersen
  return input
}

export function kolomUntuk(aspek: Aspek5C, input: InputLengkap): KolomBobot | null {
  switch (aspek) {
    case 'CHARACTER':
    case 'COLLATERAL':
      return 'TUNGGAL'
    case 'CAPACITY':
      return input.dataPemohon.jenisPemohon
    case 'CAPITAL':
    case 'CONDITION':
      return input.dataPemohon.pekerjaan
  }
}

// ---------------------------------------------------------------- langkah wizard

export const STEP_JUDUL = [
  'Data Pemohon',
  'Nilai Agunan',
  'Konsumsi',
  'Character',
  'Capacity',
  'Capital',
  'Collateral',
  'Condition',
  'Rekap 5C',
] as const

export const STEP_REKAP = STEP_JUDUL.length - 1

const STEP_ASPEK: Record<Aspek5C, number> = {
  CHARACTER: 3,
  CAPACITY: 4,
  CAPITAL: 5,
  COLLATERAL: 6,
  CONDITION: 7,
}

/** Langkah wizard untuk path field pesan; pesan tanpa field masuk ke Rekap 5C. */
export function stepUntukField(field: string | null): number {
  const akar = field?.match(/^[a-zA-Z]+/)?.[0]
  switch (akar) {
    case 'dataPemohon':
      return 0
    case 'nilaiAgunan':
      return 1
    case 'konsumsi':
      return 2
    case 'keuangan':
      return STEP_ASPEK.CAPACITY
    default: {
      const aspek = ASPEK_5C.find((a) => ASPEK_KEY[a] === akar)
      return aspek ? STEP_ASPEK[aspek] : STEP_REKAP
    }
  }
}

export function stepPertamaBlocking(pesan: ScoringPesan[]): number | null {
  const steps = pesan.filter((p) => p.severity === 'BLOCKING').map((p) => stepUntukField(p.field))
  return steps.length ? Math.min(...steps) : null
}

// ---------------------------------------------------------------- format

export function fmtRupiah(v: number | null | undefined): string {
  if (v == null) return '—'
  return `Rp ${Math.round(v).toLocaleString('id-ID')}`
}

export function fmtSkor(v: number | null | undefined): string {
  if (v == null) return '—'
  return v.toLocaleString('id-ID', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

export function fmtPersen(v: number | null | undefined): string {
  if (v == null) return '—'
  return `${v.toLocaleString('id-ID', { maximumFractionDigits: 4 })}%`
}

export function fmtAngka(v: number | null | undefined): string {
  if (v == null) return '—'
  return v.toLocaleString('id-ID', { maximumFractionDigits: 2 })
}

export function fmtTanggal(iso: string | null | undefined): string {
  if (!iso) return '—'
  return new Intl.DateTimeFormat('id-ID', {
    timeZone: 'Asia/Jakarta',
    dateStyle: 'medium',
  }).format(new Date(iso))
}

export function fmtWaktu(iso: string | null | undefined): string {
  if (!iso) return '—'
  return new Intl.DateTimeFormat('id-ID', {
    timeZone: 'Asia/Jakarta',
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(iso))
}

// ---------------------------------------------------------------- input angka

/** "21531100,4" → "21.531.100,4"; titik selalu pemisah ribuan, koma desimal (maks. 2). */
function formatRupiahTeks(teks: string): string {
  const negatif = teks.trim().startsWith('-')
  const [bulat, ...sisa] = teks.replace(/[^\d,]/g, '').split(',')
  const ribuan = bulat.replace(/^0+(?=\d)/, '').replace(/\B(?=(\d{3})+(?!\d))/g, '.')
  const desimal = sisa.length ? `,${sisa.join('').slice(0, 2)}` : ''
  return `${negatif ? '-' : ''}${ribuan}${desimal}`
}

function bulatkan(v: number | null, digit: number): number | null {
  if (v == null || !Number.isFinite(v)) return null
  const f = 10 ** digit
  return Math.round(v * f) / f
}

export function RupiahInput({
  value,
  onChange,
  disabled,
  status,
  bolehNegatif = false,
  placeholder,
  width = '100%',
}: {
  value: number | null
  onChange: (v: number | null) => void
  disabled?: boolean
  status?: 'error' | 'warning'
  bolehNegatif?: boolean
  placeholder?: string
  width?: number | string
}) {
  return (
    <InputNumber<number>
      style={{ width }}
      prefix="Rp"
      min={bolehNegatif ? undefined : 0}
      value={value}
      disabled={disabled}
      status={status}
      placeholder={placeholder}
      controls={false}
      formatter={(v, info) =>
        info.userTyping
          ? formatRupiahTeks(info.input)
          : v == null || `${v}` === ''
            ? ''
            : formatRupiahTeks(`${v}`.replace('.', ','))
      }
      parser={(t) => (t ?? '').replace(/[^\d,-]/g, '').replace(',', '.') as unknown as number}
      onChange={(v) => onChange(bulatkan(v, 2))}
    />
  )
}

export function PersenInput({
  value,
  onChange,
  disabled,
  status,
  digit = 2,
  width = 140,
}: {
  value: number | null
  onChange: (v: number | null) => void
  disabled?: boolean
  status?: 'error' | 'warning'
  digit?: number
  width?: number | string
}) {
  return (
    <InputNumber<number>
      style={{ width }}
      min={0}
      max={100}
      step={1}
      addonAfter="%"
      value={value}
      disabled={disabled}
      status={status}
      onChange={(v) => onChange(bulatkan(v, digit))}
    />
  )
}

// ---------------------------------------------------------------- tampilan

export const KESIMPULAN_WARNA: Record<KategoriKelayakan, string> = {
  TIDAK_LAYAK: 'red',
  KURANG_LAYAK: 'orange',
  CUKUP_LAYAK: 'gold',
  LAYAK: 'green',
  SANGAT_LAYAK: 'cyan',
}

/** Kesimpulan tersimpan berupa label ("Tidak layak"); warnanya dicari dari label kategori. */
export function KesimpulanTag({ kesimpulan }: { kesimpulan: string | null | undefined }) {
  if (!kesimpulan) return <Text type="secondary">—</Text>
  const kategori = KATEGORI_KELAYAKAN.find(
    (k) => KATEGORI_KELAYAKAN_LABEL[k].toLowerCase() === kesimpulan.trim().toLowerCase(),
  )
  return <Tag color={kategori ? KESIMPULAN_WARNA[kategori] : undefined}>{kesimpulan}</Tag>
}

export function StatusScoringTag({ status }: { status: ScoringStatus }) {
  return status === 'FINAL' ? <Tag color="green">Final</Tag> : <Tag color="blue">Draft</Tag>
}

/** Nilai hasil hitung yang ditampilkan di samping input (seperti sel rumus di Excel). */
export function NilaiHitung({ children, strong }: { children: ReactNode; strong?: boolean }) {
  return (
    <Text strong={strong} style={{ fontVariantNumeric: 'tabular-nums' }}>
      {children}
    </Text>
  )
}

/**
 * Pesan /hitung untuk satu langkah. Sebelum percobaan Finalkan pertama, pesan BLOCKING
 * ditampilkan sebagai "belum lengkap" (kuning), sesudahnya merah.
 */
export function PesanLangkah({
  pesan,
  tegas,
}: {
  pesan: ScoringPesan[]
  tegas: boolean
}) {
  const blocking = pesan.filter((p) => p.severity === 'BLOCKING')
  const warning = pesan.filter((p) => p.severity === 'WARNING')
  const daftar = (items: ScoringPesan[]) => (
    <ul style={{ margin: 0, paddingLeft: 18 }}>
      {items.map((p, i) => (
        <li key={`${i}-${p.field}-${p.pesan}`}>{p.pesan}</li>
      ))}
    </ul>
  )
  return (
    <>
      {blocking.length > 0 ? (
        <Alert
          type={tegas ? 'error' : 'warning'}
          showIcon
          message={
            tegas
              ? 'Perbaiki isian berikut sebelum memfinalkan'
              : 'Belum lengkap untuk difinalkan'
          }
          description={daftar(blocking)}
        />
      ) : null}
      {warning.length > 0 ? (
        <Alert type="warning" showIcon message="Peringatan" description={daftar(warning)} />
      ) : null}
    </>
  )
}

// ---------------------------------------------------------------- cetak

export const PDF_SCORING: { jenis: ScoringPdfJenis; label: string }[] = [
  { jenis: 'nilai-agunan', label: 'Nilai Agunan' },
  { jenis: 'konsumsi', label: 'Konsumsi' },
  { jenis: 'rekap-5c', label: 'Rekap 5C' },
]

/** Buka PDF di tab baru (sama seperti cetak Denah Lokasi). */
export async function cetakScoringPdf(id: number, jenis: ScoringPdfJenis): Promise<void> {
  const blob = await fetchScoringPdfBlob(id, jenis)
  const url = URL.createObjectURL(blob)
  window.open(url, '_blank', 'noopener')
  window.setTimeout(() => URL.revokeObjectURL(url), 60_000)
}
