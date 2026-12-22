import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type {
  LaporanKasKasanahListItem,
  LaporanKasKasanahPosisiHarian,
} from '../api/laporanKasKasanah'
import { resolveExportColumns, type ResolvedReportColumn } from '../reportColumns'
import {
  drawPdfLetterhead,
  excelLetterheadPreamble,
  loadLetterheadAssets,
} from './companyLetterhead'

const MSG_SNAPSHOT_TIDAK_ADA = 'Snapshot denominasi tidak ada.'
const MSG_TIDAK_ADA_TRANSAKSI = 'Tidak ada transaksi sesuai filter.'
const MSG_TIDAK_ADA_PECAHAN = 'Tidak ada pecahan pada transaksi ini.'

const PECAHAN_HEADERS = [
  'No. Transaksi',
  'Tanggal',
  'Jenis',
  'Cabang',
  'Pecahan',
  'Qty',
  'Nilai',
] as const

const POSISI_HEADERS = ['Tanggal', 'Sumber', 'Pecahan', 'Qty', 'Nilai', 'Warning'] as const

function formatRp(n: number | null | undefined): string {
  if (n == null || Number.isNaN(Number(n))) return '—'
  return `Rp ${Number(n).toLocaleString('id-ID')}`
}

/** Angka mentah untuk Excel (supaya bisa dijumlah); kosong jika null. */
function formatRpPlain(n: number | null | undefined): string | number {
  if (n == null || Number.isNaN(Number(n))) return ''
  return Number(n)
}

function formatDate(iso: string | null | undefined): string {
  if (!iso) return '—'
  const datePart = iso.includes('T') ? iso.slice(0, 10) : iso
  const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(datePart)
  if (m) return `${m[3]}/${m[2]}/${m[1]}`
  return iso
}

function formatDateTime(iso: string | null | undefined): string {
  if (!iso) return '—'
  try {
    const dt = new Date(iso)
    if (Number.isNaN(dt.getTime())) return iso
    return dt.toLocaleString('id-ID', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
    })
  } catch {
    return iso
  }
}

function userDisplay(row: LaporanKasKasanahListItem): string {
  const nama = row.userNama?.trim()
  const username = row.userUsername?.trim()
  if (nama && username) return `${nama} (${username})`
  return nama || username || (row.userId != null ? `#${row.userId}` : '—')
}

function otorDisplay(row: LaporanKasKasanahListItem): string {
  return row.otorUsername?.trim() || '-'
}

function jenisLabel(row: LaporanKasKasanahListItem): string {
  const code = (row.txnCode ?? '').trim()
  const name = (row.jenisLabel || row.jenis || '').trim()
  if (code && name) return `${code} — ${name}`
  return code || name || '—'
}

function safeFilenamePart(value: string | null | undefined, fallback: string): string {
  const cleaned = (value ?? '').replace(/[^\w.-]+/g, '_').replace(/^_+|_+$/g, '')
  return cleaned.slice(0, 64) || fallback
}

function exportFilename(
  from: string,
  to: string,
  cabang: string,
  ext: 'xlsx' | 'pdf',
): string {
  const f = safeFilenamePart(from, 'from')
  const t = safeFilenamePart(to, 'to')
  const c = safeFilenamePart(cabang, '001')
  return `laporan-kas-kasanah-${f}-${t}-${c}.${ext}`
}

export type KasKasanahExportMeta = {
  tanggalSistem: string
  from: string
  to: string
  cabang: string
}

type PecahanFlatRow = {
  noTransaksi: string
  tanggal: string
  jenis: string
  cabang: string
  pecahan: number
  qty: number
  nilai: number
}

type PosisiFlatRow = {
  tanggal: string
  sumber: string
  pecahan: string | number
  qty: string | number
  nilai: string | number
  warning: string
}

function withCabangColumn(
  cols: ResolvedReportColumn[],
  meta: KasKasanahExportMeta,
): ResolvedReportColumn[] {
  if (meta.cabang !== '000') return cols
  if (cols.some((c) => c.key === 'cabang')) return cols
  return [{ key: 'cabang', label: 'Cabang' } as ResolvedReportColumn, ...cols]
}

