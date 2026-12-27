import { parseOtorisasiSnapshot } from '../components/otorisasi/otorisasiDetailKv'
import type { PrintValidasiHeader } from './types'

export const PRINT_HEADER_GAGAL =
  'Header cetak validasi gagal disusun. Transaksi tetap berhasil.'

const JENIS_SETUJU_POSTING = new Set([
  'OTOR_TRANSAKSI',
  'OTOR_REVERSAL',
  'OTOR_PELUNASAN_DIPERCEPAT',
  'DROPPING_KREDIT',
])

/**
 * SETUJU yang selalu memposting jurnal. Pengkinian data tidak. Persediaan: convert/mutasi
 * selalu; pengkinian hanya jika snapshot mengubah harga.
 */
export function setujuMengharapkanHeaderCetak(
  jenis: string | null | undefined,
  snapshotRingkas?: string | null,
): boolean {
  const key = (jenis ?? '').trim()
  if (JENIS_SETUJU_POSTING.has(key)) {
    return true
  }
  if (key !== 'OTOR_PERSEDIAAN') {
    return false
  }
  const snap = parseOtorisasiSnapshot(snapshotRingkas)
  const subjek = typeof snap?.subjek === 'string' ? snap.subjek : ''
  if (subjek === 'PERSEDIAAN_CONVERT' || subjek === 'PERSEDIAAN_MUTASI') {
    return true
  }
  return persediaanHargaBerubah(snap)
}

function persediaanHargaBerubah(snap: Record<string, unknown> | null): boolean {
  if (!snap) return false
  const lama = snap.hargaLama
  const baru = snap.hargaBaru
  if (lama == null || baru == null) return false
  return Number(lama) !== Number(baru)
}

export type OfferOtorPrintResult = 'offered' | 'failed' | 'none'

export function offerPrintSetelahSetujuOtor(opts: {
  jenis: string | null | undefined
  snapshotRingkas?: string | null
  header: PrintValidasiHeader | null | undefined
  offer: (header: PrintValidasiHeader) => void
  discard: () => void
  showError: (text: string) => void
}): OfferOtorPrintResult {
  if (opts.header) {
    opts.offer(opts.header)
    return 'offered'
  }
  opts.discard()
  if (setujuMengharapkanHeaderCetak(opts.jenis, opts.snapshotRingkas)) {
    opts.showError(PRINT_HEADER_GAGAL)
    return 'failed'
  }
  return 'none'
}
