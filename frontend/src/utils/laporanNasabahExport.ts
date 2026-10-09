import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type {
  LaporanNasabahDetail,
  LaporanNasabahListItem,
  LaporanNasabahMutasiItem,
} from '../api/laporanNasabah'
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
  const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(iso)
  if (m) return `${m[3]}/${m[2]}/${m[1]}`
  return iso
}

/** HH:MM:SS:cs (2 digit), Asia/Jakarta — selaras tabel mutasi. */
function formatWaktuMutasi(iso: string | null | undefined): string {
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

function labelAktif(aktif: boolean): string {
  return aktif ? 'Aktif' : 'Tidak aktif'
}

function labelStatusKredit(status: string | null | undefined): string {
  switch ((status ?? '').toUpperCase()) {
    case 'ACTIVE':
      return 'Aktif'
    case 'PAID_OFF':
      return 'Lunas'
    case 'MENUNGGU_OTORISASI_DROPPING':
      return 'Menunggu Otorisasi'
    case 'DITOLAK':
      return 'Ditolak'
    default:
      return status && status.trim() !== '' ? status : '—'
  }
}

function labelProduk(kode: string | null | undefined, nama: string | null | undefined): string {
  if (nama && kode) return `${nama} (${kode})`
  return (nama && nama.trim()) || (kode && kode.trim()) || '—'
}

function safeFilenamePart(value: string | null | undefined, fallback: string): string {
  const cleaned = (value ?? '').replace(/[^\w.-]+/g, '_').replace(/^_+|_+$/g, '')
  return cleaned.slice(0, 64) || fallback
}

function consoleFilename(tanggalSistem: string, ext: 'xlsx' | 'pdf'): string {
  const tgl = safeFilenamePart(tanggalSistem, 'export')
  return `laporan-nasabah-${tgl}.${ext}`
}

function detailFilename(detail: LaporanNasabahDetail, ext: 'xlsx' | 'pdf'): string {
  const cif = safeFilenamePart(detail.identitas?.cif, `id${detail.debiturId}`)
  const tgl = safeFilenamePart(detail.tanggalSistem, '')
  return tgl
    ? `laporan-nasabah-${cif}-${tgl}.${ext}`
    : `laporan-nasabah-${cif}.${ext}`
}

function mutasiFilename(
  detail: LaporanNasabahDetail,
  from: string,
  to: string,
  ext: 'xlsx' | 'pdf',
): string {
  const cif = safeFilenamePart(detail.identitas?.cif, `id${detail.debiturId}`)
  const f = safeFilenamePart(from, 'from')
  const t = safeFilenamePart(to, 'to')
  return `laporan-nasabah-mutasi-${cif}-${f}_${t}.${ext}`
}

/* ─── Console (Layer 1) ─── */

function effectiveExportColumns(
  exportColumns: ResolvedReportColumn[],
): ResolvedReportColumn[] {
  return exportColumns.length > 0
    ? exportColumns
    : resolveExportColumns('NASABAH', null)
}

function consoleCellValue(
  r: LaporanNasabahListItem,
  key: string,
  mode: 'excel' | 'pdf',
  index: number,
): string | number {
  const empty = mode === 'excel' ? '' : '—'
  switch (key) {
    case 'no':
      return mode === 'excel' ? index + 1 : String(index + 1)
    case 'cif':
      return r.cif ?? empty
    case 'namaLengkap':
      return r.namaLengkap ?? empty
    case 'nik':
      return r.nik ?? empty
    case 'nomorHandphone':
      return r.nomorHandphone ?? empty
    case 'jumlahRekening':
      return mode === 'excel' ? (r.jumlahRekening ?? 0) : String(r.jumlahRekening ?? 0)
    case 'outstandingTotal':
      return mode === 'excel'
        ? formatRpPlain(r.outstandingTotal)
        : formatRp(r.outstandingTotal)
    case 'aktif':
      return labelAktif(r.aktif)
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
    else if (c.key === 'jumlahRekening' || c.key === 'outstandingTotal') {
      styles[i] = { halign: 'right' }
    }
  })
  return styles
}

export async function exportLaporanNasabahConsoleExcel(
  rows: LaporanNasabahListItem[],
  tanggalSistem: string,
  exportColumns: ResolvedReportColumn[],
  filename?: string,
) {
  const cols = effectiveExportColumns(exportColumns)
  const letterhead = await loadLetterheadAssets()
  const list = rows ?? []
  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Nasabah'],
    [`Posisi per: ${formatDate(tanggalSistem)}`],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [`Jumlah nasabah: ${list.length}`],
    [],
    headersFrom(cols),
    ...list.map((r, i) => cols.map((c) => consoleCellValue(r, c.key, 'excel', i))),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Nasabah')
  XLSX.writeFile(book, filename ?? consoleFilename(tanggalSistem, 'xlsx'))
}