function filterLines(meta: KasKasanahExportMeta, jumlahTransaksi: number): string[] {
  return [
    `Cabang: ${meta.cabang}`,
    `Tanggal sistem: ${formatDate(meta.tanggalSistem)}`,
    `Periode: ${formatDate(meta.from)} – ${formatDate(meta.to)}`,
    `Diekspor: ${new Date().toLocaleString('id-ID')}`,
    `Jumlah transaksi: ${jumlahTransaksi}`,
  ]
}

function effectiveExportColumns(
  exportColumns: ResolvedReportColumn[],
): ResolvedReportColumn[] {
  return exportColumns.length > 0
    ? exportColumns
    : resolveExportColumns('KAS_KASANAH', null)
}

function consoleCellValue(
  r: LaporanKasKasanahListItem,
  key: string,
  mode: 'excel' | 'pdf',
  index: number,
): string | number {
  const empty = mode === 'excel' ? '' : '—'
  switch (key) {
    case 'cabang':
      return r.kodeCabang?.trim() || empty
    case 'no':
      return mode === 'excel' ? index + 1 : String(index + 1)
    case 'waktu': {
      const waktu = formatDateTime(r.waktu)
      if (mode === 'excel') return waktu === '—' ? '' : waktu
      return waktu
    }
    case 'tanggal': {
      const tgl = formatDate(r.tanggalTransaksi)
      if (mode === 'excel') return tgl === '—' ? '' : tgl
      return tgl
    }
    case 'noTransaksi':
      return r.kodeTransaksi?.trim() || empty
    case 'jenis': {
      const jenis = jenisLabel(r)
      if (mode === 'excel') return jenis === '—' ? '' : jenis
      return jenis
    }
    case 'user': {
      const user = userDisplay(r)
      if (mode === 'excel') return user === '—' ? '' : user
      return user
    }
    case 'otor':
      return otorDisplay(r)
    case 'keterangan':
      return mode === 'excel' ? (r.keterangan ?? '') : r.keterangan?.trim() || '—'
    case 'nominal':
      return mode === 'excel' ? formatRpPlain(r.nominal) : formatRp(r.nominal)
    case 'status':
      return r.status ?? empty
    default:
      return empty
  }
}

function headersFrom(cols: ResolvedReportColumn[]): string[] {
  return cols.map((c) => c.label)
}

function flattenPecahan(rows: LaporanKasKasanahListItem[]): PecahanFlatRow[] {
  const out: PecahanFlatRow[] = []
  for (const r of rows) {
    const dens = r.denominasi ?? []
    for (const d of dens) {
      out.push({
        noTransaksi: r.kodeTransaksi?.trim() || '',
        tanggal: r.tanggalTransaksi ?? '',
        jenis: jenisLabel(r),
        cabang: r.kodeCabang?.trim() || '',
        pecahan: d.pecahan,
        qty: d.qty,
        nilai: d.pecahan * d.qty,
      })
    }
  }
  return out
}

function flattenPosisi(posisiHarian: LaporanKasKasanahPosisiHarian[]): PosisiFlatRow[] {
  const out: PosisiFlatRow[] = []
  for (const pos of posisiHarian) {
    if (pos.sumber === 'MISSING') {
      out.push({
        tanggal: pos.tanggal,
        sumber: 'MISSING',
        pecahan: '',
        qty: '',
        nilai: '',
        warning: MSG_SNAPSHOT_TIDAK_ADA,
      })
      continue
    }
    for (const d of pos.pecahan ?? []) {
      out.push({
        tanggal: pos.tanggal,
        sumber: pos.sumber,
        pecahan: d.pecahan,
        qty: d.qty,
        nilai: d.pecahan * d.qty,
        warning: '',
      })
    }
    out.push({
      tanggal: pos.tanggal,
      sumber: pos.sumber,
      pecahan: 'Total',
      qty: '',
      nilai: pos.totalRupiah,
      warning: '',
    })
  }
  return out
}

