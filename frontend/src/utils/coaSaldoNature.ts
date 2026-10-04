/** Delta natureNet setelah mutasi Debet/Kredit (selaras NeracaService.natureNet). */
export function natureDeltaAfterJurnal(
  kode: string | null | undefined,
  sumDebet: number,
  sumKredit: number,
): number {
  const root = kode && kode.length > 0 ? kode.charAt(0) : '?'
  const d = Number.isFinite(sumDebet) ? sumDebet : 0
  const c = Number.isFinite(sumKredit) ? sumKredit : 0
  if (root === '1' || root === '5') return d - c
  if (root === '2' || root === '3' || root === '4') return c - d
  return d - c
}

/** true jika saldo + delta < 0 (sumber dana jadi negatif). */
export function wouldGoNegative(
  saldo: number | null | undefined,
  kode: string | null | undefined,
  sumDebet: number,
  sumKredit: number,
): boolean {
  if (saldo == null || !Number.isFinite(saldo)) return false
  const delta = natureDeltaAfterJurnal(kode, sumDebet, sumKredit)
  return saldo + delta < -0.000001
}
