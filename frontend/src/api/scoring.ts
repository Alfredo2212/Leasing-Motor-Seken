import { parseJsonSafe, readJsonOrThrow } from './http'
import type { ScoringParameterData } from './scoringParameter'

// Enum — nama nilai sama persis dengan enum backend (com.motokredit.scoring.model).

export type Pekerjaan = 'PENGUSAHA' | 'NON_PENGUSAHA'
export type JenisPemohon = 'PERORANGAN' | 'BADAN_USAHA'
export type JenisKredit = 'KONSUMSI'
export type KepemilikanAgunan = 'MILIK_PEMOHON' | 'MILIK_PIHAK_LAIN'
export type SkemaKredit = 'KTA' | 'NON_KTA'
/** Urutan = urutan baris Rekap 5C. */
export type Aspek5C = 'CHARACTER' | 'CAPACITY' | 'CAPITAL' | 'CONDITION' | 'COLLATERAL'
export type KolomBobot = 'TUNGGAL' | 'PERORANGAN' | 'BADAN_USAHA' | 'PENGUSAHA' | 'NON_PENGUSAHA'
export type TipeIndikator =
  | 'MANUAL'
  | 'PERTUMBUHAN_ASET'
  | 'NPM'
  | 'ISCR'
  | 'DSCR'
  | 'JENIS_AGUNAN'
  | 'RASIO_AGUNAN'
export type StatusRasio = 'OK' | 'DATA_BELUM_LENGKAP' | 'TIDAK_DAPAT_DIHITUNG'
export type SeverityPesan = 'BLOCKING' | 'WARNING'
export type KategoriKelayakan =
  | 'TIDAK_LAYAK'
  | 'KURANG_LAYAK'
  | 'CUKUP_LAYAK'
  | 'LAYAK'
  | 'SANGAT_LAYAK'
export type ScoringStatus = 'DRAFT' | 'FINAL'
export type ScoringPdfJenis = 'nilai-agunan' | 'konsumsi' | 'rekap-5c'

export const ASPEK_5C: Aspek5C[] = ['CHARACTER', 'CAPACITY', 'CAPITAL', 'CONDITION', 'COLLATERAL']

export const MAKS_INDIKATOR = 10
export const MAKS_JENIS_AGUNAN = 15
export const MAKS_SUMBER_HARGA = 3
export const MAKS_FAKTOR = 6
export const MAKS_POS_DANA = 10

/** Cermin Aspek5C.java: kolom bobot dan tipe indikator yang berlaku per aspek. */
export const ASPEK_META: Record<
  Aspek5C,
  { label: string; kolomBobot: KolomBobot[]; tipeDiizinkan: TipeIndikator[] }
> = {
  CHARACTER: { label: 'Character', kolomBobot: ['TUNGGAL'], tipeDiizinkan: ['MANUAL'] },
  CAPACITY: {
    label: 'Capacity',
    kolomBobot: ['PERORANGAN', 'BADAN_USAHA'],
    tipeDiizinkan: ['MANUAL', 'PERTUMBUHAN_ASET', 'NPM', 'ISCR', 'DSCR'],
  },
  CAPITAL: {
    label: 'Capital',
    kolomBobot: ['PENGUSAHA', 'NON_PENGUSAHA'],
    tipeDiizinkan: ['MANUAL'],
  },
  CONDITION: {
    label: 'Condition',
    kolomBobot: ['PENGUSAHA', 'NON_PENGUSAHA'],
    tipeDiizinkan: ['MANUAL'],
  },
  COLLATERAL: {
    label: 'Collateral',
    kolomBobot: ['TUNGGAL'],
    tipeDiizinkan: ['MANUAL', 'JENIS_AGUNAN', 'RASIO_AGUNAN'],
  },
}

export const KOLOM_BOBOT_LABEL: Record<KolomBobot, string> = {
  TUNGGAL: 'Bobot',
  PERORANGAN: 'Perorangan',
  BADAN_USAHA: 'Badan Usaha',
  PENGUSAHA: 'Pengusaha',
  NON_PENGUSAHA: 'Non Pengusaha',
}

