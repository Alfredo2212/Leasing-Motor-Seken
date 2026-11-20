import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type { BukuBesarItem, BukuBesarResponse } from '../api/pembukuan'
import { resolveExportColumns, type ResolvedReportColumn } from '../reportColumns'
import {
  drawPdfLetterhead,
  excelLetterheadPreamble,
  loadLetterheadAssets,
} from './companyLetterhead'

function effectiveExportColumns(
  exportColumns: ResolvedReportColumn[],
): ResolvedReportColumn[] {
  return exportColumns.length > 0
    ? exportColumns
    : resolveExportColumns('BUKU_BESAR', null)
}

function formatDate(iso: string | null | undefined): string {
  if (!iso) return '—'
  const datePart = iso.includes('T') ? iso.slice(0, 10) : iso
  const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(datePart)
  if (m) return `${m[3]}/${m[2]}/${m[1]}`
  return iso
}

/** HH:MM:SS:cs (centisecond), Asia/Jakarta — selaras UI Jurnal/Mutasi. */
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

function safeFilenamePart(value: string | null | undefined, fallback: string): string {
  const cleaned = (value ?? '').replace(/[^\w.-]+/g, '_').replace(/^_+|_+$/g, '')
  return cleaned.slice(0, 64) || fallback
}

export type BukuBesarExportMeta = {
  /** Kode cabang filter: 001 | 000 (PHASE 15.7). */
  cabang: string
}

function filename(data: BukuBesarResponse, meta: BukuBesarExportMeta, ext: 'xlsx' | 'pdf'): string {
  const kode = safeFilenamePart(data.kode, 'coa')
  const from = safeFilenamePart(data.from, 'from')
  const to = safeFilenamePart(data.to, 'to')
  const cabang = safeFilenamePart(meta.cabang, '001')
  return `laporan-buku-besar-${kode}-${from}_${to}-${cabang}.${ext}`
}

function natureHint(rootLabel: string): string {
  const root = (rootLabel ?? '').toUpperCase()
  if (root === 'ASET' || root === 'BEBAN') {
    return 'Saldo = Debet − Kredit'
  }
  if (root === 'KEWAJIBAN' || root === 'EKUITAS' || root === 'PENDAPATAN') {
    return 'Saldo = Kredit − Debet'
  }
  return 'Saldo mengikuti sifat akun'
}

type ExportRow = {
  kind: 'item' | 'saldo_akhir'
  tanggal: string
  waktu: string
  noTransaksi: string
  cabang: string
  user: string
  otor: string
  keteranganSistem: string
  keteranganUser: string
  debet: number | null
  kredit: number | null
  saldo: number
}

function buildRows(data: BukuBesarResponse): ExportRow[] {
  const items = data.items ?? []
  const out: ExportRow[] = items.map((r: BukuBesarItem) => {
    const isAwal = r.jenisBaris === 'SALDO_AWAL'
    return {
      kind: 'item',
      tanggal: isAwal ? '—' : formatDate(r.tanggal),
      waktu: isAwal ? '—' : formatWaktu(r.createdAt),
      noTransaksi: isAwal ? '—' : (r.noBukti?.trim() || '—'),
      cabang: isAwal ? '—' : (r.kodeCabang?.trim() || '—'),
      user: isAwal ? '—' : (r.createdByUsername?.trim() || 'SISTEM'),
      otor: isAwal ? '—' : (r.authorizedByUsername?.trim() || '-'),
      keteranganSistem: isAwal
        ? 'Saldo Awal'
        : (r.keteranganSistem?.trim() || '—'),
      keteranganUser: isAwal ? '—' : (r.keteranganUser?.trim() || '—'),
      debet: isAwal ? null : r.debet,
      kredit: isAwal ? null : r.kredit,
      saldo: r.saldoRunning,
    }
  })
  out.push({
    kind: 'saldo_akhir',
    tanggal: '—',
    waktu: '—',
    noTransaksi: '—',
    cabang: '—',
    user: '—',
    otor: '—',
    keteranganSistem: 'Saldo Akhir',
    keteranganUser: '—',
    debet: data.totalDebet,
    kredit: data.totalKredit,
    saldo: data.saldoAkhir,
  })
  return out
}

const AMOUNT_KEYS = new Set(['debet', 'kredit', 'saldo'])

