import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type { RincianAbaRow, RincianAbaTabunganLeaf } from '../api/rincianAba'

export type RincianAbaExportFilters = {
  status: 'SEMUA' | 'AKTIF' | 'NONAKTIF'
  balance: 'SEMUA' | 'BALANCE' | 'TIDAK_BALANCE'
  search: string
}

export type RincianAbaExportRow = {
  coaKode: string
  coaNama: string
  coaSaldo: number
  balanceLabel: string
  nomorRekening: string
  nominal: number
  bungaPa: number
  tanggalBuka: string
  keteranganSistem: string
  keteranganUser: string
  status: string
}

function formatRp(n: number | null | undefined): string {
  if (n == null || Number.isNaN(Number(n))) return '—'
  return `Rp ${Number(n).toLocaleString('id-ID')}`
}

function formatRpPlain(n: number | null | undefined): string | number {
  if (n == null || Number.isNaN(Number(n))) return ''
  return Number(n)
}

function formatDate(iso: string | null | undefined): string {
  if (!iso) return '—'
  const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(iso)
  if (m) return `${m[3]}/${m[2]}/${m[1]}`
  return iso
}

function formatBunga(n: number | null | undefined): string {
  if (n == null || Number.isNaN(Number(n))) return '—'
  return Number(n).toLocaleString('id-ID', { maximumFractionDigits: 4 })
}

function aktifRow(leaf: RincianAbaTabunganLeaf): RincianAbaRow | null {
  return leaf.rows.find((r) => r.status === 'AKTIF') ?? null
}

/** Label Balance selaras UI: Balance! / (selisih id-ID) / — */
export function formatBalanceLabel(leaf: RincianAbaTabunganLeaf): string {
  const aktif = aktifRow(leaf)
  if (!aktif) return '—'
  if (leaf.balance === true) return 'Balance!'
  const selisih = Number(aktif.nominal) - Number(leaf.coaSaldo)
  return `(${Math.abs(selisih).toLocaleString('id-ID')})`
}

function labelStatusFilter(v: RincianAbaExportFilters['status']): string {
  switch (v) {
    case 'AKTIF':
      return 'Aktif'
    case 'NONAKTIF':
      return 'Nonaktif'
    default:
      return 'Semua'
  }
}

function labelBalanceFilter(v: RincianAbaExportFilters['balance']): string {
  switch (v) {
    case 'BALANCE':
      return 'Balance'
    case 'TIDAK_BALANCE':
      return 'Tidak Balance'
    default:
      return 'Semua'
  }
}

function safeFilenamePart(value: string | null | undefined, fallback: string): string {
  const cleaned = (value ?? '').replace(/[^\w.-]+/g, '_').replace(/^_+|_+$/g, '')
  return cleaned.slice(0, 64) || fallback
}

function exportFilename(ext: 'xlsx' | 'pdf'): string {
  const stamp = safeFilenamePart(new Date().toISOString().slice(0, 10), 'export')
  return `rincian-aba-tabungan-${stamp}.${ext}`
}

const HEADERS = [
  'No.',
  'COA Kode',
  'COA Nama',
  'Saldo COA',
  'Balance',
  'Nomor Rekening',
  'Nominal',
  'Bunga (% p.a.)',
  'Tanggal Buka',
  'Keterangan Sistem',
  'Keterangan User',
  'Status',
] as const

/** Flatten leaf terfilter → baris export (satu baris per rekening). */
export function buildRincianAbaTabunganExportRows(
  leaves: RincianAbaTabunganLeaf[],
): RincianAbaExportRow[] {
  const out: RincianAbaExportRow[] = []
  for (const leaf of leaves) {
    const balanceLabel = formatBalanceLabel(leaf)
    for (const row of leaf.rows) {
      out.push({
        coaKode: leaf.coaKode,
        coaNama: leaf.coaNama,
        coaSaldo: Number(leaf.coaSaldo ?? 0),
        balanceLabel,
        nomorRekening: row.nomorRekening ?? '',
        nominal: Number(row.nominal ?? 0),
        bungaPa: Number(row.bungaPa ?? 0),
        tanggalBuka: row.tanggalBuka ?? '',
        keteranganSistem: row.keteranganSistem ?? '',
        keteranganUser: row.keteranganUser ?? '',
        status: row.status ?? '',
      })
    }
  }
  return out
}

