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
}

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
  bagian: SuratPkBagian[]
}

const BASE = '/api/pengajuan/surat-pk/kredit'

export async function cariKreditSuratPk(q?: string, cabang?: string | null): Promise<SuratPkKredit[]> {
  const params = new URLSearchParams()
  if (q) params.set('q', q)
  if (cabang) params.set('cabang', cabang)
  const query = params.toString()
  const response = await fetch(query ? `${BASE}?${query}` : BASE, { credentials: 'include' })
  return readJsonOrThrow<SuratPkKredit[]>(response, 'Gagal memuat daftar kredit')
}

export async function getSuratPk(id: number): Promise<SuratPkDetail> {
  const response = await fetch(`${BASE}/${id}`, { credentials: 'include' })
  return readJsonOrThrow<SuratPkDetail>(response, 'Gagal memuat Surat PK')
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