function cellValue(
  r: ExportRow,
  key: string,
  mode: 'excel' | 'pdf',
): string | number {
  switch (key) {
    case 'tanggal':
      return r.tanggal
    case 'waktu':
      return r.waktu
    case 'noTransaksi':
      return r.noTransaksi
    case 'cabang':
    case 'kodeCabang':
      return r.cabang
    case 'user':
      return r.user
    case 'otor':
      return r.otor
    case 'keteranganSistem':
      return r.keteranganSistem
    case 'keteranganUser':
      return r.keteranganUser
    case 'debet':
      if (r.debet == null) return mode === 'excel' ? '' : '—'
      return mode === 'excel' ? formatRpPlain(r.debet) : formatRpParen(r.debet)
    case 'kredit':
      if (r.kredit == null) return mode === 'excel' ? '' : '—'
      return mode === 'excel' ? formatRpPlain(r.kredit) : formatRpParen(r.kredit)
    case 'saldo':
      return mode === 'excel' ? formatRpPlain(r.saldo) : formatRpParen(r.saldo)
    default:
      return '—'
  }
}

function headersFrom(cols: ResolvedReportColumn[]): string[] {
  return cols.map((c) => c.label)
}

function excelBodyRow(r: ExportRow, cols: ResolvedReportColumn[]): (string | number)[] {
  return cols.map((c) => cellValue(r, c.key, 'excel'))
}

function pdfBodyRow(r: ExportRow, cols: ResolvedReportColumn[]): string[] {
  return cols.map((c) => String(cellValue(r, c.key, 'pdf')))
}

function pdfColumnStyles(cols: ResolvedReportColumn[]): Record<number, object> {
  const styles: Record<number, object> = {}
  cols.forEach((c, i) => {
    if (c.key === 'tanggal') styles[i] = { cellWidth: 58 }
    else if (c.key === 'waktu') styles[i] = { cellWidth: 72 }
    else if (c.key === 'noTransaksi') styles[i] = { cellWidth: 110 }
    else if (AMOUNT_KEYS.has(c.key)) styles[i] = { halign: 'right' }
  })
  return styles
}

export async function exportLaporanBukuBesarExcel(
  data: BukuBesarResponse,
  meta: BukuBesarExportMeta,
  exportColumns: ResolvedReportColumn[],
  filenameOverride?: string,
) {
  const cols = effectiveExportColumns(exportColumns)

  const letterhead = await loadLetterheadAssets()
  const rows = buildRows(data)
  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Buku Besar'],
    [`Cabang: ${meta.cabang}`],
    [`COA: ${data.kode} — ${data.nama}`],
    [`Root: ${data.rootLabel} · ${natureHint(data.rootLabel)}`],
    [`Periode: ${formatDate(data.from)} – ${formatDate(data.to)}`],
    [`Tanggal sistem: ${formatDate(data.tanggalSistem)}`],
    [`Saldo awal: ${formatRpParen(data.saldoAwal)} · Saldo akhir: ${formatRpParen(data.saldoAkhir)}`],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [],
    headersFrom(cols),
    ...rows.map((r) => excelBodyRow(r, cols)),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Buku Besar')
  XLSX.writeFile(book, filenameOverride ?? filename(data, meta, 'xlsx'))
}

export async function exportLaporanBukuBesarPdf(
  data: BukuBesarResponse,
  meta: BukuBesarExportMeta,
  exportColumns: ResolvedReportColumn[],
  filenameOverride?: string,
) {
  const cols = effectiveExportColumns(exportColumns)

  const letterhead = await loadLetterheadAssets()
  const rows = buildRows(data)
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Laporan Buku Besar', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  const metaLines = [
    `Cabang: ${meta.cabang} · COA ${data.kode} — ${data.nama} · ${data.rootLabel} · ${natureHint(data.rootLabel)}`,
    `Periode ${formatDate(data.from)} – ${formatDate(data.to)} · Tanggal sistem ${formatDate(data.tanggalSistem)}`,
    `Saldo awal ${formatRpParen(data.saldoAwal)} · Saldo akhir ${formatRpParen(data.saldoAkhir)} · Diekspor: ${new Date().toLocaleString('id-ID')}`,
  ]
  for (const line of metaLines) {
    doc.text(line, 40, y)
    y += 12
  }
  doc.setTextColor(0)

  autoTable(doc, {
    startY: y + 6,
    head: [headersFrom(cols)],
    body: rows.map((r) => pdfBodyRow(r, cols)),
    styles: { fontSize: 7, cellPadding: 2.5, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: pdfColumnStyles(cols),
    didParseCell: (hook) => {
      if (hook.section !== 'body') return
      const row = rows[hook.row.index]
      if (!row) return
      if (row.kind === 'saldo_akhir' || row.keteranganSistem === 'Saldo Awal') {
        hook.cell.styles.fontStyle = 'bold'
        hook.cell.styles.fillColor = [245, 248, 252]
      }
    },
  })

  doc.save(filenameOverride ?? filename(data, meta, 'pdf'))
}
