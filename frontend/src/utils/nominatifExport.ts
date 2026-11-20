import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type {
  NominatifDetail,
  NominatifJadwalBerjalanBaris,
  NominatifJadwalRingkas,
  NominatifListItem,
} from '../api/nominatifKredit'
import { resolveExportColumns, type ResolvedReportColumn } from '../reportColumns'
import {
  drawPdfLetterhead,
  excelLetterheadPreamble,
  loadLetterheadAssets,
} from './companyLetterhead'

const EMPTY_JADWAL: NominatifJadwalRingkas = {
  totalAngsuran: 0,
  lunas: 0,
  belumJatuhTempo: 0,
  jatuhTempo: 0,
  tunggak: 0,
  sebagian: 0,
  angsuranPokokBulan: 0,
  angsuranBungaBulan: 0,
  totalAngsuranBulan: 0,
  totalKewajibanAngsuran: 0,
}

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

/** Tanggal untuk sel Excel: DD/MM/YYYY atau kosong (bukan em dash). */
function excelDate(iso: string | null | undefined): string {
  const d = formatDate(iso)
  return d === '—' ? '' : d
}

function labelStatus(status: string | null | undefined): string {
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

/** Selaras layar console: kode produk; fallback nama. */
function labelProduk(kode: string | null | undefined, nama: string | null | undefined): string {
  return (kode && kode.trim()) || (nama && nama.trim()) || '—'
}

function safeFilenamePart(value: string | null | undefined, fallback: string): string {
  const cleaned = (value ?? '').replace(/[^\w.-]+/g, '_').replace(/^_+|_+$/g, '')
  return cleaned.slice(0, 64) || fallback
}

export type NominatifConsoleExportMeta = {
  posisi: string
  /** Kode cabang filter: 001 | 000. */
  cabang: string
}

function consoleFilename(meta: NominatifConsoleExportMeta, ext: 'xlsx' | 'pdf'): string {
  const p = safeFilenamePart(meta.posisi, 'export')
  const c = safeFilenamePart(meta.cabang, '001')
  return `laporan-nominatif-${p}-${c}.${ext}`
}

function filterLines(meta: NominatifConsoleExportMeta): string[] {
  return [
    `Cabang: ${meta.cabang}`,
    `Posisi per: ${formatDate(meta.posisi)}`,
  ]
}

function withCabangColumn(
  cols: ResolvedReportColumn[],
  meta: NominatifConsoleExportMeta,
): ResolvedReportColumn[] {
  if (meta.cabang !== '000') return cols
  if (cols.some((c) => c.key === 'cabang')) return cols
  return [{ key: 'cabang', label: 'Cabang' }, ...cols]
}

function posisiLaporan(detail: NominatifDetail): string {
  return detail.posisi || detail.tanggalSistem || ''
}

function detailFilename(detail: NominatifDetail, ext: 'xlsx' | 'pdf'): string {
  const idPart = safeFilenamePart(
    detail.nomorRekeningKredit || detail.nomorKontrak || String(detail.loanContractId),
    String(detail.loanContractId || 'detail'),
  )
  const tgl = safeFilenamePart(posisiLaporan(detail), '')
  return tgl ? `nominatif-detail-${idPart}-${tgl}.${ext}` : `nominatif-detail-${idPart}.${ext}`
}

function formatRpExcelOrDash(n: number | null | undefined): string | number {
  if (n == null || Number.isNaN(Number(n))) return '—'
  return Number(n)
}

function effectiveExportColumns(
  exportColumns: ResolvedReportColumn[],
): ResolvedReportColumn[] {
  return exportColumns.length > 0
    ? exportColumns
    : resolveExportColumns('NOMINATIF_KREDIT', null)
}

function formatNasabahCell(
  r: NominatifListItem,
  mode: 'excel' | 'pdf',
): string {
  const cif = (r.debtorCif ?? '').trim()
  const nama = (r.debtorNama ?? '').trim()
  if (!cif && !nama) return mode === 'excel' ? '' : '—'
  if (cif && nama) return `${cif} ${nama}`
  return cif || nama
}

function consoleCellValue(
  r: NominatifListItem,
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
    case 'nomorRekeningKredit':
      return r.nomorRekeningKredit ?? empty
    case 'nomorKontrak':
      return r.nomorKontrak ?? empty
    case 'noReferensiInternal':
      if (mode === 'excel') return r.noReferensiInternal ?? ''
      return r.noReferensiInternal?.trim() ? r.noReferensiInternal : '—'
    case 'nasabah':
      return formatNasabahCell(r, mode)
    case 'produk': {
      const produk = labelProduk(r.productKode, r.productNama)
      if (mode === 'excel') return produk === '—' ? '' : produk
      return produk
    }
    case 'plafon':
      return mode === 'excel' ? formatRpPlain(r.plafon) : formatRp(r.plafon)
    case 'sisaPokokEff':
      return mode === 'excel' ? formatRpPlain(r.sisaPokokEff) : formatRp(r.sisaPokokEff)
    case 'sisaPokok':
      return mode === 'excel' ? formatRpPlain(r.sisaPokok) : formatRp(r.sisaPokok)
    case 'sisaBunga':
      return mode === 'excel' ? formatRpPlain(r.sisaBunga) : formatRp(r.sisaBunga)
    case 'denda':
      return mode === 'excel' ? formatRpPlain(r.denda) : formatRp(r.denda)
    case 'saldoTitipan':
      if (r.saldoTitipan == null || Number.isNaN(Number(r.saldoTitipan))) return '—'
      return mode === 'excel' ? formatRpPlain(r.saldoTitipan) : formatRp(r.saldoTitipan)
    case 'kolSaatIni':
      if (mode === 'excel') return r.kolSaatIni ?? ''
      return r.kolSaatIni == null ? '—' : String(r.kolSaatIni)
    case 'kolCif':
      if (mode === 'excel') return r.kolCif ?? ''
      return r.kolCif == null ? '—' : String(r.kolCif)
    case 'maxHariTunggak':
      return mode === 'excel' ? (r.maxHariTunggak ?? 0) : String(r.maxHariTunggak ?? 0)
    case 'tenorBulan':
      if (mode === 'excel') return r.tenorBulan ?? ''
      return r.tenorBulan == null ? '—' : String(r.tenorBulan)
    case 'tanggalMulai': {
      const tgl = formatDate(r.tanggalMulai)
      if (mode === 'excel') return tgl === '—' ? '' : tgl
      return tgl
    }
    case 'status':
      return labelStatus(r.status)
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
    if (c.key === 'no') styles[i] = { halign: 'center', cellWidth: 28 }
    else if (
      c.key === 'plafon' ||
      c.key === 'sisaPokokEff' ||
      c.key === 'sisaPokok' ||
      c.key === 'sisaBunga' ||
      c.key === 'denda' ||
      c.key === 'saldoTitipan' ||
      c.key === 'maxHariTunggak' ||
      c.key === 'tenorBulan'
    ) {
      styles[i] = { halign: 'right' }
    } else if (c.key === 'kolSaatIni' || c.key === 'kolCif') {
      styles[i] = { halign: 'center' }
    }
  })
  return styles
}

