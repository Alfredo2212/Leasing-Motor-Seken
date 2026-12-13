import type {
  LedgerLokalPersediaanHint,
  LedgerLokalPersediaanUnitOption,
} from '../api/transaksi'

export const PESAN_DUPLIKAT_JUAL =
  'Unit yang sama tidak boleh dijual lebih dari sekali dalam satu jurnal.'

function money(n: number): number {
  return Math.round((n + Number.EPSILON) * 100) / 100
}

/** Kredit + leaf di bawah induk Persediaan Kendaraan → pemilih satu unit. */
export function isJualPersediaan(
  hint: LedgerLokalPersediaanHint | undefined,
  side: 'D' | 'C',
): boolean {
  return side === 'C' && !!hint?.leafUnderPersediaanKendaraan
}

export function findUnitOption(
  hint: LedgerLokalPersediaanHint | undefined,
  id: number | undefined,
): LedgerLokalPersediaanUnitOption | undefined {
  if (id == null || !hint?.units?.length) return undefined
  return hint.units.find((u) => u.id === id)
}

export function duplicateJualIds(
  rows: { persediaanId?: number | null }[] | undefined,
): Set<number> {
  const seen = new Set<number>()
  const dup = new Set<number>()
  for (const r of rows ?? []) {
    if (r?.persediaanId == null) continue
    if (seen.has(r.persediaanId)) dup.add(r.persediaanId)
    else seen.add(r.persediaanId)
  }
  return dup
}

export function jualUnitMarker(persediaanId: number | null | undefined): string | null {
  if (persediaanId == null) return null
  return `Jual unit #${persediaanId}`
}

type JualRow = {
  nominal?: number
  kodeCabang?: string
  persediaanId?: number
}

/** Kredit persediaan lengkap bila unit terpilih, nominal = harga, cabang = cabang unit. */
export function jualKreditComplete(
  row: JualRow,
  hint: LedgerLokalPersediaanHint | undefined,
): boolean {
  if (row.persediaanId == null) return false
  const unit = findUnitOption(hint, row.persediaanId)
  if (!unit || !Number.isFinite(unit.harga)) return false
  if (typeof row.nominal !== 'number' || !Number.isFinite(row.nominal)) return false
  if (money(row.nominal) !== money(unit.harga)) return false
  return (row.kodeCabang ?? '').trim() === unit.kodeCabang.trim()
}

type JualPayload = {
  nominal: number
  kodeCabang?: string | null
  persediaanId?: number | null
}

/** Isi persediaanId dan kunci nominal serta cabang dari opsi unit. */
export function applyJualKreditLine<T extends JualPayload>(
  base: T,
  persediaanId: number | undefined,
  hint: LedgerLokalPersediaanHint | undefined,
): T {
  base.persediaanId = persediaanId
  const unit = findUnitOption(hint, persediaanId)
  if (unit && Number.isFinite(unit.harga)) {
    base.nominal = money(unit.harga)
    base.kodeCabang = unit.kodeCabang.trim()
  }
  return base
}
