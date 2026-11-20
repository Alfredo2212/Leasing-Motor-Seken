import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type { JournalLineRow } from '../api/pembukuan'
import type { ResolvedReportColumn } from '../reportColumns'
import {
  drawPdfLetterhead,
  excelLetterheadPreamble,
  loadLetterheadAssets,
} from './companyLetterhead'

function formatDate(iso: string | null | undefined): string {
  if (!iso) return '—'
  const datePart = iso.includes('T') ? iso.slice(0, 10) : iso
  const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(datePart)
  if (m) return `${m[3]}/${m[2]}/${m[1]}`
  return iso
}

/** HH:MM:SS:cs (centisecond), Asia/Jakarta — selaras UI Jurnal. */
function formatWaktu(iso: string | null | undefined): string {
  if (!iso) return '—'
  const dt = new Date(iso)
  if (Number.isNaN(dt.getTime())) return '—'
  const parts = new Intl.DateTimeFormat('en-GB', {
    timeZone: 'Asia/Jakarta',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hourCycle: 'h23',
  }).formatToParts(dt)
  const get = (type: Intl.DateTimeFormatPartTypes) =>
    parts.find((p) => p.type === type)?.value ?? '00'
  const cs = String(Math.floor(dt.getMilliseconds() / 10)).padStart(2, '0')
  return `${get('hour')}:${get('minute')}:${get('second')}:${cs}`
}

function formatRpParen(n: number | null | undefined): string {
  if (n == null || Number.isNaN(Number(n))) return '—'
  const v = Number(n)
  const abs = Math.abs(v).toLocaleString('id-ID')
  return v < 0 ? `(${abs})` : abs
}

function formatRpPlain(n: number | null | undefined): string | number {
  if (n == null || Number.isNaN(Number(n))) return ''
  return Number(n)
}

function coaLabel(kode: string | null | undefined, nama: string | null | undefined): string {
  if (kode || nama) return `${kode ?? '—'} — ${nama ?? ''}`.trim()
  return '—'
}

function safeFilenamePart(value: string | null | undefined, fallback: string): string {
  const cleaned = (value ?? '').replace(/[^\w.-]+/g, '_').replace(/^_+|_+$/g, '')
  return cleaned.slice(0, 64) || fallback
}

export type JurnalExportMeta = {
  from: string
  to: string
  /** Kode cabang filter: 001 | 000 (PHASE 15.4). */
  cabang: string
}

function filename(meta: JurnalExportMeta, ext: 'xlsx' | 'pdf'): string {
  const from = safeFilenamePart(meta.from, 'from')
  const to = safeFilenamePart(meta.to, 'to')
  const cabang = safeFilenamePart(meta.cabang, '001')
  return `laporan-jurnal-${from}_${to}-${cabang}.${ext}`
}

const AMOUNT_KEYS = new Set(['debet', 'kredit'])

function cellValue(
  r: JournalLineRow,
  key: string,
  mode: 'excel' | 'pdf',
): string | number {
  switch (key) {
    case 'noTransaksi':
      return r.kodeTransaksi?.trim() || '—'
    case 'tanggal':
      return formatDate(r.businessDate)
    case 'waktu':
      return formatWaktu(r.createdAt)
    case 'user':
      return r.user?.trim() || 'SISTEM'
    case 'otor':
      return r.otor?.trim() || '-'
    case 'coa':
      return coaLabel(r.coaKode, r.coaNama)
    case 'debet':
      if (r.debet == null) return mode === 'excel' ? '' : '—'
      return mode === 'excel' ? formatRpPlain(r.debet) : formatRpParen(r.debet)
    case 'kredit':
      if (r.kredit == null) return mode === 'excel' ? '' : '—'
      return mode === 'excel' ? formatRpPlain(r.kredit) : formatRpParen(r.kredit)
    case 'keteranganSistem':
      return r.keteranganSistem?.trim() || '—'
    case 'keteranganUser':
      return r.keteranganUser?.trim() || '—'
    case 'cabang':
      return r.kodeCabang?.trim() || '—'
    default:
      return '—'
  }
}

function headersFrom(cols: ResolvedReportColumn[]): string[] {
  return cols.map((c) => c.label)
}

function pdfColumnStyles(cols: ResolvedReportColumn[]): Record<number, object> {
  const styles: Record<number, object> = {}
  cols.forEach((c, i) => {
    if (c.key === 'tanggal') styles[i] = { cellWidth: 58 }
    else if (c.key === 'waktu') styles[i] = { cellWidth: 72 }
    else if (c.key === 'noTransaksi') styles[i] = { cellWidth: 110 }
    else if (c.key === 'coa') styles[i] = { cellWidth: 140 }
    else if (AMOUNT_KEYS.has(c.key)) styles[i] = { halign: 'right' }
  })
  return styles
}

export async function exportLaporanJurnalExcel(
  rows: JournalLineRow[],
  meta: JurnalExportMeta,
  exportColumns: ResolvedReportColumn[],
  filenameOverride?: string,
) {
  const cols = exportColumns
  const letterhead = await loadLetterheadAssets()
  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Jurnal'],
    [`Cabang: ${meta.cabang}`],
    [`Periode: ${formatDate(meta.from)} – ${formatDate(meta.to)}`],
    [`Jumlah baris: ${rows.length}`],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [],
    headersFrom(cols),
    ...rows.map((r) => cols.map((c) => cellValue(r, c.key, 'excel'))),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Jurnal')
  XLSX.writeFile(book, filenameOverride ?? filename(meta, 'xlsx'))
}

export async function exportLaporanJurnalPdf(
  rows: JournalLineRow[],
  meta: JurnalExportMeta,
  exportColumns: ResolvedReportColumn[],
  filenameOverride?: string,
) {
  const cols = exportColumns
  const letterhead = await loadLetterheadAssets()
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Laporan Jurnal', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  const metaLines = [
    `Cabang: ${meta.cabang}`,
    `Periode ${formatDate(meta.from)} – ${formatDate(meta.to)} · ${rows.length} baris`,
    `Diekspor: ${new Date().toLocaleString('id-ID')}`,
  ]
  for (const line of metaLines) {
    doc.text(line, 40, y)
    y += 12
  }
  doc.setTextColor(0)

  autoTable(doc, {
    startY: y + 6,
    head: [headersFrom(cols)],
    body: rows.map((r) => cols.map((c) => String(cellValue(r, c.key, 'pdf')))),
    styles: { fontSize: 7, cellPadding: 2.5, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: pdfColumnStyles(cols),
  })

  doc.save(filenameOverride ?? filename(meta, 'pdf'))
}
