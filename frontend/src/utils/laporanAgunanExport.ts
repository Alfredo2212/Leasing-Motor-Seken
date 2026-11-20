import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type {
  LaporanAgunanDetail,
  LaporanAgunanListItem,
} from '../api/laporanAgunan'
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
    })
  } catch {
    return iso
  }
}

function formatMerkTipe(merk: string | null | undefined, tipe: string | null | undefined): string {
  const parts = [merk, tipe].map((v) => (v ?? '').trim()).filter(Boolean)
  return parts.length ? parts.join(' / ') : '—'
}

function dash(v: string | number | null | undefined): string {
  if (v == null || v === '') return '—'
  return String(v)
}

function safeFilenamePart(value: string | null | undefined, fallback: string): string {
  const cleaned = (value ?? '').replace(/[^\w.-]+/g, '_').replace(/^_+|_+$/g, '')
  return cleaned.slice(0, 64) || fallback
}

export type AgunanConsoleExportMeta = {
  tanggalSistem: string
  /** Kode cabang filter: 001 | 000. */
  cabang: string
}

function consoleFilename(meta: AgunanConsoleExportMeta, ext: 'xlsx' | 'pdf'): string {
  const tgl = safeFilenamePart(meta.tanggalSistem, 'export')
  const c = safeFilenamePart(meta.cabang, '001')
  return `laporan-agunan-${tgl}-${c}.${ext}`
}

function filterLines(meta: AgunanConsoleExportMeta): string[] {
  return [
    `Cabang: ${meta.cabang}`,
    `Posisi per: ${formatDate(meta.tanggalSistem)}`,
  ]
}

function withCabangColumn(
  cols: ResolvedReportColumn[],
  meta: AgunanConsoleExportMeta,
): ResolvedReportColumn[] {
  if (meta.cabang !== '000') return cols
  if (cols.some((c) => c.key === 'cabang')) return cols
  return [{ key: 'cabang', label: 'Cabang' }, ...cols]
}

function detailFilename(detail: LaporanAgunanDetail, ext: 'xlsx' | 'pdf'): string {
  const nopol = safeFilenamePart(detail.nomorPolisi, `id${detail.id}`)
  return `laporan-agunan-${nopol}.${ext}`
}

/* ─── Console (Layer 1) ─── */

function effectiveExportColumns(
  exportColumns: ResolvedReportColumn[],
): ResolvedReportColumn[] {
  return exportColumns.length > 0
    ? exportColumns
    : resolveExportColumns('AGUNAN', null)
}

function consoleCellValue(
  r: LaporanAgunanListItem,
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
    case 'nomorPolisi':
      return r.nomorPolisi ?? empty
    case 'merkTipe': {
      const merkTipe = formatMerkTipe(r.merk, r.tipe)
      if (mode === 'excel') return merkTipe === '—' ? '' : merkTipe
      return merkTipe
    }
    case 'nomorRekeningKredit':
      return r.nomorRekeningKredit ?? empty
    case 'nomorKontrak':
      return r.nomorKontrak ?? empty
    case 'debtorCif':
      return r.debtorCif ?? empty
    case 'debtorNama':
      return r.debtorNama ?? empty
    case 'nilaiTaksasi':
      return mode === 'excel' ? formatRpPlain(r.nilaiTaksasi) : formatRp(r.nilaiTaksasi)
    case 'jumlahFoto':
      return r.jumlahFoto ?? 0
    default:
      return empty
  }
}

function headersFrom(cols: ResolvedReportColumn[]): string[] {
  return cols.map((c) => c.label)
}

function consolePdfColumnStyles(cols: ResolvedReportColumn[]): Record<number, object> {
  const styles: Record<number, object> = {}
  cols.forEach((c, i) => {
    if (c.key === 'no') styles[i] = { halign: 'center', cellWidth: 32 }
    else if (c.key === 'nilaiTaksasi') styles[i] = { halign: 'right' }
    else if (c.key === 'jumlahFoto') styles[i] = { halign: 'right', cellWidth: 56 }
  })
  return styles
}

export async function exportLaporanAgunanConsoleExcel(
  rows: LaporanAgunanListItem[],
  meta: AgunanConsoleExportMeta,
  exportColumns: ResolvedReportColumn[],
  filename?: string,
) {
  const cols = withCabangColumn(effectiveExportColumns(exportColumns), meta)
  const letterhead = await loadLetterheadAssets()
  const list = rows ?? []
  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Agunan'],
    ...filterLines(meta).map((line) => [line]),
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [`Jumlah agunan: ${list.length}`],
    [],
    headersFrom(cols),
    ...list.map((r, i) => cols.map((c) => consoleCellValue(r, c.key, 'excel', i))),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Agunan')
  XLSX.writeFile(book, filename ?? consoleFilename(meta, 'xlsx'))
}

