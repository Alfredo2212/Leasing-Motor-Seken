import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type { InventarisJenis, LaporanInventarisListItem } from '../api/laporanInventaris'
import { resolveExportColumns, type ResolvedReportColumn } from '../reportColumns'
import {
  drawPdfLetterhead,
  excelLetterheadPreamble,
  loadLetterheadAssets,
} from './companyLetterhead'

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

function coaLabel(
  kode: string | null | undefined,
  nama: string | null | undefined,
  id?: number | null,
): string {
  const k = kode?.trim()
  const n = nama?.trim()
  if (k && n) return `${k}—${n}`
  if (k) return k
  if (n) return n
  if (id != null) return `COA #${id}`
  return '—'
}

function userDisplay(row: {
  userNama?: string | null
  userUsername?: string | null
  userId?: number | null
}): string {
  const nama = row.userNama?.trim()
  const username = row.userUsername?.trim()
  if (nama && username) return `${nama} (${username})`
  return nama || username || (row.userId != null ? `#${row.userId}` : '—')
}

function jenisLabel(jenis: InventarisJenis | string | null | undefined): string {
  if (jenis === 'TIDAK_BERWUJUD') return 'Tidak Berwujud'
  if (jenis === 'BERWUJUD') return 'Berwujud'
  return jenis?.trim() || '—'
}

function jenisFilenameSlug(jenis: InventarisJenis | string | null | undefined): string {
  if (jenis === 'TIDAK_BERWUJUD') return 'tidak-berwujud'
  if (jenis === 'BERWUJUD') return 'berwujud'
  const cleaned = (jenis ?? '').replace(/[^\w.-]+/g, '_').replace(/^_+|_+$/g, '')
  return cleaned.slice(0, 32) || 'semua'
}

function progressLabel(bulanKe: number, tenor: number): string {
  return `bulan ke-${bulanKe} / ${tenor}`
}

function safeFilenamePart(value: string | null | undefined, fallback: string): string {
  const cleaned = (value ?? '').replace(/[^\w.-]+/g, '_').replace(/^_+|_+$/g, '')
  return cleaned.slice(0, 64) || fallback
}

function consoleFilename(
  jenis: InventarisJenis | string,
  posisi: string,
  ext: 'xlsx' | 'pdf',
): string {
  const j = jenisFilenameSlug(jenis)
  const p = safeFilenamePart(posisi, 'posisi')
  return `laporan-inventaris-${j}-${p}.${ext}`
}

export type InventarisExportMeta = {
  tanggalSistem: string
  /** Posisi tanggal (as-of). */
  posisi: string
  jenis: InventarisJenis | string
  statusLabel?: string | null
  userLabel?: string | null
  q?: string | null
}

const AMOUNT_KEYS = new Set([
  'nilaiPengadaan',
  'susut',
  'susutAkhir',
  'akumulasi',
  'sisaNilai',
])
const CENTER_KEYS = new Set(['no', 'tenor', 'modeAmor', 'status', 'progress'])

function otorDisplay(row: LaporanInventarisListItem): string {
  return row.otorUsername?.trim() || '-'
}

function filterLines(meta: InventarisExportMeta): string[] {
  const lines = [
    `Tanggal sistem: ${formatDate(meta.tanggalSistem)}`,
    `Posisi tanggal: ${formatDate(meta.posisi)}`,
    `Jenis: ${jenisLabel(meta.jenis)}`,
  ]
  const status = meta.statusLabel?.trim()
  lines.push(`Status: ${status || 'Semua'}`)
  const user = meta.userLabel?.trim()
  lines.push(`Filter user: ${user || 'Semua user'}`)
  const q = meta.q?.trim()
  if (q) lines.push(`Pencarian: ${q}`)
  return lines
}

function effectiveExportColumns(
  exportColumns: ResolvedReportColumn[],
): ResolvedReportColumn[] {
  return exportColumns.length > 0
    ? exportColumns
    : resolveExportColumns('INVENTARIS', null)
}