function pecahanExcelRow(r: PecahanFlatRow): (string | number)[] {
  return [
    r.noTransaksi,
    formatDate(r.tanggal) === '—' ? '' : formatDate(r.tanggal),
    r.jenis === '—' ? '' : r.jenis,
    r.cabang,
    formatRpPlain(r.pecahan),
    r.qty,
    formatRpPlain(r.nilai),
  ]
}

function pecahanPdfRow(r: PecahanFlatRow): string[] {
  return [
    r.noTransaksi || '—',
    formatDate(r.tanggal),
    r.jenis,
    r.cabang || '—',
    formatRp(r.pecahan),
    String(r.qty),
    formatRp(r.nilai),
  ]
}

function posisiExcelRow(r: PosisiFlatRow): (string | number)[] {
  const tgl = formatDate(r.tanggal)
  return [
    tgl === '—' ? '' : tgl,
    r.sumber,
    r.pecahan === '' ? '' : r.pecahan,
    r.qty,
    typeof r.nilai === 'number' ? formatRpPlain(r.nilai) : r.nilai,
    r.warning,
  ]
}

function posisiPdfRow(r: PosisiFlatRow): string[] {
  return [
    formatDate(r.tanggal),
    r.sumber,
    r.pecahan === '' ? '—' : r.pecahan === 'Total' ? 'Total' : formatRp(Number(r.pecahan)),
    r.qty === '' ? '—' : String(r.qty),
    typeof r.nilai === 'number' ? formatRp(r.nilai) : r.nilai || '—',
    r.warning || '',
  ]
}

function transaksiPdfColumnStyles(cols: ResolvedReportColumn[]): Record<number, object> {
  const styles: Record<number, object> = {}
  cols.forEach((c, i) => {
    if (c.key === 'no') styles[i] = { halign: 'center', cellWidth: 32 }
    else if (c.key === 'nominal') styles[i] = { halign: 'right' }
    else if (c.key === 'status') styles[i] = { halign: 'center', cellWidth: 70 }
  })
  return styles
}