export const TIPE_INDIKATOR_LABEL: Record<TipeIndikator, string> = {
  MANUAL: 'Manual',
  PERTUMBUHAN_ASET: 'Otomatis – Pertumbuhan Aset',
  NPM: 'Otomatis – Net Profit Margin',
  ISCR: 'Otomatis – ISCR',
  DSCR: 'Otomatis – DSCR',
  JENIS_AGUNAN: 'Otomatis – Jenis Agunan',
  RASIO_AGUNAN: 'Otomatis – Rasio Agunan',
}

export const PEKERJAAN_LABEL: Record<Pekerjaan, string> = {
  PENGUSAHA: 'Pengusaha',
  NON_PENGUSAHA: 'Non Pengusaha',
}

export const JENIS_PEMOHON_LABEL: Record<JenisPemohon, string> = {
  PERORANGAN: 'Perorangan',
  BADAN_USAHA: 'Badan Usaha',
}

export const JENIS_KREDIT_LABEL: Record<JenisKredit, string> = {
  KONSUMSI: 'Konsumsi',
}

export const KEPEMILIKAN_AGUNAN_LABEL: Record<KepemilikanAgunan, string> = {
  MILIK_PEMOHON: 'Milik Pemohon',
  MILIK_PIHAK_LAIN: 'Milik Pihak Lain',
}

export const SKEMA_KREDIT_LABEL: Record<SkemaKredit, string> = {
  KTA: 'KTA',
  NON_KTA: 'Non KTA',
}

export const KATEGORI_KELAYAKAN: KategoriKelayakan[] = [
  'TIDAK_LAYAK',
  'KURANG_LAYAK',
  'CUKUP_LAYAK',
  'LAYAK',
  'SANGAT_LAYAK',
]

export const KATEGORI_KELAYAKAN_LABEL: Record<KategoriKelayakan, string> = {
  TIDAK_LAYAK: 'Tidak layak',
  KURANG_LAYAK: 'Kurang layak',
  CUKUP_LAYAK: 'Cukup layak',
  LAYAK: 'Layak',
  SANGAT_LAYAK: 'Sangat layak',
}

export const SKALA_LABEL: Record<number, string> = {
  1: 'Tidak baik',
  2: 'Kurang baik',
  3: 'Cukup baik',
  4: 'Baik',
  5: 'Sangat baik',
}

// ---------------------------------------------------------------- Input (ScoringInput.java)
// Semua field boleh null selama Draft. Persen diisi sebagai angka persen (70 = 70%).

export type DataPemohonInput = {
  namaPemohon: string | null
  pekerjaan: Pekerjaan | null
  jenisPemohon: JenisPemohon | null
  /** Selalu KONSUMSI; null dibaca KONSUMSI. */
  jenisKredit: JenisKredit | null
  nominalPermohonan: number | null
  jenisAgunan: string | null
  kepemilikanAgunan: KepemilikanAgunan | null
  skemaKredit: SkemaKredit | null
}

export type SumberHargaInput = { namaSumber: string | null; harga: number | null }

export type FaktorInput = {
  label: string | null
  penjelasan: string | null
  persen: number | null
}

export type NilaiAgunanInput = {
  namaAgunan: string | null
  merek: string | null
  tahunPembuatan: number | null
  peruntukan: string | null
  sumberHarga: SumberHargaInput[] | null
  faktorPengurang: FaktorInput[] | null
  faktorPenambah: FaktorInput[] | null
  /** null = pakai default parameter */
  nilaiLikuidasiPersen: number | null
}

export type PosDanaInput = { label: string | null; jumlah: number | null }

export type KonsumsiInput = {
  penghasilan: PosDanaInput[] | null
  pengeluaran: PosDanaInput[] | null
  /** null = pakai default parameter */
  danaTersediaPersen: number | null
  /** null = pakai default parameter */
  jangkaWaktuBulan: number | null
  /** null = pakai default parameter */
  sukuBungaFlatPerBulanPersen: number | null
  usulanPlafonOverride: boolean
  /** Hanya dibaca bila usulanPlafonOverride true. */
  usulanPlafon: number | null
}