function cellValue(
  r: LaporanInventarisListItem,
  key: string,
  mode: 'excel' | 'pdf',
  index: number,
): string | number {
  const empty = mode === 'excel' ? '' : '—'
  const dateOrEmpty = (iso: string | null | undefined) => {
    const d = formatDate(iso)
    if (d === '—') return empty
    return d
  }
  const coaOrEmpty = (
    kode: string | null | undefined,
    nama: string | null | undefined,
    id?: number | null,
  ) => {
    const v = coaLabel(kode, nama, id)
    if (v === '—') return empty
    return v
  }

  switch (key) {
    case 'no':
      return mode === 'excel' ? index + 1 : String(index + 1)
    case 'nomorInventaris':
      return r.nomorInventaris?.trim() || empty
    case 'tanggalSet':
      return dateOrEmpty(r.tanggalSet)
    case 'keterangan':
      return mode === 'excel' ? (r.keterangan ?? '') : r.keterangan?.trim() || '—'
    case 'nilaiPengadaan':
      return mode === 'excel' ? formatRpPlain(r.nominal) : formatRp(r.nominal)
    case 'susut':
      return mode === 'excel' ? formatRpPlain(r.susut) : formatRp(r.susut)
    case 'susutAkhir':
      return mode === 'excel' ? formatRpPlain(r.susutAkhir) : formatRp(r.susutAkhir)
    case 'tenor':
      return mode === 'excel'
        ? (r.jangkaWaktuBulan ?? '')
        : String(r.jangkaWaktuBulan ?? '—')
    case 'modeAmor':
      return 'Flat'
    case 'amorMulai':
      return r.amorMulaiLabel?.trim() || r.amorMulai || empty
    case 'jtoAwal':
      return dateOrEmpty(r.jtoAwal)
    case 'jtoAkhir':
      return dateOrEmpty(r.jtoAkhir)
    case 'pair1Debet':
      return coaOrEmpty(r.coaPair1DebetKode, r.coaPair1DebetNama, r.coaPair1DebetId)
    case 'pair1Kredit':
      return coaOrEmpty(r.coaPair1KreditKode, r.coaPair1KreditNama, r.coaPair1KreditId)
    case 'pair2Debet':
      return coaOrEmpty(r.coaPair2DebetKode, r.coaPair2DebetNama, r.coaPair2DebetId)
    case 'pair2Kredit':
      return coaOrEmpty(r.coaPair2KreditKode, r.coaPair2KreditNama, r.coaPair2KreditId)
    case 'status':
      return r.status ?? empty
    case 'progress':
      return progressLabel(r.bulanKe, r.jangkaWaktuBulan)
    case 'akumulasi':
      return mode === 'excel' ? formatRpPlain(r.sudahDiamor) : formatRp(r.sudahDiamor)
    case 'sisaNilai':
      return mode === 'excel' ? formatRpPlain(r.sisa) : formatRp(r.sisa)
    case 'user': {
      const user = userDisplay(r)
      if (mode === 'excel') return user === '—' ? '' : user
      return user
    }
    case 'otor':
      return otorDisplay(r)
    default:
      return empty
  }
}

function headersFrom(cols: ResolvedReportColumn[]): string[] {
  return cols.map((c) => c.label)
}

function pdfColumnStyles(cols: ResolvedReportColumn[]): Record<number, object> {
  const styles: Record<number, object> = {}
  cols.forEach((c, i) => {
    if (c.key === 'no') styles[i] = { halign: 'center', cellWidth: 18 }
    else if (AMOUNT_KEYS.has(c.key)) styles[i] = { halign: 'right' }
    else if (CENTER_KEYS.has(c.key)) styles[i] = { halign: 'center' }
  })
  return styles
}

export async function exportLaporanInventarisExcel(
  rows: LaporanInventarisListItem[],
  meta: InventarisExportMeta,
  exportColumns: ResolvedReportColumn[],
  filename?: string,
) {
  const cols = effectiveExportColumns(exportColumns)
  const letterhead = await loadLetterheadAssets()
  const list = rows ?? []
  const title = `Laporan Inventaris — ${jenisLabel(meta.jenis)}`
  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    [title],
    ...filterLines(meta).map((line) => [line]),
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [`Jumlah dokumen: ${list.length}`],
    [],
    headersFrom(cols),
    ...list.map((r, i) => cols.map((c) => cellValue(r, c.key, 'excel', i))),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Inventaris')
  XLSX.writeFile(book, filename ?? consoleFilename(meta.jenis, meta.posisi, 'xlsx'))
}

export async function exportLaporanInventarisPdf(
  rows: LaporanInventarisListItem[],
  meta: InventarisExportMeta,
  exportColumns: ResolvedReportColumn[],
  filename?: string,
) {
  const cols = effectiveExportColumns(exportColumns)
  const letterhead = await loadLetterheadAssets()
  const list = rows ?? []
  const title = `Laporan Inventaris — ${jenisLabel(meta.jenis)}`
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text(title, 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(8)
  doc.setTextColor(100)

  const metaLines = [
    ...filterLines(meta),
    `${list.length} dokumen · Diekspor: ${new Date().toLocaleString('id-ID')}`,
  ]
  const maxWidth = 760
  for (const line of metaLines) {
    const wrapped = doc.splitTextToSize(line, maxWidth)
    doc.text(wrapped, 40, y)
    y += 11 * (Array.isArray(wrapped) ? wrapped.length : 1)
  }
  doc.setTextColor(0)

  autoTable(doc, {
    startY: y + 6,
    head: [headersFrom(cols)],
    body: list.map((r, i) => cols.map((c) => String(cellValue(r, c.key, 'pdf', i)))),
    styles: { fontSize: 5, cellPadding: 1.5, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255, fontSize: 5 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: pdfColumnStyles(cols),
  })

  if (list.length === 0) {
    const finalY =
      (doc as jsPDF & { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? y + 20
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Tidak ada dokumen inventaris sesuai filter.', 40, finalY + 16)
    doc.setTextColor(0)
  }

  doc.save(filename ?? consoleFilename(meta.jenis, meta.posisi, 'pdf'))
}