export async function exportLaporanAgunanConsolePdf(
  rows: LaporanAgunanListItem[],
  meta: AgunanConsoleExportMeta,
  exportColumns: ResolvedReportColumn[],
  filename?: string,
) {
  const cols = withCabangColumn(effectiveExportColumns(exportColumns), meta)
  const letterhead = await loadLetterheadAssets()
  const list = rows ?? []
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Laporan Agunan', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  for (const line of filterLines(meta)) {
    doc.text(line, 40, y)
    y += 12
  }
  doc.text(
    `${list.length} agunan · Diekspor: ${new Date().toLocaleString('id-ID')}`,
    40,
    y,
  )
  doc.setTextColor(0)

  autoTable(doc, {
    startY: y + 12,
    head: [headersFrom(cols)],
    body: list.map((r, i) =>
      cols.map((c) => String(consoleCellValue(r, c.key, 'pdf', i))),
    ),
    styles: { fontSize: 8, cellPadding: 3, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: consolePdfColumnStyles(cols),
  })

  if (list.length === 0) {
    const finalY =
      (doc as jsPDF & { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? y + 20
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Tidak ada data agunan sesuai filter.', 40, finalY + 16)
    doc.setTextColor(0)
  }

  doc.save(filename ?? consoleFilename(meta, 'pdf'))
}

/* ─── Detail (field agunan + daftar foto) ─── */

function fotoFilenames(detail: LaporanAgunanDetail): string[] {
  return (detail.foto ?? []).map(
    (f, i) => f.originalFilename?.trim() || `Foto ${f.urutan != null ? f.urutan + 1 : i + 1}`,
  )
}

export async function exportLaporanAgunanDetailExcel(
  detail: LaporanAgunanDetail,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const fotoNames = fotoFilenames(detail)
  const meta: (string | number)[][] = [
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Agunan — Detail'],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [],
    ['Ringkasan'],
    ['ID Agunan', detail.id],
    ['Status', detail.status ?? ''],
    ['No. Rekening Kredit', detail.nomorRekeningKredit ?? ''],
    [],
    ['Data Kendaraan'],
    ['Jenis Kendaraan', detail.jenisKendaraan ?? ''],
    ['Merk', detail.merk ?? ''],
    ['Type', detail.tipe ?? ''],
    ['Tahun Pembuatan', detail.tahunPembuatan ?? ''],
    ['Nomor Polisi', detail.nomorPolisi ?? ''],
    ['Warna', detail.warna ?? ''],
    ['Nomor Mesin', detail.nomorMesin ?? ''],
    ['Nomor Rangka', detail.nomorRangka ?? ''],
    [],
    ['STNK'],
    ['Nomor STNK', detail.stnkNomor ?? ''],
    ['Tanggal Berlaku (mulai)', formatDate(detail.stnkBerlakuMulai) === '—' ? '' : formatDate(detail.stnkBerlakuMulai)],
    ['s/d (Tanggal berakhir)', formatDate(detail.stnkBerlakuSampai) === '—' ? '' : formatDate(detail.stnkBerlakuSampai)],
    [],
    ['BPKB'],
    ['Atas Nama', detail.bpkbAtasNama ?? ''],
    ['Nomor BPKB', detail.bpkbNomor ?? ''],
    [
      'Tanggal Dikeluarkan',
      formatDate(detail.bpkbTanggalDikeluarkan) === '—'
        ? ''
        : formatDate(detail.bpkbTanggalDikeluarkan),
    ],
    ['Pemilik', detail.bpkbPemilik ?? ''],
    [],
    ['Nilai Taksasi & Keterangan'],
    ['Nilai Taksasi', formatRpPlain(detail.nilaiTaksasi)],
    ['Keterangan', detail.keterangan ?? ''],
    [
      'Dibuat',
      formatDateTime(detail.createdAt) === '—' ? '' : formatDateTime(detail.createdAt),
    ],
    [
      'Diperbarui',
      formatDateTime(detail.updatedAt) === '—' ? '' : formatDateTime(detail.updatedAt),
    ],
    [],
    ['Foto Agunan'],
    ['Jumlah foto', fotoNames.length],
  ]

  if (fotoNames.length === 0) {
    meta.push(['Daftar file', 'Tidak ada foto'])
  } else {
    meta.push(['Daftar file', fotoNames.join('; ')])
    meta.push([])
    meta.push(['No.', 'Nama file'])
    fotoNames.forEach((name, i) => {
      meta.push([i + 1, name])
    })
  }

  const sheet = XLSX.utils.aoa_to_sheet(meta)
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Detail Agunan')
  XLSX.writeFile(book, filename ?? detailFilename(detail, 'xlsx'))
}

export async function exportLaporanAgunanDetailPdf(
  detail: LaporanAgunanDetail,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const doc = new jsPDF({ orientation: 'portrait', unit: 'pt', format: 'a4' })
  const fotoNames = fotoFilenames(detail)

  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Laporan Agunan — Detail', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  doc.text(`Diekspor: ${new Date().toLocaleString('id-ID')}`, 40, y)
  doc.setTextColor(0)
  y += 16

  const ringkas = [
    `ID: ${detail.id} · Status: ${dash(detail.status)} · No. Polisi: ${dash(detail.nomorPolisi)}`,
    `No. Rekening Kredit: ${dash(detail.nomorRekeningKredit)}`,
    `Merk/Tipe: ${formatMerkTipe(detail.merk, detail.tipe)} · Tahun: ${dash(detail.tahunPembuatan)} · Warna: ${dash(detail.warna)}`,
    `No. Mesin: ${dash(detail.nomorMesin)} · No. Rangka: ${dash(detail.nomorRangka)}`,
    `Jenis: ${dash(detail.jenisKendaraan)} · Nilai Taksasi: ${formatRp(detail.nilaiTaksasi)}`,
  ]

  doc.setFontSize(8)
  const maxWidth = 515
  for (const line of ringkas) {
    const wrapped = doc.splitTextToSize(line, maxWidth)
    doc.text(wrapped, 40, y)
    y += 12 * (Array.isArray(wrapped) ? wrapped.length : 1)
  }

  autoTable(doc, {
    startY: y + 10,
    head: [['Field', 'Nilai']],
    body: [
      ['Jenis Kendaraan', dash(detail.jenisKendaraan)],
      ['Merk', dash(detail.merk)],
      ['Type', dash(detail.tipe)],
      ['Tahun Pembuatan', dash(detail.tahunPembuatan)],
      ['Nomor Polisi', dash(detail.nomorPolisi)],
      ['Warna', dash(detail.warna)],
      ['Nomor Mesin', dash(detail.nomorMesin)],
      ['Nomor Rangka', dash(detail.nomorRangka)],
      ['Nomor STNK', dash(detail.stnkNomor)],
      ['STNK berlaku mulai', formatDate(detail.stnkBerlakuMulai)],
      ['STNK berlaku sampai', formatDate(detail.stnkBerlakuSampai)],
      ['BPKB atas nama', dash(detail.bpkbAtasNama)],
      ['Nomor BPKB', dash(detail.bpkbNomor)],
      ['BPKB tanggal dikeluarkan', formatDate(detail.bpkbTanggalDikeluarkan)],
      ['BPKB pemilik', dash(detail.bpkbPemilik)],
      ['Nilai Taksasi', formatRp(detail.nilaiTaksasi)],
      ['Keterangan', dash(detail.keterangan)],
      ['Dibuat', formatDateTime(detail.createdAt)],
      ['Diperbarui', formatDateTime(detail.updatedAt)],
      ['Jumlah foto', String(fotoNames.length)],
    ],
    styles: { fontSize: 8, cellPadding: 3, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      0: { cellWidth: 160 },
    },
  })

  const afterFieldsY =
    (doc as jsPDF & { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? y + 40

  if (fotoNames.length > 0) {
    autoTable(doc, {
      startY: afterFieldsY + 14,
      head: [['No.', 'Nama file foto']],
      body: fotoNames.map((name, i) => [String(i + 1), name]),
      styles: { fontSize: 8, cellPadding: 3, overflow: 'linebreak' },
      headStyles: { fillColor: [25, 103, 210], textColor: 255 },
      alternateRowStyles: { fillColor: [245, 247, 250] },
      columnStyles: {
        0: { halign: 'center', cellWidth: 40 },
      },
    })
  } else {
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Tidak ada foto terlampir.', 40, afterFieldsY + 18)
    doc.setTextColor(0)
  }

  doc.save(filename ?? detailFilename(detail, 'pdf'))
}