export type KeuanganTahunInput = {
  jumlahAset: number | null
  totalPendapatan: number | null
  labaOperasional: number | null
  labaBersih: number | null
  angsuranPokok12Bulan: number | null
  kewajibanBunga12Bulan: number | null
}

export type KeuanganInput = {
  /** Tahun t; tahunLalu = t-1. */
  tahunData: number | null
  tahunIni: KeuanganTahunInput | null
  tahunLalu: KeuanganTahunInput | null
}

/** skala 1–5; diabaikan untuk indikator otomatis. */
export type IndikatorInput = { skala: number | null; keterangan: string | null }

/** Daftar indikator per aspek sejajar index dengan daftar indikator di parameter snapshot. */
export type ScoringInput = {
  dataPemohon: DataPemohonInput | null
  nilaiAgunan: NilaiAgunanInput | null
  konsumsi: KonsumsiInput | null
  keuangan: KeuanganInput | null
  character: IndikatorInput[] | null
  capacity: IndikatorInput[] | null
  capital: IndikatorInput[] | null
  condition: IndikatorInput[] | null
  collateral: IndikatorInput[] | null
}

// ---------------------------------------------------------------- Hasil (ScoringHasil.java)
// Uang dan skor skala 2; persen sebagai angka persen. null = belum dapat dihitung.

export type FaktorHasil = {
  label: string | null
  penjelasan: string | null
  persen: number | null
  nilai: number | null
}

export type NilaiAgunanHasil = {
  tanpaAgunan: boolean
  /** Jumlah sumber dengan harga > 0 (yang dirata-rata). */
  jumlahSumberHarga: number
  hargaRataRata: number
  faktorPengurang: FaktorHasil[]
  jumlahPengurang: number
  faktorPenambah: FaktorHasil[]
  jumlahPenambah: number
  nilaiAgunan: number
  /** 0 bila Tanpa Agunan, selain itu = nilaiAgunan. */
  hasilTaksasi: number
  nilaiLikuidasiPersen: number | null
  nilaiLikuidasi: number | null
}

export type RencanaUsulanHasil = {
  permohonanKredit: number | null
  /** = nilai likuidasi */
  nilaiAgunan: number | null
  usulanPlafon: number | null
  jangkaWaktuBulan: number | null
}

export type KonsumsiHasil = {
  totalPenghasilan: number
  totalPengeluaran: number
  saldoDana: number
  danaTersediaPersen: number | null
  danaTersedia: number | null
  jangkaWaktuBulan: number | null
  sukuBungaFlatPerBulanPersen: number | null
  plafonTertinggi: number | null
  usulanPlafonOverride: boolean
  usulanPlafon: number | null
  usulanMelebihiPlafon: boolean
  rencanaUsulan: RencanaUsulanHasil
}

/** nilai null bila status bukan OK. */
export type RasioHasil = { nilai: number | null; status: StatusRasio }

export type RasioTahunHasil = {
  npmPersen: RasioHasil
  iscr: RasioHasil
  dscr: RasioHasil
}

export type KeuanganHasil = {
  tahunData: number | null
  tahunSebelumnya: number | null
  pertumbuhanAsetPersen: RasioHasil
  tahunIni: RasioTahunHasil
  tahunLalu: RasioTahunHasil
}

export type IndikatorHasil = {
  label: string
  tipe: TipeIndikator
  /** Persen kolom terpilih; null bila kolom belum diketahui. */
  bobot: number | null
  /** Rasio pembentuk skala otomatis; null untuk MANUAL dan JENIS_AGUNAN. */
  nilaiAcuan: number | null
  /** null untuk MANUAL. */
  statusAcuan: StatusRasio | null
  skala: number | null
  hasil: number | null
  keterangan: string | null
}

