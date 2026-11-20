import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type {
  RincianAbaDepositoLeaf,
  RincianAbaRow,
  RincianAbaTabunganLeaf,
} from '../api/rincianAba'
import {
  drawPdfLetterhead,
  excelLetterheadPreamble,
  loadLetterheadAssets,
} from './companyLetterhead'

/** Filter export Tabungan & Giro (tanpa Balance — selalu balance). */
export type RincianAbaDemandExportFilters = {
  status: 'SEMUA' | 'AKTIF' | 'NONAKTIF'
  search: string
  cabang: string
}

/** Filter export Deposito (termasuk Balance). */
export type RincianAbaExportFilters = RincianAbaDemandExportFilters & {
  balance: 'SEMUA' | 'BALANCE' | 'TIDAK_BALANCE'
}

export type RincianAbaExportRow = {
  coaKode: string
  coaNama: string
  coaSaldo: number
  nomorRekening: string
  nominal: number
  bungaPa: number
  tanggalBuka: string
  keteranganSistem: string
  keteranganUser: string
  status: string
}

export type RincianAbaDepositoExportRow = RincianAbaExportRow & {
  balanceLabel: string
  jangkaWaktuBulan: number | null
  tanggalJatuhTempo: string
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

/** Sum nominal AKTIF (Deposito Balance). */
export function sumAktifNominal(rows: RincianAbaRow[]): number {
  return rows
    .filter((r) => r.status === 'AKTIF')
    .reduce((acc, r) => acc + Number(r.nominal ?? 0), 0)
}

/** Label Balance Deposito: sum(AKTIF) vs saldo COA. */
export function formatDepositoBalanceLabel(leaf: RincianAbaDepositoLeaf): string {
  if (leaf.balance === true) return 'Balance!'
  const selisih = sumAktifNominal(leaf.rows) - Number(leaf.coaSaldo)
  return `(${Math.abs(selisih).toLocaleString('id-ID')})`
}

function labelStatusFilter(v: RincianAbaDemandExportFilters['status']): string {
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

function exportFilename(
  jenis: 'tabungan' | 'giro' | 'deposito',
  cabang: string,
  ext: 'xlsx' | 'pdf',
): string {
  const cab = safeFilenamePart(cabang || '001', '001')
  return `rincian-aba-${jenis}-${cab}.${ext}`
}

/** Header kolom demand-deposit — shared by Tabungan & Giro (tanpa Balance). */
const HEADERS_DEMAND = [
  'No.',
  'COA Kode',
  'COA Nama',
  'Saldo COA',
  'Nomor Rekening',
  'Nominal',
  'Bunga (% p.a.)',
  'Tanggal Buka',
  'Keterangan Sistem',
  'Keterangan User',
  'Status',
] as const

const HEADERS_DEPOSITO = [
  'No.',
  'COA Kode',
  'COA Nama',
  'Saldo COA',
  'Balance',
  'Nomor Rekening',
  'Nominal',
  'Bunga (% p.a.)',
  'Jangka Waktu (bln)',
  'Tanggal Buka',
  'Jatuh Tempo',
  'Keterangan Sistem',
  'Keterangan User',
  'Status',
] as const

/** Flatten leaf terfilter → baris export (satu baris per rekening). shared by Tabungan & Giro. */
export function buildRincianAbaDemandExportRows(
  leaves: RincianAbaTabunganLeaf[],
): RincianAbaExportRow[] {
  const out: RincianAbaExportRow[] = []
  for (const leaf of leaves) {
    for (const row of leaf.rows) {
      out.push({
        coaKode: leaf.coaKode,
        coaNama: leaf.coaNama,
        coaSaldo: Number(leaf.coaSaldo ?? 0),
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

/** Alias Tabungan — shared by Tabungan & Giro via {@link buildRincianAbaDemandExportRows}. */
export function buildRincianAbaTabunganExportRows(
  leaves: RincianAbaTabunganLeaf[],
): RincianAbaExportRow[] {
  return buildRincianAbaDemandExportRows(leaves)
}

/** Alias Giro — shared by Tabungan & Giro via {@link buildRincianAbaDemandExportRows}. */
export function buildRincianAbaGiroExportRows(
  leaves: RincianAbaTabunganLeaf[],
): RincianAbaExportRow[] {
  return buildRincianAbaDemandExportRows(leaves)
}

export function buildRincianAbaDepositoExportRows(
  leaves: RincianAbaDepositoLeaf[],
): RincianAbaDepositoExportRow[] {
  const out: RincianAbaDepositoExportRow[] = []
  for (const leaf of leaves) {
    const balanceLabel = formatDepositoBalanceLabel(leaf)
    for (const row of leaf.rows) {
      out.push({
        coaKode: leaf.coaKode,
        coaNama: leaf.coaNama,
        coaSaldo: Number(leaf.coaSaldo ?? 0),
        balanceLabel,
        nomorRekening: row.nomorRekening ?? '',
        nominal: Number(row.nominal ?? 0),
        bungaPa: Number(row.bungaPa ?? 0),
        jangkaWaktuBulan:
          row.jangkaWaktuBulan == null || Number.isNaN(Number(row.jangkaWaktuBulan))
            ? null
            : Number(row.jangkaWaktuBulan),
        tanggalBuka: row.tanggalBuka ?? '',
        tanggalJatuhTempo: row.tanggalJatuhTempo ?? '',
        keteranganSistem: row.keteranganSistem ?? '',
        keteranganUser: row.keteranganUser ?? '',
        status: row.status ?? '',
      })
    }
  }
  return out
}

/** Excel body row demand-deposit — shared by Tabungan & Giro. */
function excelBodyRowDemand(r: RincianAbaExportRow, index: number): (string | number)[] {
  return [
    index + 1,
    r.coaKode,
    r.coaNama,
    formatRpPlain(r.coaSaldo),
    r.nomorRekening,
    formatRpPlain(r.nominal),
    r.bungaPa,
    formatDate(r.tanggalBuka),
    r.keteranganSistem,
    r.keteranganUser,
    r.status,
  ]
}

function excelBodyRowDeposito(r: RincianAbaDepositoExportRow, index: number): (string | number)[] {
  return [
    index + 1,
    r.coaKode,
    r.coaNama,
    formatRpPlain(r.coaSaldo),
    r.balanceLabel,
    r.nomorRekening,
    formatRpPlain(r.nominal),
    r.bungaPa,
    r.jangkaWaktuBulan ?? '',
    formatDate(r.tanggalBuka),
    formatDate(r.tanggalJatuhTempo),
    r.keteranganSistem,
    r.keteranganUser,
    r.status,
  ]
}

/** PDF body row demand-deposit — shared by Tabungan & Giro. */
function pdfBodyRowDemand(r: RincianAbaExportRow, index: number): string[] {
  return [
    String(index + 1),
    r.coaKode || '—',
    r.coaNama || '—',
    formatRp(r.coaSaldo),
    r.nomorRekening || '—',
    formatRp(r.nominal),
    formatBunga(r.bungaPa),
    formatDate(r.tanggalBuka),
    r.keteranganSistem || '—',
    r.keteranganUser || '—',
    r.status || '—',
  ]
}

function pdfBodyRowDeposito(r: RincianAbaDepositoExportRow, index: number): string[] {
  return [
    String(index + 1),
    r.coaKode || '—',
    r.coaNama || '—',
    formatRp(r.coaSaldo),
    r.balanceLabel || '—',
    r.nomorRekening || '—',
    formatRp(r.nominal),
    formatBunga(r.bungaPa),
    r.jangkaWaktuBulan == null ? '—' : String(r.jangkaWaktuBulan),
    formatDate(r.tanggalBuka),
    formatDate(r.tanggalJatuhTempo),
    r.keteranganSistem || '—',
    r.keteranganUser || '—',
    r.status || '—',
  ]
}

function filterSummaryDemand(filters: RincianAbaDemandExportFilters): string {
  const q = filters.search.trim()
  return [
    `Cabang: ${filters.cabang || '—'}`,
    `Status: ${labelStatusFilter(filters.status)}`,
    q ? `Cari: ${q}` : 'Cari: —',
  ].join(' · ')
}

function filterSummaryDeposito(filters: RincianAbaExportFilters): string {
  const q = filters.search.trim()
  return [
    `Cabang: ${filters.cabang || '—'}`,
    `Status: ${labelStatusFilter(filters.status)}`,
    `Balance: ${labelBalanceFilter(filters.balance)}`,
    q ? `Cari: ${q}` : 'Cari: —',
  ].join(' · ')
}

type DemandExportJenis = 'tabungan' | 'giro'

/** Excel demand-deposit — shared by Tabungan & Giro. */
async function exportRincianAbaDemandExcel(
  leaves: RincianAbaTabunganLeaf[],
  filters: RincianAbaDemandExportFilters,
  jenis: DemandExportJenis,
  jenisLabel: string,
  meta?: { parentLabel?: string | null },
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const rows = buildRincianAbaDemandExportRows(leaves)
  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    [`Rincian ABA — ${jenisLabel}`],
    [`Induk: ${meta?.parentLabel?.trim() || '—'}`],
    [filterSummaryDemand(filters)],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [`Jumlah baris: ${rows.length}`],
    [],
    [...HEADERS_DEMAND],
    ...rows.map((r, i) => excelBodyRowDemand(r, i)),
    ...(rows.length === 0 ? [['', 'Tidak ada data sesuai filter.']] : []),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, jenisLabel)
  XLSX.writeFile(book, filename ?? exportFilename(jenis, filters.cabang, 'xlsx'))
}

/** PDF demand-deposit — shared by Tabungan & Giro. */
async function exportRincianAbaDemandPdf(
  leaves: RincianAbaTabunganLeaf[],
  filters: RincianAbaDemandExportFilters,
  jenis: DemandExportJenis,
  jenisLabel: string,
  meta?: { parentLabel?: string | null },
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const rows = buildRincianAbaDemandExportRows(leaves)
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text(`Rincian ABA — ${jenisLabel}`, 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  doc.text(`Induk: ${meta?.parentLabel?.trim() || '—'}`, 40, y)
  y += 14
  doc.text(
    `${filterSummaryDemand(filters)} · ${rows.length} baris · Diekspor: ${new Date().toLocaleString('id-ID')}`,
    40,
    y,
  )
  doc.setTextColor(0)

  autoTable(doc, {
    startY: y + 12,
    head: [[...HEADERS_DEMAND]],
    body: rows.map((r, i) => pdfBodyRowDemand(r, i)),
    styles: { fontSize: 7, cellPadding: 2.5, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      0: { halign: 'center', cellWidth: 28 },
      3: { halign: 'right' },
      5: { halign: 'right' },
      6: { halign: 'right' },
    },
  })

  if (rows.length === 0) {
    const finalY =
      (doc as jsPDF & { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? y + 20
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Tidak ada data sesuai filter.', 40, finalY + 16)
    doc.setTextColor(0)
  }

  doc.save(filename ?? exportFilename(jenis, filters.cabang, 'pdf'))
}

export async function exportRincianAbaTabunganExcel(
  leaves: RincianAbaTabunganLeaf[],
  filters: RincianAbaDemandExportFilters,
  meta?: { parentLabel?: string | null },
  filename?: string,
) {
  await exportRincianAbaDemandExcel(leaves, filters, 'tabungan', 'Tabungan', meta, filename)
}

export async function exportRincianAbaTabunganPdf(
  leaves: RincianAbaTabunganLeaf[],
  filters: RincianAbaDemandExportFilters,
  meta?: { parentLabel?: string | null },
  filename?: string,
) {
  await exportRincianAbaDemandPdf(leaves, filters, 'tabungan', 'Tabungan', meta, filename)
}

export async function exportRincianAbaGiroExcel(
  leaves: RincianAbaTabunganLeaf[],
  filters: RincianAbaDemandExportFilters,
  meta?: { parentLabel?: string | null },
  filename?: string,
) {
  await exportRincianAbaDemandExcel(leaves, filters, 'giro', 'Giro', meta, filename)
}

export async function exportRincianAbaGiroPdf(
  leaves: RincianAbaTabunganLeaf[],
  filters: RincianAbaDemandExportFilters,
  meta?: { parentLabel?: string | null },
  filename?: string,
) {
  await exportRincianAbaDemandPdf(leaves, filters, 'giro', 'Giro', meta, filename)
}

export async function exportRincianAbaDepositoExcel(
  leaves: RincianAbaDepositoLeaf[],
  filters: RincianAbaExportFilters,
  meta?: { parentLabel?: string | null },
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const rows = buildRincianAbaDepositoExportRows(leaves)
  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    ['Rincian ABA — Deposito'],
    [`Induk: ${meta?.parentLabel?.trim() || '—'}`],
    [filterSummaryDeposito(filters)],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [`Jumlah baris: ${rows.length}`],
    [],
    [...HEADERS_DEPOSITO],
    ...rows.map((r, i) => excelBodyRowDeposito(r, i)),
    ...(rows.length === 0 ? [['', 'Tidak ada data sesuai filter.']] : []),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Deposito')
  XLSX.writeFile(book, filename ?? exportFilename('deposito', filters.cabang, 'xlsx'))
}

export async function exportRincianAbaDepositoPdf(
  leaves: RincianAbaDepositoLeaf[],
  filters: RincianAbaExportFilters,
  meta?: { parentLabel?: string | null },
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const rows = buildRincianAbaDepositoExportRows(leaves)
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Rincian ABA — Deposito', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  doc.text(`Induk: ${meta?.parentLabel?.trim() || '—'}`, 40, y)
  y += 14
  doc.text(
    `${filterSummaryDeposito(filters)} · ${rows.length} baris · Diekspor: ${new Date().toLocaleString('id-ID')}`,
    40,
    y,
  )
  doc.setTextColor(0)

  autoTable(doc, {
    startY: y + 12,
    head: [[...HEADERS_DEPOSITO]],
    body: rows.map((r, i) => pdfBodyRowDeposito(r, i)),
    styles: { fontSize: 6.5, cellPadding: 2, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      0: { halign: 'center', cellWidth: 24 },
      3: { halign: 'right' },
      6: { halign: 'right' },
      7: { halign: 'right' },
      8: { halign: 'right' },
    },
  })

  if (rows.length === 0) {
    const finalY =
      (doc as jsPDF & { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? y + 20
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Tidak ada data sesuai filter.', 40, finalY + 16)
    doc.setTextColor(0)
  }

  doc.save(filename ?? exportFilename('deposito', filters.cabang, 'pdf'))
}
