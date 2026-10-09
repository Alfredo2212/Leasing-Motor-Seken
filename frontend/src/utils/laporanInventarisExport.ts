import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type { InventarisJenis, LaporanInventarisListItem } from '../api/laporanInventaris'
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

const HEADERS = [
  'No',
  'No Inventaris',
  'Tanggal Set',
  'Keterangan',
  'Nilai Pengadaan',
  'Susut',
  'Susut Akhir',
  'Tenor (bulan)',
  'Mode Amor',
  'Amor Mulai',
  'JTO Awal',
  'JTO Akhir',
  'Pair 1 Debet',
  'Pair 1 Kredit',
  'Pair 2 Debet',
  'Pair 2 Kredit',
  'Status',
  'Progress',
  'Akumulasi',
  'Sisa Nilai',
  'User',
  'Otor',
] as const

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

function excelBodyRow(r: LaporanInventarisListItem, index: number): (string | number)[] {
  const user = userDisplay(r)
  const amorMulai = r.amorMulaiLabel?.trim() || r.amorMulai || ''
  return [
    index + 1,
    r.nomorInventaris?.trim() || '',
    formatDate(r.tanggalSet) === '—' ? '' : formatDate(r.tanggalSet),
    r.keterangan ?? '',
    formatRpPlain(r.nominal),
    formatRpPlain(r.susut),
    formatRpPlain(r.susutAkhir),
    r.jangkaWaktuBulan ?? '',
    'Flat',
    amorMulai,
    formatDate(r.jtoAwal) === '—' ? '' : formatDate(r.jtoAwal),
    formatDate(r.jtoAkhir) === '—' ? '' : formatDate(r.jtoAkhir),
    coaLabel(r.coaPair1DebetKode, r.coaPair1DebetNama, r.coaPair1DebetId) === '—'
      ? ''
      : coaLabel(r.coaPair1DebetKode, r.coaPair1DebetNama, r.coaPair1DebetId),
    coaLabel(r.coaPair1KreditKode, r.coaPair1KreditNama, r.coaPair1KreditId) === '—'
      ? ''
      : coaLabel(r.coaPair1KreditKode, r.coaPair1KreditNama, r.coaPair1KreditId),
    coaLabel(r.coaPair2DebetKode, r.coaPair2DebetNama, r.coaPair2DebetId) === '—'
      ? ''
      : coaLabel(r.coaPair2DebetKode, r.coaPair2DebetNama, r.coaPair2DebetId),
    coaLabel(r.coaPair2KreditKode, r.coaPair2KreditNama, r.coaPair2KreditId) === '—'
      ? ''
      : coaLabel(r.coaPair2KreditKode, r.coaPair2KreditNama, r.coaPair2KreditId),
    r.status ?? '',
    progressLabel(r.bulanKe, r.jangkaWaktuBulan),
    formatRpPlain(r.sudahDiamor),
    formatRpPlain(r.sisa),
    user === '—' ? '' : user,
    otorDisplay(r),
  ]
}

function pdfBodyRow(r: LaporanInventarisListItem, index: number): string[] {
  return [
    String(index + 1),
    r.nomorInventaris?.trim() || '—',
    formatDate(r.tanggalSet),
    r.keterangan?.trim() || '—',
    formatRp(r.nominal),
    formatRp(r.susut),
    formatRp(r.susutAkhir),
    String(r.jangkaWaktuBulan ?? '—'),
    'Flat',
    r.amorMulaiLabel?.trim() || r.amorMulai || '—',
    formatDate(r.jtoAwal),
    formatDate(r.jtoAkhir),
    coaLabel(r.coaPair1DebetKode, r.coaPair1DebetNama, r.coaPair1DebetId),
    coaLabel(r.coaPair1KreditKode, r.coaPair1KreditNama, r.coaPair1KreditId),
    coaLabel(r.coaPair2DebetKode, r.coaPair2DebetNama, r.coaPair2DebetId),
    coaLabel(r.coaPair2KreditKode, r.coaPair2KreditNama, r.coaPair2KreditId),
    r.status ?? '—',
    progressLabel(r.bulanKe, r.jangkaWaktuBulan),
    formatRp(r.sudahDiamor),
    formatRp(r.sisa),
    userDisplay(r),
    otorDisplay(r),
  ]
}

export async function exportLaporanInventarisExcel(
  rows: LaporanInventarisListItem[],
  meta: InventarisExportMeta,
  filename?: string,
) {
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
    [...HEADERS],
    ...list.map((r, i) => excelBodyRow(r, i)),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Inventaris')
  XLSX.writeFile(book, filename ?? consoleFilename(meta.jenis, meta.posisi, 'xlsx'))
}

export async function exportLaporanInventarisPdf(
  rows: LaporanInventarisListItem[],
  meta: InventarisExportMeta,
  filename?: string,
) {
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

  // Kolom indeks (0-based) setelah Susut/Susut Akhir ditambah.
  autoTable(doc, {
    startY: y + 6,
    head: [[...HEADERS]],
    body: list.map((r, i) => pdfBodyRow(r, i)),
    styles: { fontSize: 5, cellPadding: 1.5, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255, fontSize: 5 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      0: { halign: 'center', cellWidth: 18 },
      4: { halign: 'right' }, // Nilai Pengadaan
      5: { halign: 'right' }, // Susut
      6: { halign: 'right' }, // Susut Akhir
      7: { halign: 'center' }, // Tenor
      8: { halign: 'center' }, // Mode Amor
      16: { halign: 'center' }, // Status
      17: { halign: 'center' }, // Progress
      18: { halign: 'right' }, // Akumulasi
      19: { halign: 'right' }, // Sisa Nilai
    },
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