export type AspekHasil = {
  aspek: Aspek5C
  /** null bila pilihan pemohon yang menentukan kolom belum diisi. */
  kolomBobot: KolomBobot | null
  indikator: IndikatorHasil[]
  totalBobot: number | null
  jumlahHasil: number | null
  /** min(5, jumlahHasil); untuk Collateral sudah dikurangi faktor pihak lain. */
  skor: number | null
  lengkap: boolean
}

export type CollateralDetailHasil = {
  jenisAgunan: string | null
  skalaJenisAgunan: number | null
  /** Nilai likuidasi. */
  nilaiAgunan: number | null
  usulanPlafon: number | null
  rasioAgunan: number | null
  subtotal: number | null
  milikPihakLain: boolean
  faktorPengurangPersen: number | null
  nilaiPengurang: number | null
  skor: number | null
}

export type RekapBarisHasil = {
  aspek: Aspek5C
  label: string
  bobot: number | null
  skor: number | null
  hasil: number | null
}

export type RekapHasil = {
  skemaKredit: SkemaKredit | null
  pekerjaan: Pekerjaan | null
  baris: RekapBarisHasil[]
  totalBobot: number | null
  totalSkor: number | null
  kategoriSkor: KategoriKelayakan | null
  minimumCollateral: number | null
  /** true bila Non KTA dan skor Collateral < minimum. */
  overrideCollateral: boolean
  kategoriAkhir: KategoriKelayakan | null
  /** Label kategoriAkhir, mis. "Tidak layak". */
  kesimpulan: string | null
  /** Kalimat lengkap untuk laporan. */
  kalimatKesimpulan: string | null
  lengkap: boolean
}

export type ScoringHasil = {
  nilaiAgunan: NilaiAgunanHasil
  konsumsi: KonsumsiHasil
  keuangan: KeuanganHasil
  character: AspekHasil
  capacity: AspekHasil
  capital: AspekHasil
  condition: AspekHasil
  collateral: AspekHasil
  collateralDetail: CollateralDetailHasil
  rekap: RekapHasil
}

/** field: path input (mis. "konsumsi.usulanPlafon", "character[2].skala"); null bila umum. */
export type ScoringPesan = {
  severity: SeverityPesan
  field: string | null
  pesan: string
}

// ---------------------------------------------------------------- DTO (ScoringDtos.java)

/** totalSkor dan kesimpulan null selama Rekap belum lengkap. */
export type ScoringListItem = {
  id: number
  nomorScoring: string
  status: ScoringStatus
  namaPemohon: string
  nominalPermohonan: number | null
  totalSkor: number | null
  kesimpulan: string | null
  kodeCabang: string | null
  createdByUserId: number | null
  createdByName: string | null
  createdAt: string
  updatedAt: string
  finalizedAt: string | null
}

export type ScoringPage = {
  items: ScoringListItem[]
  total: number
  page: number
  size: number
}

export type ScoringDetail = ScoringListItem & {
  input: ScoringInput
  /** Salinan parameter milik record (bukan parameter global saat ini). */
  parameter: ScoringParameterData
  hasil: ScoringHasil
  /** Validasi level final atas data tersimpan. */
  pesan: ScoringPesan[]
}

export type HitungResponse = {
  hasil: ScoringHasil
  pesan: ScoringPesan[]
  /** Tidak ada pesan BLOCKING. */
  bisaDifinalkan: boolean
}

export type ScoringQuery = {
  q?: string
  status?: ScoringStatus
  /** yyyy-MM-dd */
  from?: string
  /** yyyy-MM-dd */
  to?: string
  page?: number
  size?: number
}

// ---------------------------------------------------------------- Error

/** Penolakan validasi (400) dengan daftar pesan per field. */
export class ScoringValidasiError extends Error {
  readonly pesan: ScoringPesan[]

  constructor(message: string, pesan: ScoringPesan[]) {
    super(message)
    this.name = 'ScoringValidasiError'
    this.pesan = pesan
  }
}

