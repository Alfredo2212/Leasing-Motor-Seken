/** Format nominal Rupiah untuk tampilan tabel / detail (bukan export). */
export function formatRp(n: number | null | undefined): string {
  if (n == null || Number.isNaN(Number(n))) return '—'
  return `Rp ${Number(n).toLocaleString('id-ID')}`
}

/**
 * Format accounting: negatif → `(Rp 1.234)`; positif → `Rp 1.234`; null/NaN → `—`.
 * Untuk cell yang butuh class `amountNeg`, wrap hasil di page.
 */
export function formatRpParen(n: number | null | undefined): string {
  if (n == null || Number.isNaN(Number(n))) return '—'
  const v = Number(n)
  const abs = Math.abs(v).toLocaleString('id-ID')
  return v < 0 ? `(Rp ${abs})` : `Rp ${abs}`
}
