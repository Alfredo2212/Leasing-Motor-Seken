import type { SuratPkField, SuratPkPerubahan } from '../../../api/suratPk'

/** Perubahan di layar yang belum disimpan. `nilai` disimpan apa adanya selama diketik. */
export type Edit = { revert: true } | { revert: false; nilai: string }
export type Edits = Record<string, Edit>

export const ANGKA_BIASA = new Set(['JATUH_TEMPO_HARI', 'TAHUN', 'JANGKA_WAKTU'])

export function baku(field: SuratPkField, nilai: string | null): string | null {
  const v = (nilai ?? '').trim()
  if (!v) return null
  if (field.tipe === 'ANGKA' && /^-?\d+(\.\d+)?$/.test(v)) {
    return v.replace(/^(-?)0+(?=\d)/, '$1').replace(/(\.\d*?)0+$/, '$1').replace(/\.$/, '')
  }
  return v
}

/** Nilai asli field, mengikuti perubahan di layar pada field sumbernya. */
export function nilaiAsli(
  field: SuratPkField,
  edits: Edits,
  semua: Map<string, SuratPkField>,
  hariTanggal: Record<string, string | null>,
): string | null {
  if (field.asliRumus) {
    const ktp = semua.get('ALAMAT_KTP')
    if (ktp) return nilaiEfektif(ktp, edits, ktp.nilaiAsli)
  }
  if (field.ikutTanggal) {
    const tgl = semua.get('TANGGAL')
    const e = edits.TANGGAL
    if (tgl && e) {
      const t = nilaiEfektif(tgl, edits, tgl.nilaiAsli)
      if (t && t in hariTanggal) return hariTanggal[t]
    }
  }
  return field.nilaiAsli
}

export function nilaiEfektif(field: SuratPkField, edits: Edits, asli: string | null): string | null {
  const e = edits[field.kode]
  if (e) return e.revert ? asli : baku(field, e.nilai)
  return field.diubah ? field.nilai : asli
}

export function sedangDiubah(field: SuratPkField, edits: Edits): boolean {
  const e = edits[field.kode]
  if (!e) return field.diubah
  if (e.revert) return false
  return !field.manual || baku(field, e.nilai) != null
}

export function editRevert(field: SuratPkField): Edit | undefined {
  return field.diubah ? { revert: true } : undefined
}

/** Menentukan perubahan baru setelah user mengetik. */
export function editKetik(
  field: SuratPkField,
  edits: Edits,
  asli: string | null,
  ketikan: string,
): Edit | undefined {
  const v = baku(field, ketikan)
  const diubah = sedangDiubah(field, edits)
  if (field.manual && v == null) return editRevert(field)
  if (field.diubah && diubah && v === field.nilai && ketikan === (v ?? '')) return undefined
  if (!diubah && v === asli) return editRevert(field)
  return { revert: false, nilai: ketikan }
}

export function daftarPerubahan(fields: SuratPkField[], edits: Edits): SuratPkPerubahan[] {
  const hasil: SuratPkPerubahan[] = []
  for (const f of fields) {
    const e = edits[f.kode]
    if (!e) continue
    if (e.revert) {
      if (f.diubah) hasil.push({ kode: f.kode, nilai: null, revert: true })
      continue
    }
    const nilai = baku(f, e.nilai)
    if (f.diubah && nilai === f.nilai) continue
    hasil.push({ kode: f.kode, nilai, revert: false })
  }
  return hasil
}

export function salahIsian(field: SuratPkField, edits: Edits): string | null {
  const e = edits[field.kode]
  if (!e || e.revert || field.tipe !== 'ANGKA') return null
  const v = baku(field, e.nilai)
  if (v == null) return null
  if (!/^\d{1,15}(\.\d{1,10})?$/.test(v)) return 'Isi dengan angka yang valid.'
  if (field.kode === 'JATUH_TEMPO_HARI' && (!/^\d+$/.test(v) || Number(v) < 1 || Number(v) > 31)) {
    return 'Isi angka 1 sampai 31.'
  }
  if (ANGKA_BIASA.has(field.kode) && v.includes('.')) return 'Isi dengan bilangan bulat.'
  return null
}

/** "1500000.5" → "1.500.000,5" */
export function tampilAngka(kode: string, nilai: string): string {
  const [bulat, desimal] = nilai.split('.')
  const ribuan = ANGKA_BIASA.has(kode) ? bulat : bulat.replace(/\B(?=(\d{3})+(?!\d))/g, '.')
  return desimal === undefined ? ribuan : `${ribuan},${desimal}`
}

/** Kebalikan tampilAngka. Titik dianggap pemisah ribuan dan koma sebagai desimal. */
export function bacaAngka(kode: string, teks: string): string {
  if (ANGKA_BIASA.has(kode)) return teks.replace(/\D/g, '').slice(0, 15)
  const [bulat, ...sisa] = teks.replace(/[^\d,]/g, '').split(',')
  const b = bulat.replace(/^0+(?=\d)/, '').slice(0, 15)
  return sisa.length ? `${b || '0'}.${sisa.join('').slice(0, 2)}` : b
}

