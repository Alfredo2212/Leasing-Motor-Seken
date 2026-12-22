/** Stable report keys — must match backend LaporanReportKeys. */
export type LaporanReportKey =
  | 'JURNAL'
  | 'BUKU_BESAR'
  | 'ANGSURAN'
  | 'NOMINATIF_KREDIT'
  | 'NASABAH'
  | 'AGUNAN'
  | 'TRANSAKSI'
  | 'INVENTARIS'
  | 'BDD'
  | 'PERSEDIAAN'
  | 'KAS_KASANAH'

export type ColumnPositionHint = 'normal' | 'alwaysFirst' | 'alwaysLast'

/** Frontend catalog entry — source of truth for available columns. */
export type ReportColumnDef = {
  key: string
  label: string
  defaultVisible: boolean
  defaultOrder: number
  locked: boolean
  exportable: boolean
  positionHint: ColumnPositionHint
}

/** Persisted company preference for one column (no label/locked). */
export type ReportColumnPref = {
  key: string
  visible: boolean
  order: number
}

export type ReportColumnPrefs = {
  reportKey: LaporanReportKey
  columns: ReportColumnPref[]
}