export async function exportLaporanNasabahConsolePdf(
  rows: LaporanNasabahListItem[],
  tanggalSistem: string,
  exportColumns: ResolvedReportColumn[],
  filename?: string,
) {
  const cols = effectiveExportColumns(exportColumns)
  const letterhead = await loadLetterheadAssets()
  const list = rows ?? []
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Laporan Nasabah', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  doc.text(
    `Posisi per ${formatDate(tanggalSistem)} · ${list.length} nasabah · Diekspor: ${new Date().toLocaleString('id-ID')}`,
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
      (doc as jsPDF & { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? 80
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Tidak ada data nasabah sesuai filter.', 40, finalY + 16)
    doc.setTextColor(0)
  }

  doc.save(filename ?? consoleFilename(tanggalSistem, 'pdf'))
}

/* ─── Detail: Data Nasabah (identitas + norek) ─── */

export async function exportLaporanNasabahDetailExcel(
  detail: LaporanNasabahDetail,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const id = detail.identitas
  const rekening = detail.rekeningKredit ?? []

  const meta: (string | number)[][] = [
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Nasabah — Data Nasabah'],
    [`Posisi per: ${formatDate(detail.tanggalSistem)}`],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [],
    ['Identitas'],
    ['CIF', id.cif ?? ''],
    ['Nama', id.nama ?? ''],
    ['NIK', id.nik ?? ''],
    ['No. Handphone', id.hp ?? ''],
    ['Alamat', id.alamatRingkas ?? ''],
    ['Status aktif', labelAktif(id.aktif)],
    ['Status debitur', id.status ?? ''],
    [],
    ['Rekening Kredit'],
    ['No. Rekening Kredit', 'Nomor Kontrak', 'Produk', 'Status'],
  ]

  if (rekening.length === 0) {
    meta.push(['Belum ada rekening kredit', '', '', ''])
  } else {
    for (const r of rekening) {
      meta.push([
        r.nomorRekeningKredit ?? '',
        r.nomorKontrak ?? '',
        labelProduk(r.produkKode, r.produkNama) === '—'
          ? ''
          : labelProduk(r.produkKode, r.produkNama),
        labelStatusKredit(r.statusKredit),
      ])
    }
  }

  const sheet = XLSX.utils.aoa_to_sheet(meta)
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Data Nasabah')
  XLSX.writeFile(book, filename ?? detailFilename(detail, 'xlsx'))
}

export async function exportLaporanNasabahDetailPdf(
  detail: LaporanNasabahDetail,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  const id = detail.identitas
  const rekening = detail.rekeningKredit ?? []

  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Laporan Nasabah — Data Nasabah', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  doc.text(
    `Posisi per ${formatDate(detail.tanggalSistem)} · Diekspor: ${new Date().toLocaleString('id-ID')}`,
    40,
    y,
  )
  doc.setTextColor(0)
  y += 16

  const metaLines = [
    `CIF: ${id.cif ?? '—'} · Nama: ${id.nama ?? '—'} · NIK: ${id.nik ?? '—'}`,
    `HP: ${id.hp ?? '—'} · Status aktif: ${labelAktif(id.aktif)}${id.status ? ` · Status debitur: ${id.status}` : ''}`,
    `Alamat: ${id.alamatRingkas ?? '—'}`,
    `Jumlah rekening kredit: ${rekening.length}`,
  ]

  doc.setFontSize(8)
  const maxWidth = 760
  for (const line of metaLines) {
    const wrapped = doc.splitTextToSize(line, maxWidth)
    doc.text(wrapped, 40, y)
    y += 12 * (Array.isArray(wrapped) ? wrapped.length : 1)
  }

  if (rekening.length > 0) {
    autoTable(doc, {
      startY: y + 8,
      head: [['No. Rekening Kredit', 'Nomor Kontrak', 'Produk', 'Status']],
      body: rekening.map((r) => [
        r.nomorRekeningKredit ?? '—',
        r.nomorKontrak ?? '—',
        labelProduk(r.produkKode, r.produkNama),
        labelStatusKredit(r.statusKredit),
      ]),
      styles: { fontSize: 8, cellPadding: 3 },
      headStyles: { fillColor: [25, 103, 210], textColor: 255 },
      alternateRowStyles: { fillColor: [245, 247, 250] },
    })
  } else {
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Belum ada rekening kredit.', 40, y + 16)
    doc.setTextColor(0)
  }

  doc.save(filename ?? detailFilename(detail, 'pdf'))
}

/* ─── Mutasi (current filtered rows) ─── */

