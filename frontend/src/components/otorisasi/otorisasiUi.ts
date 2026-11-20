/** Shared otorisasi UI helpers (modal / readonly / stack). */

export function jenisOtorisasiLabel(jenis: string) {
  switch (jenis) {
    case 'DROPPING_KREDIT':
      return 'Dropping Kredit'
    case 'OTOR_TELLER':
    case 'OTOR_TRANSAKSI':
      return 'Otorisasi Transaksi'
    case 'OTOR_REVERSAL':
      return 'Otorisasi Reversal'
    case 'OTOR_PELUNASAN_DIPERCEPAT':
      return 'Pelunasan Dipercepat'
    case 'PENGKINIAN_DATA':
      return 'Pengkinian Data'
    case 'OTOR_PERSEDIAAN':
      return 'Otorisasi Persediaan'
    default:
      return jenis
  }
}

export function formatOtorisasiRp(n: number | null | undefined) {
  if (n == null) return '-'
  return `Rp ${n.toLocaleString('id-ID')}`
}

export function formatOtorisasiDt(iso: string | null | undefined) {
  if (!iso) return '-'
  try {
    return new Date(iso).toLocaleString('id-ID')
  } catch {
    return iso
  }
}