function lastTableY(doc: jsPDF, fallback: number): number {
  return (
    (doc as jsPDF & { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? fallback
  )
}

function excelMetaBlock(
  letterheadRows: string[][],
  sectionTitle: string,
  meta: KasKasanahExportMeta,
  jumlahTransaksi: number,
): (string | number)[][] {
  return [
    ...letterheadRows,
    ['Laporan Kas Kasanah'],
    [sectionTitle],
    ...filterLines(meta, jumlahTransaksi).map((line) => [line]),
    [],
  ]
}

export async function exportLaporanKasKasanahExcel(
  rows: LaporanKasKasanahListItem[],
  posisiHarian: LaporanKasKasanahPosisiHarian[],
  meta: KasKasanahExportMeta,
  exportColumns: ResolvedReportColumn[],
  filename?: string,
) {
  const cols = withCabangColumn(effectiveExportColumns(exportColumns), meta)
  const letterhead = await loadLetterheadAssets()
  const preamble = excelLetterheadPreamble(letterhead)
  const list = rows ?? []
  const pecahanRows = flattenPecahan(list)
  const posisiRows = flattenPosisi(posisiHarian ?? [])

  const transaksiAoa: (string | number)[][] = [
    ...excelMetaBlock(preamble, 'Transaksi', meta, list.length),
    headersFrom(cols),
  ]
  if (list.length === 0) {
    transaksiAoa.push([MSG_TIDAK_ADA_TRANSAKSI])
  } else {
    for (let i = 0; i < list.length; i++) {
      transaksiAoa.push(cols.map((c) => consoleCellValue(list[i], c.key, 'excel', i)))
    }
  }

  const pecahanAoa: (string | number)[][] = [
    ...excelMetaBlock(preamble, 'Pecahan', meta, list.length),
    [...PECAHAN_HEADERS],
  ]
  if (pecahanRows.length === 0) {
    pecahanAoa.push([MSG_TIDAK_ADA_PECAHAN])
  } else {
    for (const r of pecahanRows) {
      pecahanAoa.push(pecahanExcelRow(r))
    }
  }

  const posisiAoa: (string | number)[][] = [
    ...excelMetaBlock(preamble, 'Posisi', meta, list.length),
    [...POSISI_HEADERS],
    ...posisiRows.map(posisiExcelRow),
  ]

  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, XLSX.utils.aoa_to_sheet(transaksiAoa), 'Transaksi')
  XLSX.utils.book_append_sheet(book, XLSX.utils.aoa_to_sheet(pecahanAoa), 'Pecahan')
  XLSX.utils.book_append_sheet(book, XLSX.utils.aoa_to_sheet(posisiAoa), 'Posisi')
  XLSX.writeFile(book, filename ?? exportFilename(meta.from, meta.to, meta.cabang, 'xlsx'))
}

function drawPdfMeta(
  doc: jsPDF,
  y: number,
  meta: KasKasanahExportMeta,
  jumlahTransaksi: number,
): number {
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Laporan Kas Kasanah', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  const maxWidth = 760
  for (const line of filterLines(meta, jumlahTransaksi)) {
    const wrapped = doc.splitTextToSize(line, maxWidth)
    doc.text(wrapped, 40, y)
    y += 12 * (Array.isArray(wrapped) ? wrapped.length : 1)
  }
  doc.setTextColor(0)
  return y
}

function drawPdfSectionTitle(doc: jsPDF, y: number, title: string): number {
  const pageHeight = doc.internal.pageSize.getHeight()
  if (y > pageHeight - 80) {
    doc.addPage()
    y = 40
  }
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(12)
  doc.setTextColor(0)
  doc.text(title, 40, y)
  return y + 10
}

function drawPdfEmptyNote(doc: jsPDF, y: number, text: string): number {
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(8)
  doc.setTextColor(100)
  doc.text(text, 40, y)
  doc.setTextColor(0)
  return y + 14
}

export async function exportLaporanKasKasanahPdf(
  rows: LaporanKasKasanahListItem[],
  posisiHarian: LaporanKasKasanahPosisiHarian[],
  meta: KasKasanahExportMeta,
  exportColumns: ResolvedReportColumn[],
  filename?: string,
) {
  const cols = withCabangColumn(effectiveExportColumns(exportColumns), meta)
  const letterhead = await loadLetterheadAssets()
  const list = rows ?? []
  const pecahanRows = flattenPecahan(list)
  const posisiRows = flattenPosisi(posisiHarian ?? [])

  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  let y = drawPdfLetterhead(doc, letterhead)
  y = drawPdfMeta(doc, y, meta, list.length)

  y = drawPdfSectionTitle(doc, y + 8, 'Transaksi')
  autoTable(doc, {
    startY: y,
    head: [headersFrom(cols)],
    body: list.map((r, i) => cols.map((c) => String(consoleCellValue(r, c.key, 'pdf', i)))),
    styles: { fontSize: 7.5, cellPadding: 3, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: transaksiPdfColumnStyles(cols),
  })
  y = lastTableY(doc, y)
  if (list.length === 0) {
    y = drawPdfEmptyNote(doc, y + 16, MSG_TIDAK_ADA_TRANSAKSI)
  }

  y = drawPdfSectionTitle(doc, y + 20, 'Pecahan')
  autoTable(doc, {
    startY: y,
    head: [[...PECAHAN_HEADERS]],
    body: pecahanRows.map(pecahanPdfRow),
    styles: { fontSize: 7.5, cellPadding: 3, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      4: { halign: 'right' },
      5: { halign: 'right' },
      6: { halign: 'right' },
    },
  })
  y = lastTableY(doc, y)
  if (pecahanRows.length === 0) {
    y = drawPdfEmptyNote(doc, y + 16, MSG_TIDAK_ADA_PECAHAN)
  }

  y = drawPdfSectionTitle(doc, y + 20, 'Posisi')
  autoTable(doc, {
    startY: y,
    head: [[...POSISI_HEADERS]],
    body: posisiRows.map(posisiPdfRow),
    styles: { fontSize: 7.5, cellPadding: 3, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      3: { halign: 'right' },
      4: { halign: 'right' },
    },
  })

  doc.save(filename ?? exportFilename(meta.from, meta.to, meta.cabang, 'pdf'))
}
