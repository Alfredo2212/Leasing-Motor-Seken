type ErrBody = { message?: string }

async function parseJsonSafe(response: Response): Promise<ErrBody & Record<string, unknown>> {
  try {
    return await response.json()
  } catch {
    return {}
  }
}

async function api<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
    ...init,
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Permintaan gagal')
  }
  return body as T
}

export type NominatifListItem = {
  loanContractId: number
  nomorRekeningKredit: string | null
  nomorKontrak: string | null
  noReferensiInternal: string
  debtorCif: string | null
  debtorNama: string | null
  productId: number | null
  productKode: string | null
  productNama: string | null
  status: string
  plafon: number | null
  sisaPokokEff: number
  sisaPokok: number
  sisaBunga: number
  denda: number
  saldoTitipan: number | null
  kolSaatIni: number | null
  kolCif: number | null
  maxHariTunggak: number
  tenorBulan: number | null
  tanggalMulai: string | null
  kodeCabang: string | null
}

export type NominatifListResponse = {
  tanggalSistem: string
  items: NominatifListItem[]
  posisi: string
  tanggalTutupBuku: string
}

export type NominatifListParams = {
  q?: string
  status?: string[]
  productId?: number
  kol?: number[]
  kolCif?: number[]
  tglMulaiFrom?: string
  tglMulaiTo?: string
  outstandingOnly?: boolean
  posisi?: string
  cabang?: string
}

export function isNominatifPosisi(value: string | null | undefined): value is string {
  if (!value || !/^\d{4}-\d{2}-\d{2}$/.test(value)) return false
  const [y, m, d] = value.split('-').map(Number)
  if (!y || m < 1 || m > 12 || d < 1 || d > 31) return false
  const dt = new Date(Date.UTC(y, m - 1, d))
  return dt.getUTCFullYear() === y && dt.getUTCMonth() === m - 1 && dt.getUTCDate() === d
}

export type NominatifAgunan = {
  id: number
  jenisKendaraan: string | null
  merk: string | null
  tipe: string | null
  tahunPembuatan: number | null
  nomorPolisi: string | null
  nomorMesin: string | null
  nomorRangka: string | null
  nilaiTaksasi: number | null
}

export type NominatifJadwalRingkas = {
  totalAngsuran: number
  lunas: number
  belumJatuhTempo: number
  jatuhTempo: number
  tunggak: number
  sebagian: number
  angsuranPokokBulan: number
  angsuranBungaBulan: number
  totalAngsuranBulan: number
  totalKewajibanAngsuran: number
}

export type NominatifAngsuranRiwayat = {
  id: number
  sumber: string
  businessDate: string
  potongPokok: number
  potongBunga: number
  potongDenda: number
  totalPotong: number
  saldoTitipanSebelum: number
  saldoTitipanSesudah: number
  statusBarisSebelum: string | null
  statusBarisSesudah: string | null
  urutanPemotongan: string | null
  eodRunId: number | null
  keterangan: string | null
}

export type NominatifJadwalBerjalanBaris = {
  id: number
  noAngsuran: number
  tglJatuhTempo: string
  pokok: number
  bunga: number
  total: number
  sisaPokok: number
  sisaBunga: number
  denda: number
  hariTunggak: number
  hariTunggakLibur: number
  status: string
  aktif: boolean
  riwayat: NominatifAngsuranRiwayat[]
}

export type NominatifJadwalBerjalanPosisi = {
  noAngsuranAktif: number | null
  statusAktif: string | null
  tglJatuhTempoAktif: string | null
  ringkas: string
}

export type NominatifJadwalBerjalan = {
  posisi: NominatifJadwalBerjalanPosisi | null
  baris: NominatifJadwalBerjalanBaris[]
}

export type NominatifDetail = {
  tanggalSistem: string
  loanContractId: number
  noReferensiInternal: string
  nomorKontrak: string | null
  nomorRekeningKredit: string | null
  status: string
  debtorCif: string | null
  debtorNik: string | null
  debtorNama: string | null
  productId: number | null
  productKode: string | null
  productNama: string | null
  metodeBunga: string
  tujuanPenggunaan: string | null
  hargaKendaraan: number | null
  uangMuka: number | null
  plafon: number | null
  tenorBulan: number | null
  sukuBungaFlat: number | null
  tanggalPengajuan: string | null
  targetPencairan: string | null
  tanggalMulai: string | null
  kolSaatIni: number | null
  kolCif: number | null
  maxHariTunggak: number
  sisaPokokEff: number
  saldoTitipan: number | null
  sisaPokok: number
  sisaBunga: number
  denda: number
  saldoPpkaTercatat: number | null
  ltvPercent: number | null
  jadwalRingkas: NominatifJadwalRingkas
  jadwalBerjalan: NominatifJadwalBerjalan
  agunan: NominatifAgunan[]
  posisi: string
  tanggalTutupBuku: string
  agunanTersedia: boolean
}

export async function listNominatifKredit(
  params: NominatifListParams = {},
): Promise<NominatifListResponse> {
  const qs = new URLSearchParams()
  if (params.q?.trim()) qs.set('q', params.q.trim())
  if (params.status?.length) {
    for (const s of params.status) qs.append('status', s)
  }
  if (params.productId != null && !Number.isNaN(params.productId)) {
    qs.set('productId', String(params.productId))
  }
  if (params.kol?.length) {
    for (const k of params.kol) qs.append('kol', String(k))
  }
  if (params.kolCif?.length) {
    for (const k of params.kolCif) qs.append('kolCif', String(k))
  }
  if (params.tglMulaiFrom) qs.set('tglMulaiFrom', params.tglMulaiFrom)
  if (params.tglMulaiTo) qs.set('tglMulaiTo', params.tglMulaiTo)
  if (params.outstandingOnly) qs.set('outstandingOnly', 'true')
  if (isNominatifPosisi(params.posisi)) qs.set('posisi', params.posisi)
  if (params.cabang?.trim()) qs.set('cabang', params.cabang.trim())
  const suffix = qs.toString() ? `?${qs.toString()}` : ''
  return api(`/api/laporan/nominatif-kredit${suffix}`)
}

export async function getNominatifKreditDetail(
  loanContractId: number,
  posisi?: string | null,
): Promise<NominatifDetail> {
  const qs = isNominatifPosisi(posisi) ? `?posisi=${posisi}` : ''
  return api(`/api/laporan/nominatif-kredit/${loanContractId}${qs}`)
}