export async function exportNominatifConsoleExcel(
  rows: NominatifListItem[],
  meta: NominatifConsoleExportMeta,
  exportColumns: ResolvedReportColumn[],
  filename?: string,
) {
  const cols = withCabangColumn(effectiveExportColumns(exportColumns), meta)
  const letterhead = await loadLetterheadAssets()
  const list = rows ?? []
  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Nominatif Kredit'],
    ...filterLines(meta).map((line) => [line]),
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [`Jumlah rekening: ${list.length}`],
    [],
    headersFrom(cols),
    ...list.map((r, i) => cols.map((c) => consoleCellValue(r, c.key, 'excel', i))),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Nominatif')
  XLSX.writeFile(book, filename ?? consoleFilename(meta, 'xlsx'))
}

export async function exportNominatifConsolePdf(
  rows: NominatifListItem[],
  meta: NominatifConsoleExportMeta,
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
  doc.text('Laporan Nominatif Kredit', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  for (const line of filterLines(meta)) {
    doc.text(line, 40, y)
    y += 12
  }
  doc.text(
    `${list.length} rekening · Diekspor: ${new Date().toLocaleString('id-ID')}`,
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
    styles: { fontSize: 6.5, cellPadding: 2.5, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: consolePdfColumnStyles(cols),
  })

  if (list.length === 0) {
    const finalY =
      (doc as jsPDF & { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? 80
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Tidak ada data rekening sesuai filter.', 40, finalY + 16)
    doc.setTextColor(0)
  }

  doc.save(filename ?? consoleFilename(meta, 'pdf'))
}

export async function exportNominatifDetailExcel(detail: NominatifDetail, filename?: string) {
  const letterhead = await loadLetterheadAssets()
  const jr = detail.jadwalRingkas ?? EMPTY_JADWAL
  const agunan = detail.agunan ?? []

  const meta: (string | number)[][] = [
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Nominatif Kredit — Detail Rekening'],
    [`Posisi per: ${formatDate(posisiLaporan(detail))}`],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [],
    ['Identitas'],
    ['No. Rekening', detail.nomorRekeningKredit ?? ''],
    ['No. Kontrak', detail.nomorKontrak ?? ''],
    ['No. Ref', detail.noReferensiInternal ?? ''],
    ['CIF', detail.debtorCif ?? ''],
    ['NIK', detail.debtorNik ?? ''],
    ['Nama Nasabah', detail.debtorNama ?? ''],
    ['Status', labelStatus(detail.status)],
    ['KOL', detail.kolSaatIni ?? ''],
    ['KOL CIF', detail.kolCif ?? ''],
    ['Max Hari Tunggak', detail.maxHariTunggak ?? 0],
    [],
    ['Info Kredit'],
    [
      'Produk',
      detail.productNama && detail.productKode
        ? `${detail.productNama} (${detail.productKode})`
        : detail.productNama || detail.productKode || '',
    ],
    ['Metode Bunga', detail.metodeBunga || ''],
    ['Suku Bunga Flat (%)', detail.sukuBungaFlat ?? ''],
    ['Plafon', formatRpPlain(detail.plafon)],
    ['Uang Muka', formatRpPlain(detail.uangMuka)],
    ['Harga Kendaraan', formatRpPlain(detail.hargaKendaraan)],
    ['Tenor (bulan)', detail.tenorBulan ?? ''],
    ['Tgl Pengajuan', excelDate(detail.tanggalPengajuan)],
    ['Tgl Mulai', excelDate(detail.tanggalMulai)],
    ['Target Pencairan', excelDate(detail.targetPencairan)],
    ['Tujuan Penggunaan', detail.tujuanPenggunaan ?? ''],
    [],
    ['Ringkasan Saldo'],
    ['Sisa Pokok Ef.', formatRpPlain(detail.sisaPokokEff)],
    ['Sisa Pokok', formatRpPlain(detail.sisaPokok)],
    ['Sisa Bunga', formatRpPlain(detail.sisaBunga)],
    ['Denda', formatRpPlain(detail.denda)],
    ['Saldo Titipan', formatRpExcelOrDash(detail.saldoTitipan)],
    ['PPKA Tercatat', formatRpExcelOrDash(detail.saldoPpkaTercatat)],
    ['LTV (%)', detail.ltvPercent ?? ''],
    [],
    ['Ringkasan Jadwal'],
    ['Total Angsuran (baris)', jr.totalAngsuran ?? 0],
    ['Lunas', jr.lunas ?? 0],
    ['Belum Jatuh Tempo', jr.belumJatuhTempo ?? 0],
    ['Jatuh Tempo', jr.jatuhTempo ?? 0],
    ['Tunggak', jr.tunggak ?? 0],
    ['Sebagian', jr.sebagian ?? 0],
    ['Angsuran Pokok / Bulan', formatRpPlain(jr.angsuranPokokBulan)],
    ['Angsuran Bunga / Bulan', formatRpPlain(jr.angsuranBungaBulan)],
    ['Total Angsuran / Bulan', formatRpPlain(jr.totalAngsuranBulan)],
    ['Total Kewajiban Angsuran', formatRpPlain(jr.totalKewajibanAngsuran)],
    [],
    ['Agunan (COMPLETE)'],
    [
      'Jenis',
      'Merk',
      'Tipe',
      'Tahun',
      'No. Polisi',
      'No. Mesin',
      'No. Rangka',
      'Nilai Taksasi',
    ],
  ]

  if (detail.agunanTersedia === false) {
    meta.push(['Agunan tidak tersimpan pada posisi ini.', '', '', '', '', '', '', ''])
  } else if (agunan.length === 0) {
    meta.push(['Tidak ada agunan COMPLETE.', '', '', '', '', '', '', ''])
  } else {
    for (const a of agunan) {
      meta.push([
        a.jenisKendaraan ?? '',
        a.merk ?? '',
        a.tipe ?? '',
        a.tahunPembuatan ?? '',
        a.nomorPolisi ?? '',
        a.nomorMesin ?? '',
        a.nomorRangka ?? '',
        formatRpPlain(a.nilaiTaksasi),
      ])
    }
  }

  const sheet = XLSX.utils.aoa_to_sheet(meta)
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Detail')
  XLSX.writeFile(book, filename ?? detailFilename(detail, 'xlsx'))
}

export async function exportNominatifDetailPdf(detail: NominatifDetail, filename?: string) {
  const letterhead = await loadLetterheadAssets()
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  const jr = detail.jadwalRingkas ?? EMPTY_JADWAL
  const agunan = detail.agunan ?? []

  const produkLabel =
    detail.productNama && detail.productKode
      ? `${detail.productNama} (${detail.productKode})`
      : detail.productNama || detail.productKode || '—'

  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Laporan Nominatif Kredit — Detail Rekening', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  doc.text(
    `Posisi per ${formatDate(posisiLaporan(detail))} · Diekspor: ${new Date().toLocaleString('id-ID')}`,
    40,
    y,
  )
  doc.setTextColor(0)
  y += 16

  const metaLines = [
    `No. Rekening: ${detail.nomorRekeningKredit ?? '—'} · No. Kontrak: ${detail.nomorKontrak ?? '—'} · No. Ref: ${detail.noReferensiInternal?.trim() ? detail.noReferensiInternal : '—'}`,
    `Nasabah: ${detail.debtorNama ?? '—'}${detail.debtorCif ? ` · CIF ${detail.debtorCif}` : ''}${detail.debtorNik ? ` · NIK ${detail.debtorNik}` : ''}`,
    `Produk: ${produkLabel} · Status: ${labelStatus(detail.status)} · KOL: ${detail.kolSaatIni ?? '—'} · KOL CIF: ${detail.kolCif ?? '—'} · Max tunggak: ${detail.maxHariTunggak ?? 0} hari`,
    `Plafon: ${formatRp(detail.plafon)} · Sisa Pokok Ef.: ${formatRp(detail.sisaPokokEff)} · Sisa P/B/D: ${formatRp(detail.sisaPokok)} / ${formatRp(detail.sisaBunga)} / ${formatRp(detail.denda)}`,
    `Titipan: ${formatRp(detail.saldoTitipan)} · PPKA: ${formatRp(detail.saldoPpkaTercatat)} · LTV: ${detail.ltvPercent != null ? `${detail.ltvPercent}%` : '—'}`,
    `Jadwal: ${jr.totalAngsuran ?? 0} angsuran · Lunas ${jr.lunas ?? 0} · Belum JT ${jr.belumJatuhTempo ?? 0} · JT ${jr.jatuhTempo ?? 0} · Tunggak ${jr.tunggak ?? 0} · Sebagian ${jr.sebagian ?? 0}`,
    `Angsuran/bln: Pokok ${formatRp(jr.angsuranPokokBulan)} · Bunga ${formatRp(jr.angsuranBungaBulan)} · Total ${formatRp(jr.totalAngsuranBulan)} · Total kewajiban ${formatRp(jr.totalKewajibanAngsuran)}`,
    `Tenor: ${detail.tenorBulan != null ? `${detail.tenorBulan} bln` : '—'} · Bunga: ${detail.sukuBungaFlat != null ? `${detail.sukuBungaFlat}% (${detail.metodeBunga || 'FLAT'})` : '—'} · Tgl mulai: ${formatDate(detail.tanggalMulai)}`,
  ]

  doc.setFontSize(8)
  const maxWidth = 760
  for (const line of metaLines) {
    const wrapped = doc.splitTextToSize(line, maxWidth)
    doc.text(wrapped, 40, y)
    y += 12 * (Array.isArray(wrapped) ? wrapped.length : 1)
  }

  if (detail.agunanTersedia === false) {
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Agunan tidak tersimpan pada posisi ini.', 40, y + 16)
    doc.setTextColor(0)
  } else if (agunan.length > 0) {
    autoTable(doc, {
      startY: y + 8,
      head: [['Jenis', 'Merk/Tipe', 'Tahun', 'No. Polisi', 'No. Mesin', 'No. Rangka', 'Nilai Taksasi']],
      body: agunan.map((a) => [
        a.jenisKendaraan ?? '—',
        [a.merk, a.tipe].filter(Boolean).join(' ') || '—',
        a.tahunPembuatan == null ? '—' : String(a.tahunPembuatan),
        a.nomorPolisi ?? '—',
        a.nomorMesin ?? '—',
        a.nomorRangka ?? '—',
        formatRp(a.nilaiTaksasi),
      ]),
      styles: { fontSize: 7, cellPadding: 3 },
      headStyles: { fillColor: [25, 103, 210], textColor: 255 },
      alternateRowStyles: { fillColor: [245, 247, 250] },
      columnStyles: {
        2: { halign: 'center' },
        6: { halign: 'right' },
      },
    })
  } else {
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Tidak ada agunan COMPLETE.', 40, y + 16)
    doc.setTextColor(0)
  }

  doc.save(filename ?? detailFilename(detail, 'pdf'))
}

function labelStatusAngsuran(status: string | null | undefined): string {
  switch ((status ?? '').toUpperCase()) {
    case 'BEFOREDUE':
      return 'Belum Jatuh Tempo'
    case 'DUE':
      return 'Jatuh Tempo'
    case 'OVERDUE':
      return 'Tunggak'
    case 'PARTIAL':
      return 'Sebagian'
    case 'PAID':
      return 'Lunas'
    default:
      return status && status.trim() !== '' ? status : '—'
  }
}

function labelSumberAlokasi(sumber: string | null | undefined): string {
  switch ((sumber ?? '').toUpperCase()) {
    case 'AUTO_DEBET':
      return 'Auto Debet'
    case 'MANUAL_DEBET':
      return 'Manual Debet'
    case 'PELUNASAN_DIPERCEPAT':
      return 'Pelunasan Dipercepat'
    default:
      return sumber && sumber.trim() !== '' ? sumber : '—'
  }
}

function jadwalBerjalanFilename(detail: NominatifDetail, ext: 'xlsx' | 'pdf'): string {
  const idPart = safeFilenamePart(
    detail.nomorRekeningKredit || detail.nomorKontrak || String(detail.loanContractId),
    String(detail.loanContractId || 'jadwal'),
  )
  const tgl = safeFilenamePart(posisiLaporan(detail), '')
  return tgl
    ? `jadwal-angsuran-berjalan-${idPart}-${tgl}.${ext}`
    : `jadwal-angsuran-berjalan-${idPart}.${ext}`
}

const JADWAL_BERJALAN_HEADERS = [
  'No.',
  'Tgl Jatuh Tempo',
  'Pokok',
  'Bunga',
  'Total',
  'Sisa Pokok',
  'Sisa Bunga',
  'Denda',
  'Hari Tunggak',
  'Status',
  'Angsuran Aktif',
] as const

const RIWAYAT_HEADERS = [
  'No. Angsuran',
  'Tanggal',
  'Sumber',
  'Potong Pokok',
  'Potong Bunga',
  'Potong Denda',
  'Total Potong',
  'Titipan Sebelum',
  'Titipan Sesudah',
  'Status Sebelum',
  'Status Sesudah',
  'Keterangan',
] as const

function jadwalBerjalanBodyRow(r: NominatifJadwalBerjalanBaris): (string | number)[] {
  return [
    r.noAngsuran,
    excelDate(r.tglJatuhTempo),
    formatRpPlain(r.pokok),
    formatRpPlain(r.bunga),
    formatRpPlain(r.total),
    formatRpPlain(r.sisaPokok),
    formatRpPlain(r.sisaBunga),
    formatRpPlain(r.denda),
    r.hariTunggak ?? 0,
    labelStatusAngsuran(r.status),
    r.aktif ? 'Ya' : 'Tidak',
  ]
}

function jadwalBerjalanPdfRow(r: NominatifJadwalBerjalanBaris): string[] {
  return [
    String(r.noAngsuran),
    formatDate(r.tglJatuhTempo),
    formatRp(r.pokok),
    formatRp(r.bunga),
    formatRp(r.total),
    formatRp(r.sisaPokok),
    formatRp(r.sisaBunga),
    formatRp(r.denda),
    String(r.hariTunggak ?? 0),
    labelStatusAngsuran(r.status),
    r.aktif ? 'Ya' : 'Tidak',
  ]
}

function riwayatExcelRow(
  noAngsuran: number,
  rw: NominatifJadwalBerjalanBaris['riwayat'][number],
): (string | number)[] {
  return [
    noAngsuran,
    excelDate(rw.businessDate),
    labelSumberAlokasi(rw.sumber),
    formatRpPlain(rw.potongPokok),
    formatRpPlain(rw.potongBunga),
    formatRpPlain(rw.potongDenda),
    formatRpPlain(rw.totalPotong),
    formatRpPlain(rw.saldoTitipanSebelum),
    formatRpPlain(rw.saldoTitipanSesudah),
    labelStatusAngsuran(rw.statusBarisSebelum),
    labelStatusAngsuran(rw.statusBarisSesudah),
    rw.keterangan ?? '',
  ]
}

function riwayatPdfRow(
  noAngsuran: number,
  rw: NominatifJadwalBerjalanBaris['riwayat'][number],
): string[] {
  return [
    String(noAngsuran),
    formatDate(rw.businessDate),
    labelSumberAlokasi(rw.sumber),
    formatRp(rw.potongPokok),
    formatRp(rw.potongBunga),
    formatRp(rw.potongDenda),
    formatRp(rw.totalPotong),
    formatRp(rw.saldoTitipanSebelum),
    formatRp(rw.saldoTitipanSesudah),
    labelStatusAngsuran(rw.statusBarisSebelum),
    labelStatusAngsuran(rw.statusBarisSesudah),
    rw.keterangan?.trim() ? rw.keterangan : '—',
  ]
}

function lastAutoTableY(doc: jsPDF, fallback: number): number {
  return (doc as jsPDF & { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? fallback
}

/** Export khusus Jadwal Angsuran Berjalan + riwayat (isi expand +). */
export async function exportNominatifJadwalBerjalanExcel(
  detail: NominatifDetail,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const baris = detail.jadwalBerjalan?.baris ?? []
  const posisi = detail.jadwalBerjalan?.posisi
  const riwayatRows: (string | number)[][] = []
  for (const b of baris) {
    for (const rw of b.riwayat ?? []) {
      riwayatRows.push(riwayatExcelRow(b.noAngsuran, rw))
    }
  }

  const meta: (string | number)[][] = [
    ...excelLetterheadPreamble(letterhead),
    ['Jadwal Angsuran Berjalan'],
    [`Posisi per: ${formatDate(posisiLaporan(detail))}`],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    ['No. Rekening', detail.nomorRekeningKredit ?? ''],
    ['No. Kontrak', detail.nomorKontrak ?? ''],
    ['No. Ref', detail.noReferensiInternal ?? ''],
    ['CIF', detail.debtorCif ?? ''],
    ['Nama Nasabah', detail.debtorNama ?? ''],
    [
      'Posisi Angsuran',
      posisi?.ringkas?.trim()
        ? posisi.ringkas
        : baris.length === 0
          ? 'Belum ada jadwal angsuran'
          : 'Tidak ada angsuran aktif — semua angsuran sudah lunas.',
    ],
    [],
    [...JADWAL_BERJALAN_HEADERS],
  ]

  if (baris.length === 0) {
    meta.push(['Tidak ada jadwal angsuran.', '', '', '', '', '', '', '', '', '', ''])
  } else {
    for (const b of baris) {
      meta.push(jadwalBerjalanBodyRow(b))
    }
  }

  const sheetJadwal = XLSX.utils.aoa_to_sheet(meta)
  const sheetRiwayat = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    ['Riwayat Pembayaran Angsuran'],
    [`Posisi per: ${formatDate(posisiLaporan(detail))}`],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    ['No. Rekening', detail.nomorRekeningKredit ?? ''],
    ['No. Kontrak', detail.nomorKontrak ?? ''],
    ['Nama Nasabah', detail.debtorNama ?? ''],
    [],
    [...RIWAYAT_HEADERS],
    ...(riwayatRows.length > 0
      ? riwayatRows
      : [['Belum ada riwayat pembayaran.', '', '', '', '', '', '', '', '', '', '', '']]),
  ])

  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheetJadwal, 'Jadwal Berjalan')
  XLSX.utils.book_append_sheet(book, sheetRiwayat, 'Riwayat')
  XLSX.writeFile(book, filename ?? jadwalBerjalanFilename(detail, 'xlsx'))
}

/** Export PDF Jadwal Angsuran Berjalan + riwayat per angsuran (setara expand semua +). */
export async function exportNominatifJadwalBerjalanPdf(
  detail: NominatifDetail,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const baris = detail.jadwalBerjalan?.baris ?? []
  const posisi = detail.jadwalBerjalan?.posisi
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })

  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Jadwal Angsuran Berjalan', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  doc.text(
    `Posisi per ${formatDate(posisiLaporan(detail))} · Diekspor: ${new Date().toLocaleString('id-ID')}`,
    40,
    y,
  )
  doc.setTextColor(0)
  y += 14

  const posisiText = posisi?.ringkas?.trim()
    ? posisi.ringkas
    : baris.length === 0
      ? 'Belum ada jadwal angsuran'
      : 'Tidak ada angsuran aktif — semua angsuran sudah lunas.'

  const metaLines = [
    `No. Rekening: ${detail.nomorRekeningKredit ?? '—'} · No. Kontrak: ${detail.nomorKontrak ?? '—'} · No. Ref: ${detail.noReferensiInternal?.trim() ? detail.noReferensiInternal : '—'}`,
    `Nasabah: ${detail.debtorNama ?? '—'}${detail.debtorCif ? ` · CIF ${detail.debtorCif}` : ''}`,
    `Posisi: ${posisiText}`,
  ]
  doc.setFontSize(8)
  for (const line of metaLines) {
    const wrapped = doc.splitTextToSize(line, 760)
    doc.text(wrapped, 40, y)
    y += 11 * (Array.isArray(wrapped) ? wrapped.length : 1)
  }

  autoTable(doc, {
    startY: y + 8,
    head: [[...JADWAL_BERJALAN_HEADERS]],
    body:
      baris.length > 0
        ? baris.map((r) => jadwalBerjalanPdfRow(r))
        : [['—', 'Tidak ada jadwal angsuran', '', '', '', '', '', '', '', '', '']],
    styles: { fontSize: 7, cellPadding: 2.5, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      0: { halign: 'center', cellWidth: 28 },
      2: { halign: 'right' },
      3: { halign: 'right' },
      4: { halign: 'right' },
      5: { halign: 'right' },
      6: { halign: 'right' },
      7: { halign: 'right' },
      8: { halign: 'center' },
      10: { halign: 'center' },
    },
  })

  y = lastAutoTableY(doc, y) + 18

  doc.setFont('helvetica', 'bold')
  doc.setFontSize(11)
  doc.setTextColor(0)
  doc.text('Riwayat Pembayaran (semua angsuran)', 40, y)
  y += 10

  const allRiwayat: string[][] = []
  for (const b of baris) {
    for (const rw of b.riwayat ?? []) {
      allRiwayat.push(riwayatPdfRow(b.noAngsuran, rw))
    }
  }

  if (allRiwayat.length === 0) {
    doc.setFont('helvetica', 'normal')
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Belum ada riwayat pembayaran untuk angsuran mana pun.', 40, y + 12)
    doc.setTextColor(0)
  } else {
    autoTable(doc, {
      startY: y + 6,
      head: [[...RIWAYAT_HEADERS]],
      body: allRiwayat,
      styles: { fontSize: 6.5, cellPadding: 2, overflow: 'linebreak' },
      headStyles: { fillColor: [25, 103, 210], textColor: 255 },
      alternateRowStyles: { fillColor: [245, 247, 250] },
      columnStyles: {
        0: { halign: 'center', cellWidth: 36 },
        3: { halign: 'right' },
        4: { halign: 'right' },
        5: { halign: 'right' },
        6: { halign: 'right' },
        7: { halign: 'right' },
        8: { halign: 'right' },
      },
    })
  }

  doc.save(filename ?? jadwalBerjalanFilename(detail, 'pdf'))
}
