import { readJsonOrThrow } from './http'

export type SuratPkKredit = {
  id: number
  noReferensi: string | null
  nomorKontrak: string | null
  cif: string | null
  namaNasabah: string | null
  kodeProduk: string | null
  status: string
  kodeCabang: string | null
}

export type SuratPkField = {
  kode: string
  label: string
  sel: string
  tipe: 'TEKS' | 'ANGKA' | 'TANGGAL'
  jenis: 'JELAS' | 'AMBIGU' | 'MANUAL'
  /** Angka bertitik desimal atau tanggal ISO; null bila kosong. */
  nilai: string | null
  sumber: string
  /** Sel mempertahankan rumus template; nilai adalah hasilnya. */
  rumus: boolean
  /** Nilai yang dipakai bila perubahan dikembalikan. */
  nilaiAsli: string | null
  asliRumus: boolean
  ikutTanggal: boolean
  diubah: boolean
  manual: boolean
  wajib: boolean
  kendaraan: boolean
  terkunci: boolean
  asliBerubah: boolean
  nilaiAsliLama: string | null
  /** Tidak dihitung dalam kelengkapan. */
  opsional: boolean
  /** Data master asal nilai otomatis. */
  asal: string | null
  /** Nilai asli yang berlaku setelah form ini disimpan, bila berbeda. */
  setelahSimpan: string | null
}

export type SuratPkAgunan = {
  id: number
  merkTipe: string | null
  nomorPolisi: string | null
  nomorBpkb: string | null
}

export type SuratPkPerubahan = { kode: string; nilai: string | null; revert: boolean }

export type SuratPkSimpan = {
  versi: number
  nasabahId: number
  agunanId: number | null
  perubahan: SuratPkPerubahan[]
}

/** Data di server sudah berbeda dari yang tampil; form perlu dimuat ulang. */
export class SuratPkBentrokError extends Error {}

export type SuratPkBagian = {
  kode: string
  label: string
  fields: SuratPkField[]
}

export type SuratPkDetail = {
  kredit: SuratPkKredit
  tanggalSistem: string
  jumlahAgunan: number
  agunanId: number | null
  agunan: SuratPkAgunan[]
  nasabahId: number
  versi: number
  bolehSimpan: boolean
  disimpanOleh: string | null
  disimpanPada: string | null
  pemberitahuan: string[]
  bagian: SuratPkBagian[]
  /** Sumber salinan dari Surat PK lain milik nasabah yang sama. */
  salinan: SuratPkSalinan | null
}

export type SuratPkSalinan = {
  kreditId: number
  noReferensi: string | null
  disimpanPada: string
  nilai: { kode: string; nilai: string }[]
}

export type SuratPkRiwayat = { diunduhOleh: string | null; diunduhPada: string }

const BASE = '/api/pengajuan/surat-pk/kredit'

export async function cariKreditSuratPk(q?: string, cabang?: string | null): Promise<SuratPkKredit[]> {
  const params = new URLSearchParams()
  if (q) params.set('q', q)
  if (cabang) params.set('cabang', cabang)
  const query = params.toString()
  const response = await fetch(query ? `${BASE}?${query}` : BASE, { credentials: 'include' })
  return readJsonOrThrow<SuratPkKredit[]>(response, 'Gagal memuat daftar kredit')
}

async function bacaDetail(response: Response, pesan: string): Promise<SuratPkDetail> {
  try {
    return await readJsonOrThrow<SuratPkDetail>(response, pesan)
  } catch (err) {
    if (response.status === 409 && err instanceof Error) throw new SuratPkBentrokError(err.message)
    throw err
  }
}

export async function getSuratPk(id: number, agunanId?: number): Promise<SuratPkDetail> {
  const query = agunanId == null ? '' : `?agunanId=${agunanId}`
  return bacaDetail(await fetch(`${BASE}/${id}${query}`, { credentials: 'include' }), 'Gagal memuat Surat PK')
}

export async function simpanSuratPk(id: number, body: SuratPkSimpan): Promise<SuratPkDetail> {
  const response = await fetch(`${BASE}/${id}`, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
  return bacaDetail(response, 'Gagal menyimpan Surat PK')
}

export async function getRiwayatSuratPk(id: number): Promise<SuratPkRiwayat[]> {
  const response = await fetch(`${BASE}/${id}/riwayat`, { credentials: 'include' })
  return readJsonOrThrow<SuratPkRiwayat[]>(response, 'Gagal memuat riwayat unduhan')
}

export async function getHariTanggal(tanggal: string): Promise<string | null> {
  const response = await fetch(
    `/api/pengajuan/surat-pk/hari-tanggal?tanggal=${encodeURIComponent(tanggal)}`,
    { credentials: 'include' },
  )
  return (await readJsonOrThrow<{ teks: string | null }>(response, 'Gagal menghitung hari dan tanggal')).teks
}

function namaFileDari(header: string | null): string {
  const encoded = header?.match(/filename\*=UTF-8''([^;]+)/i)?.[1]
  if (encoded) {
    try {
      return decodeURIComponent(encoded.trim())
    } catch {
      // Pakai nama cadangan di bawah.
    }
  }
  return header?.match(/filename="?([^";]+)"?/i)?.[1] ?? 'Surat-PK.xlsx'
}

/** Mengunduh Excel Surat PK dan mengembalikan nama filenya. */
export async function unduhSuratPk(id: number): Promise<string> {
  const response = await fetch(`${BASE}/${id}/excel`, { credentials: 'include' })
  if (!response.ok) {
    await readJsonOrThrow<unknown>(response, 'Gagal mengunduh Excel Surat PK')
  }
  const namaFile = namaFileDari(response.headers.get('Content-Disposition'))
  const url = URL.createObjectURL(await response.blob())
  const link = document.createElement('a')
  link.href = url
  link.download = namaFile
  document.body.appendChild(link)
  link.click()
  link.remove()
  window.setTimeout(() => URL.revokeObjectURL(url), 1000)
  return namaFile
}

export type SuratPkMappingPilihan = { kode: string; label: string; perluKonstanta: boolean }

export type SuratPkMappingBaris = {
  kode: string
  label: string
  sel: string
  sumber: string
  konstanta: string | null
  bawaan: boolean
  sumberBawaan: string
  konstantaBawaan: string | null
  pilihan: SuratPkMappingPilihan[]
}

export type SuratPkMapping = {
  versi: number
  diubahOleh: string | null
  diubahPada: string | null
  baris: SuratPkMappingBaris[]
}

export type SuratPkMappingPerubahan = {
  kode: string
  sumber: string
  konstanta: string | null
  bawaan: boolean
}

const MAPPING = '/api/master/kredit/surat-pk'

export async function getSuratPkMapping(): Promise<SuratPkMapping> {
  const response = await fetch(MAPPING, { credentials: 'include' })
  return readJsonOrThrow<SuratPkMapping>(response, 'Gagal memuat pengaturan Surat PK')
}

export async function simpanSuratPkMapping(
  versi: number,
  perubahan: SuratPkMappingPerubahan[],
): Promise<SuratPkMapping> {
  const response = await fetch(MAPPING, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ versi, perubahan }),
  })
  try {
    return await readJsonOrThrow<SuratPkMapping>(response, 'Gagal menyimpan pengaturan Surat PK')
  } catch (err) {
    if (response.status === 409 && err instanceof Error) throw new SuratPkBentrokError(err.message)
    throw err
  }
}