function excelBodyRow(r: RincianAbaExportRow, index: number): (string | number)[] {
  return [
    index + 1,
    r.coaKode,
    r.coaNama,
    formatRpPlain(r.coaSaldo),
    r.balanceLabel,
    r.nomorRekening,
    formatRpPlain(r.nominal),
    r.bungaPa,
    formatDate(r.tanggalBuka),
    r.keteranganSistem,
    r.keteranganUser,
    r.status,
  ]
}

function pdfBodyRow(r: RincianAbaExportRow, index: number): string[] {
  return [
    String(index + 1),
    r.coaKode || '—',
    r.coaNama || '—',
    formatRp(r.coaSaldo),
    r.balanceLabel || '—',
    r.nomorRekening || '—',
    formatRp(r.nominal),
    formatBunga(r.bungaPa),
    formatDate(r.tanggalBuka),
    r.keteranganSistem || '—',
    r.keteranganUser || '—',
    r.status || '—',
  ]
}

function filterSummary(filters: RincianAbaExportFilters): string {
  const q = filters.search.trim()
  return [
    `Status: ${labelStatusFilter(filters.status)}`,
    `Balance: ${labelBalanceFilter(filters.balance)}`,
    q ? `Cari: ${q}` : 'Cari: —',
  ].join(' · ')
}

export function exportRincianAbaTabunganExcel(
  leaves: RincianAbaTabunganLeaf[],
  filters: RincianAbaExportFilters,
  meta?: { parentLabel?: string | null },
  filename?: string,
) {
  const rows = buildRincianAbaTabunganExportRows(leaves)
  const sheet = XLSX.utils.aoa_to_sheet([
    ['Rincian ABA — Tabungan'],
    [`Induk: ${meta?.parentLabel?.trim() || '—'}`],
    [filterSummary(filters)],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [`Jumlah baris: ${rows.length}`],
    [],
    [...HEADERS],
    ...rows.map((r, i) => excelBodyRow(r, i)),
    ...(rows.length === 0 ? [['', 'Tidak ada data sesuai filter.']] : []),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Tabungan')
  XLSX.writeFile(book, filename ?? exportFilename('xlsx'))
}

export function exportRincianAbaTabunganPdf(
  leaves: RincianAbaTabunganLeaf[],
  filters: RincianAbaExportFilters,
  meta?: { parentLabel?: string | null },
  filename?: string,
) {
  const rows = buildRincianAbaTabunganExportRows(leaves)
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  doc.setFontSize(14)
  doc.text('Rincian ABA — Tabungan', 40, 36)
  doc.setFontSize(9)
  doc.setTextColor(100)
  doc.text(`Induk: ${meta?.parentLabel?.trim() || '—'}`, 40, 52)
  doc.text(
    `${filterSummary(filters)} · ${rows.length} baris · Diekspor: ${new Date().toLocaleString('id-ID')}`,
    40,
    66,
  )
  doc.setTextColor(0)

  autoTable(doc, {
    startY: 78,
    head: [[...HEADERS]],
    body: rows.map((r, i) => pdfBodyRow(r, i)),
    styles: { fontSize: 7, cellPadding: 2.5, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      0: { halign: 'center', cellWidth: 28 },
      3: { halign: 'right' },
      6: { halign: 'right' },
      7: { halign: 'right' },
    },
  })

  if (rows.length === 0) {
    const finalY =
      (doc as jsPDF & { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? 96
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Tidak ada data sesuai filter.', 40, finalY + 16)
    doc.setTextColor(0)
  }

  doc.save(filename ?? exportFilename('pdf'))
}
