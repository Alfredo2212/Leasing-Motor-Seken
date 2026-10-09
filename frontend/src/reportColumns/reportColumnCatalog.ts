import type { LaporanReportKey, ReportColumnDef } from './types'

/**
 * Catalog of columns per report.
 * Phase 1: empty stubs — Phase 2+ fills JURNAL / BUKU_BESAR / dll.
 */
export const REPORT_COLUMN_CATALOG: Record<LaporanReportKey, ReportColumnDef[]> = {
  JURNAL: [],
  BUKU_BESAR: [],
  ANGSURAN: [],
  NOMINATIF_KREDIT: [],
  NASABAH: [],
  AGUNAN: [],
  TRANSAKSI: [],
  INVENTARIS: [],
  BDD: [],
}

export const LAPORAN_REPORT_KEYS: LaporanReportKey[] = [
  'JURNAL',
  'BUKU_BESAR',
  'ANGSURAN',
  'NOMINATIF_KREDIT',
  'NASABAH',
  'AGUNAN',
  'TRANSAKSI',
  'INVENTARIS',
  'BDD',
]

/** Indonesian labels for Setting UI report picker. */
export const LAPORAN_REPORT_LABELS: Record<LaporanReportKey, string> = {
  JURNAL: 'Laporan Jurnal',
  BUKU_BESAR: 'Laporan Buku Besar',
  ANGSURAN: 'Laporan Angsuran',
  NOMINATIF_KREDIT: 'Laporan Nominatif Kredit',
  NASABAH: 'Laporan Nasabah',
  AGUNAN: 'Laporan Agunan',
  TRANSAKSI: 'Laporan Transaksi',
  INVENTARIS: 'Laporan Inventaris',
  BDD: 'Laporan BDD',
}

export function getReportColumnCatalog(reportKey: LaporanReportKey): ReportColumnDef[] {
  return REPORT_COLUMN_CATALOG[reportKey] ?? []
}