/** Seperti readJsonOrThrow, tetapi body {message, pesan[]} dilempar sebagai ScoringValidasiError. */
export async function readScoringJsonOrThrow<T>(
  response: Response,
  fallbackMessage: string,
): Promise<T> {
  if (response.ok) {
    return readJsonOrThrow<T>(response, fallbackMessage)
  }
  const body = await parseJsonSafe(response.clone())
  try {
    return await readJsonOrThrow<T>(response, fallbackMessage)
  } catch (err) {
    if (err instanceof Error && Array.isArray(body.pesan)) {
      throw new ScoringValidasiError(err.message, body.pesan as ScoringPesan[])
    }
    throw err
  }
}

// ---------------------------------------------------------------- Endpoint

function queryString(query: ScoringQuery): string {
  const params = new URLSearchParams()
  if (query.q) params.set('q', query.q)
  if (query.status) params.set('status', query.status)
  if (query.from) params.set('from', query.from)
  if (query.to) params.set('to', query.to)
  if (query.page != null) params.set('page', String(query.page))
  if (query.size != null) params.set('size', String(query.size))
  const text = params.toString()
  return text ? `?${text}` : ''
}

export async function listScoring(query: ScoringQuery): Promise<ScoringPage> {
  const response = await fetch(`/api/pengajuan/scoring${queryString(query)}`, {
    credentials: 'include',
  })
  return readJsonOrThrow<ScoringPage>(response, 'Gagal memuat daftar Scoring')
}

export async function getScoring(id: number): Promise<ScoringDetail> {
  const response = await fetch(`/api/pengajuan/scoring/${id}`, { credentials: 'include' })
  return readJsonOrThrow<ScoringDetail>(response, 'Gagal memuat Scoring')
}

/** Simpan Draft baru; nomor scoring diberikan saat ini. */
export async function createScoring(input: ScoringInput): Promise<ScoringDetail> {
  const response = await fetch('/api/pengajuan/scoring', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(input),
  })
  return readScoringJsonOrThrow<ScoringDetail>(response, 'Gagal menyimpan draft Scoring')
}

export async function updateScoring(id: number, input: ScoringInput): Promise<ScoringDetail> {
  const response = await fetch(`/api/pengajuan/scoring/${id}`, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(input),
  })
  return readScoringJsonOrThrow<ScoringDetail>(response, 'Gagal menyimpan draft Scoring')
}

/** Finalkan data yang sudah tersimpan (simpan dulu perubahan terakhir). */
export async function finalkanScoring(id: number): Promise<ScoringDetail> {
  const response = await fetch(`/api/pengajuan/scoring/${id}/final`, {
    method: 'POST',
    credentials: 'include',
  })
  return readScoringJsonOrThrow<ScoringDetail>(response, 'Gagal memfinalkan Scoring')
}

export async function deleteScoring(id: number): Promise<void> {
  const response = await fetch(`/api/pengajuan/scoring/${id}`, {
    method: 'DELETE',
    credentials: 'include',
  })
  await readJsonOrThrow<unknown>(response, 'Gagal menghapus Scoring')
}

/**
 * Hitung live tanpa menyimpan. Dengan `id`, hitung memakai parameter snapshot record itu;
 * tanpa id memakai parameter global saat ini (scoring baru).
 */
export async function hitungScoring(
  input: ScoringInput,
  id?: number | null,
  signal?: AbortSignal,
): Promise<HitungResponse> {
  const query = id != null ? `?id=${id}` : ''
  const response = await fetch(`/api/pengajuan/scoring/hitung${query}`, {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(input),
    signal,
  })
  return readJsonOrThrow<HitungResponse>(response, 'Gagal menghitung Scoring')
}

/** Hanya untuk scoring FINAL; backend menolak (409) bila masih DRAFT. */
export function scoringPdfUrl(id: number, jenis: ScoringPdfJenis): string {
  return `/api/pengajuan/scoring/${id}/pdf/${jenis}`
}

export async function fetchScoringPdfBlob(id: number, jenis: ScoringPdfJenis): Promise<Blob> {
  const response = await fetch(scoringPdfUrl(id, jenis), { credentials: 'include' })
  if (!response.ok) {
    await readJsonOrThrow<unknown>(response, 'Gagal memuat PDF Scoring')
  }
  return response.blob()
}