/** Keadaan satu field di layar. */
export type Keadaan = {
  field: SuratPkField
  nilai: string | null
  diubah: boolean
  /** Nilai disalin rumus dari field yang diisi staf. */
  salinanStaf?: boolean
}

export type StatusField = 'TERISI' | 'KOSONG' | 'DIUBAH' | 'RUMUS' | 'OPSIONAL'

export const PESAN_KOSONG = 'Masih ada data kosong. File tetap bisa diunduh.'

/** "-" dari data sumber dianggap kosong; "-" yang diisi staf dianggap terisi. */
export function terisi({ field, nilai, diubah, salinanStaf }: Keadaan): boolean {
  const v = (nilai ?? '').trim()
  if (!v) return false
  return diubah || !!salinanStaf || field.tipe !== 'TEKS' || v !== '-'
}

export function statusField(k: Keadaan): StatusField {
  if (!terisi(k)) return k.field.opsional ? 'OPSIONAL' : 'KOSONG'
  if (k.diubah && !k.field.manual) return 'DIUBAH'
  if (k.field.asliRumus && !k.diubah) return 'RUMUS'
  return 'TERISI'
}

export type Kelengkapan = { total: number; terisi: number; kosong: SuratPkField[]; lengkap: boolean }

export function kelengkapan(daftar: Keadaan[]): Kelengkapan {
  const dihitung = daftar.filter((k) => !k.field.opsional)
  const kosong = dihitung.filter((k) => !terisi(k)).map((k) => k.field)
  return {
    total: dihitung.length,
    terisi: dihitung.length - kosong.length,
    kosong,
    lengkap: kosong.length === 0,
  }
}

/** Keadaan yang akan masuk Excel. Saat Simpan & Unduh, nama penyimpan ikut berganti. */
export function keadaanUnduhan(k: Keadaan, akanDisimpan: boolean): Keadaan {
  return akanDisimpan && !k.diubah && k.field.setelahSimpan
    ? { ...k, nilai: k.field.setelahSimpan }
    : k
}

/** Komponen total K50 yang kosong tetapi membuat total tetap tampak wajar. */
export function komponenTotalKosong(kosong: SuratPkField[]): SuratPkField[] {
  return kosong.filter((f) => f.kode === 'BUNGA' || f.kode === 'ADMINISTRASI')
}

/** Rumus K50 template: K45 − K46 + K49 + K48. Sel kosong dihitung 0 seperti di Excel. */
export function totalSewaBeli(nilai: (kode: string) => string | null): number {
  const n = (kode: string) => {
    const v = Number(nilai(kode) ?? 0)
    return Number.isFinite(v) ? v : 0
  }
  const total = n('HARGA_OTR') - n('UANG_MUKA') + n('ADMINISTRASI') + n('BUNGA')
  return Math.round(total * 1000) / 1000
}

/** Petunjuk singkat untuk mengisi field yang kosong. */
export function petunjukIsi(k: Keadaan, bolehEdit: boolean): string | null {
  const { field } = k
  if (terisi(k)) return null
  if (field.terkunci) return bolehEdit ? 'Pilih agunan terlebih dahulu.' : null
  if (field.setelahSimpan) return `Terisi otomatis dengan ${field.setelahSimpan} setelah disimpan.`
  if (field.manual) {
    if (!bolehEdit) return null
    return field.opsional ? 'Isi bila ada.' : 'Isi langsung di sini.'
  }
  if (k.diubah) {
    return bolehEdit ? 'Sengaja dikosongkan. Isi di sini atau tekan Kembalikan.' : 'Sengaja dikosongkan.'
  }
  const asal = field.asal ? `Belum ada di data ${field.asal}.` : 'Data sumber kosong.'
  return bolehEdit ? `${asal} Isi di sini untuk surat ini.` : asal
}

export type RencanaSalin = { isi: { field: SuratPkField; nilai: string }[]; tertimpa: SuratPkField[] }

/** Isian yang akan disalin ke form. Nilai yang sudah sama dilewati. */
export function rencanaSalin(
  salinan: { kode: string; nilai: string }[],
  keadaan: Map<string, Keadaan>,
): RencanaSalin {
  const rencana: RencanaSalin = { isi: [], tertimpa: [] }
  for (const s of salinan) {
    const k = keadaan.get(s.kode)
    if (!k || k.nilai === s.nilai) continue
    rencana.isi.push({ field: k.field, nilai: s.nilai })
    if (k.nilai != null) rencana.tertimpa.push(k.field)
  }
  return rencana
}

/** Mempertahankan perubahan di layar setelah data dimuat ulang. */
export function pertahankanEdits(edits: Edits, fields: SuratPkField[], agunanSama: boolean): Edits {
  const hasil: Edits = {}
  for (const f of fields) {
    const e = edits[f.kode]
    if (!e || f.terkunci || (f.kendaraan && !agunanSama)) continue
    hasil[f.kode] = e
  }
  return hasil
}