const MUTASI_HEADERS = [
  'No.',
  'Tanggal',
  'Waktu',
  'No. Transaksi',
  'Keterangan Sistem',
  'Keterangan User',
  'Debet',
  'Kredit',
  'Nominal',
  'Saldo',
  'Sumber',
] as const

export type MutasiExportMeta = {
  from: string
  to: string
  norekFilter?: string | null
}

function isSaldoAwal(r: LaporanNasabahMutasiItem): boolean {
  return r.source === 'SALDO_AWAL'
}

function mutasiBodyRow(r: LaporanNasabahMutasiItem, index: number): (string | number)[] {
  const awal = isSaldoAwal(r)
  return [
    index + 1,
    formatDate(r.tanggal) === '—' ? '' : formatDate(r.tanggal),
    awal ? '' : formatWaktuMutasi(r.waktu) === '—' ? '' : formatWaktuMutasi(r.waktu),
    awal ? '' : (r.noBukti ?? ''),
    r.keteranganSistem?.trim() || (awal ? 'Saldo Awal' : ''),
    awal ? '' : (r.keteranganUser ?? ''),
    awal ? '' : formatRpPlain(r.debet),
    awal ? '' : formatRpPlain(r.kredit),
    awal ? '' : formatRpPlain(r.nominal),
    formatRpPlain(r.saldo),
    r.source ?? '',
  ]
}

function mutasiPdfRow(r: LaporanNasabahMutasiItem, index: number): string[] {
  const awal = isSaldoAwal(r)
  return [
    String(index + 1),
    formatDate(r.tanggal),
    awal ? '—' : formatWaktuMutasi(r.waktu),
    awal ? '—' : (r.noBukti ?? '—'),
    r.keteranganSistem?.trim() || (awal ? 'Saldo Awal' : '—'),
    awal ? '—' : (r.keteranganUser?.trim() || '—'),
    awal ? '—' : formatRp(r.debet),
    awal ? '—' : formatRp(r.kredit),
    awal ? '—' : formatRp(r.nominal),
    r.saldo == null ? '—' : formatRp(r.saldo),
    r.source ?? '—',
  ]
}

export async function exportLaporanNasabahMutasiExcel(
  detail: LaporanNasabahDetail,
  rows: LaporanNasabahMutasiItem[],
  meta: MutasiExportMeta,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const list = rows ?? []
  const id = detail.identitas
  const norekLabel =
    meta.norekFilter && meta.norekFilter.trim() ? meta.norekFilter.trim() : 'Semua rekening'

  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Nasabah — Mutasi'],
    [`CIF: ${id.cif ?? ''} · Nama: ${id.nama ?? ''}`],
    [`Periode: ${formatDate(meta.from)} – ${formatDate(meta.to)}`],
    [`Filter norek: ${norekLabel}`],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [`Jumlah baris: ${list.length}`],
    [],
    [...MUTASI_HEADERS],
    ...list.map((r, i) => mutasiBodyRow(r, i)),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Mutasi')
  XLSX.writeFile(book, filename ?? mutasiFilename(detail, meta.from, meta.to, 'xlsx'))
}

export async function exportLaporanNasabahMutasiPdf(
  detail: LaporanNasabahDetail,
  rows: LaporanNasabahMutasiItem[],
  meta: MutasiExportMeta,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const list = rows ?? []
  const id = detail.identitas
  const norekLabel =
    meta.norekFilter && meta.norekFilter.trim() ? meta.norekFilter.trim() : 'Semua rekening'

  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Laporan Nasabah — Mutasi', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  doc.text(
    `CIF ${id.cif ?? '—'} · ${id.nama ?? '—'} · Periode ${formatDate(meta.from)} – ${formatDate(meta.to)} · Norek: ${norekLabel}`,
    40,
    y,
  )
  y += 12
  doc.text(
    `${list.length} baris · Diekspor: ${new Date().toLocaleString('id-ID')}`,
    40,
    y,
  )
  doc.setTextColor(0)

  autoTable(doc, {
    startY: y + 12,
    head: [[...MUTASI_HEADERS]],
    body: list.map((r, i) => mutasiPdfRow(r, i)),
    styles: { fontSize: 6.5, cellPadding: 2.5, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      0: { halign: 'center', cellWidth: 28 },
      6: { halign: 'right' },
      7: { halign: 'right' },
      8: { halign: 'right' },
      9: { halign: 'right' },
    },
  })

  if (list.length === 0) {
    const finalY =
      (doc as jsPDF & { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? 90
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Tidak ada mutasi pada rentang / filter ini.', 40, finalY + 16)
    doc.setTextColor(0)
  }

  doc.save(filename ?? mutasiFilename(detail, meta.from, meta.to, 'pdf'))
}
