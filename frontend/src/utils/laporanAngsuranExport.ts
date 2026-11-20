import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type {
  JtoAsOfMode,
  JtoListItem,
  KolekListItem,
  KolekNplSummary,
} from '../api/collection'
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

function excelDate(iso: string | null | undefined): string {
  const d = formatDate(iso)
  return d === '—' ? '' : d
}

function safeFilenamePart(value: string | null | undefined, fallback: string): string {
  const cleaned = (value ?? '').replace(/[^\w.-]+/g, '_').replace(/^_+|_+$/g, '')
  return cleaned.slice(0, 64) || fallback
}

function mapNum(
  map: Record<string, number> | Record<number, number> | null | undefined,
  key: number,
): number {
  if (!map) return 0
  const raw = (map as Record<string | number, number>)[key] ?? (map as Record<string, number>)[String(key)]
  const n = Number(raw)
  return Number.isFinite(n) ? n : 0
}

function formatNplPct(ratio: number | null | undefined): string {
  if (ratio == null || Number.isNaN(Number(ratio))) return '—'
  return `${(Number(ratio) * 100).toLocaleString('id-ID', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}%`
}

function modeLabel(
  mode: JtoAsOfMode | null | undefined,
  asOf: string | null | undefined,
  tanggalSistem: string | null | undefined,
): string {
  const t = formatDate(asOf)
  const s = formatDate(tanggalSistem)
  if (mode === 'PROJECTION') {
    return `Proyeksi — asumsi tidak ada pembayaran hingga tanggal ${t}`
  }
  if (mode === 'SNAPSHOT') {
    return `Posisi historis EOD per tanggal ${t} (tanggal sistem: ${s})`
  }
  return `Tanggal laporan: ${t} (live) — tanggal sistem: ${s}`
}

export type LaporanAngsuranExportMeta = {
  tanggalSistem: string
  asOf: string
  mode: JtoAsOfMode
  /** Kode cabang filter: 001 | 000. */
  cabang: string
  tab: 'jto' | 'kolek'
}

function angsuranFilterLines(meta: LaporanAngsuranExportMeta): string[] {
  return [`Cabang: ${meta.cabang}`]
}

function withCabangColumn(
  cols: ResolvedReportColumn[],
  meta: LaporanAngsuranExportMeta,
): ResolvedReportColumn[] {
  if (meta.cabang !== '000') return cols
  if (cols.some((c) => c.key === 'cabang')) return cols
  return [{ key: 'cabang', label: 'Cabang' }, ...cols]
}

/* ─── JTO (prefs-aware; reportKey ANGSURAN) ─── */

const JTO_AMOUNT_KEYS = new Set(['sisaPokok', 'sisaBunga', 'denda', 'totalTgk'])
const JTO_RIGHT_KEYS = new Set(['noAngsuran', 'hariTunggak', ...JTO_AMOUNT_KEYS])
const JTO_CENTER_KEYS = new Set(['no', 'kolSaatIni', 'kolCif'])

function effectiveJtoExportColumns(
  exportColumns: ResolvedReportColumn[],
): ResolvedReportColumn[] {
  return exportColumns.length > 0
    ? exportColumns
    : resolveExportColumns('ANGSURAN', null)
}

function jtoCellValue(
  r: JtoListItem,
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
    case 'debtorNama':
      return r.debtorNama ?? empty
    case 'noAngsuran':
      if (r.noAngsuran == null) return empty
      return mode === 'excel' ? r.noAngsuran : String(r.noAngsuran)
    case 'tglJatuhTempo':
      return mode === 'excel' ? excelDate(r.tglJatuhTempo) : formatDate(r.tglJatuhTempo)
    case 'hariTunggak':
      return r.hariTunggak ?? 0
    case 'sisaPokok':
      return mode === 'excel' ? formatRpPlain(r.sisaPokok) : formatRp(r.sisaPokok)
    case 'sisaBunga':
      return mode === 'excel' ? formatRpPlain(r.sisaBunga) : formatRp(r.sisaBunga)
    case 'denda':
      return mode === 'excel' ? formatRpPlain(r.denda) : formatRp(r.denda)
    case 'totalTgk': {
      const total = r.sisaPokok + r.sisaBunga + r.denda
      return mode === 'excel' ? formatRpPlain(total) : formatRp(total)
    }
    case 'kolSaatIni':
      if (r.kolSaatIni == null) return empty
      return mode === 'excel' ? r.kolSaatIni : String(r.kolSaatIni)
    case 'kolCif':
      if (r.kolCif == null) return empty
      return mode === 'excel' ? r.kolCif : String(r.kolCif)
    default:
      return empty
  }
}

function jtoHeadersFrom(cols: ResolvedReportColumn[]): string[] {
  return cols.map((c) => c.label)
}

function jtoPdfColumnStyles(cols: ResolvedReportColumn[]): Record<number, object> {
  const styles: Record<number, object> = {}
  cols.forEach((c, i) => {
    if (c.key === 'no') styles[i] = { halign: 'center', cellWidth: 28 }
    else if (JTO_CENTER_KEYS.has(c.key)) styles[i] = { halign: 'center' }
    else if (JTO_RIGHT_KEYS.has(c.key)) styles[i] = { halign: 'right' }
  })
  return styles
}

function jtoFilename(meta: LaporanAngsuranExportMeta, ext: 'xlsx' | 'pdf'): string {
  const tgl = safeFilenamePart(meta.asOf, 'export')
  const cab = safeFilenamePart(meta.cabang, '001')
  return `laporan-angsuran-${meta.tab}-${tgl}-${cab}.${ext}`
}

export async function exportLaporanAngsuranJtoExcel(
  rows: JtoListItem[],
  meta: LaporanAngsuranExportMeta,
  exportColumns: ResolvedReportColumn[],
  filename?: string,
) {
  const cols = withCabangColumn(effectiveJtoExportColumns(exportColumns), meta)
  const letterhead = await loadLetterheadAssets()
  const list = rows ?? []
  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Angsuran — JTO'],
    ...angsuranFilterLines(meta).map((line) => [line]),
    [modeLabel(meta.mode, meta.asOf, meta.tanggalSistem)],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [`Jumlah baris: ${list.length}`],
    [],
    jtoHeadersFrom(cols),
    ...list.map((r, i) => cols.map((c) => jtoCellValue(r, c.key, 'excel', i))),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'JTO')
  XLSX.writeFile(book, filename ?? jtoFilename(meta, 'xlsx'))
}

export async function exportLaporanAngsuranJtoPdf(
  rows: JtoListItem[],
  meta: LaporanAngsuranExportMeta,
  exportColumns: ResolvedReportColumn[],
  filename?: string,
) {
  const cols = withCabangColumn(effectiveJtoExportColumns(exportColumns), meta)
  const letterhead = await loadLetterheadAssets()
  const list = rows ?? []
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Laporan Angsuran — JTO', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  for (const line of angsuranFilterLines(meta)) {
    doc.text(line, 40, y)
    y += 12
  }
  doc.text(modeLabel(meta.mode, meta.asOf, meta.tanggalSistem), 40, y)
  y += 14
  doc.text(
    `${list.length} baris · Diekspor: ${new Date().toLocaleString('id-ID')}`,
    40,
    y,
  )
  y += 12
  doc.setTextColor(0)

  autoTable(doc, {
    startY: y + 6,
    head: [jtoHeadersFrom(cols)],
    body: list.map((r, i) =>
      cols.map((c) => String(jtoCellValue(r, c.key, 'pdf', i))),
    ),
    styles: { fontSize: 7, cellPadding: 2.5, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: jtoPdfColumnStyles(cols),
  })

  if (list.length === 0) {
    const finalY =
      (doc as jsPDF & { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? y + 20
    doc.setFontSize(8)
    doc.setTextColor(120)
    doc.text('Tidak ada data.', 40, finalY + 16)
  }

  doc.save(filename ?? jtoFilename(meta, 'pdf'))
}

/* ─── Kolek + NPL ─── */

function kolekHeaders(meta: LaporanAngsuranExportMeta): string[] {
  const headers = [
    'No.',
    'No. Rekening',
  'No. Kontrak',
  'Nama Debitur',
  'KOL',
  'KOL CIF',
  'Hari Tunggak (max)',
  'Tgk Pokok',
  'Tgk Bunga',
  'Denda',
  'Total Tgk',
    'Saldo Berjalan',
  ]
  if (meta.cabang === '000') return ['Cabang', ...headers]
  return headers
}

function kolekBodyRow(
  r: KolekListItem,
  index: number,
  meta: LaporanAngsuranExportMeta,
): (string | number)[] {
  const row = [
    index + 1,
    r.nomorRekeningKredit ?? '',
    r.nomorKontrak ?? '',
    r.debtorNama ?? '',
    r.kolSaatIni ?? '',
    r.kolCif ?? '',
    r.maxHariTunggak ?? 0,
    formatRpPlain(r.sisaPokok),
    formatRpPlain(r.sisaBunga),
    formatRpPlain(r.denda),
    formatRpPlain(r.sisaPokok + r.sisaBunga + r.denda),
    formatRpPlain(r.saldoBerjalan),
  ]
  if (meta.cabang === '000') return [r.kodeCabang?.trim() || '', ...row]
  return row
}

function kolekPdfRow(
  r: KolekListItem,
  index: number,
  meta: LaporanAngsuranExportMeta,
): string[] {
  const row = [
    String(index + 1),
    r.nomorRekeningKredit ?? '—',
    r.nomorKontrak ?? '—',
    r.debtorNama ?? '—',
    r.kolSaatIni == null ? '—' : String(r.kolSaatIni),
    r.kolCif == null ? '—' : String(r.kolCif),
    String(r.maxHariTunggak ?? 0),
    formatRp(r.sisaPokok),
    formatRp(r.sisaBunga),
    formatRp(r.denda),
    formatRp(r.sisaPokok + r.sisaBunga + r.denda),
    formatRp(r.saldoBerjalan),
  ]
  if (meta.cabang === '000') return [r.kodeCabang?.trim() || '—', ...row]
  return row
}

function nplSummaryRows(npl: KolekNplSummary | null | undefined): (string | number)[][] {
  if (!npl) {
    return [['Ringkasan NPL', 'Tidak tersedia']]
  }
  const rows: (string | number)[][] = [
    ['Ringkasan NPL (group by KOL CIF)'],
    ['KOL CIF', 'Jumlah kontrak (baki > 0)', 'Baki Debet'],
  ]
  for (let k = 1; k <= 5; k++) {
    rows.push([`KOL CIF ${k}`, mapNum(npl.countPerKol, k), formatRpPlain(mapNum(npl.bakiPerKol, k))])
  }
  rows.push(['Total portfolio (KOL CIF 1–5)', '', formatRpPlain(npl.totalBaki)])
  rows.push(['Baki NPL (KOL CIF 3–5)', '', formatRpPlain(npl.bakiNpl)])
  rows.push(['Rasio NPL', '', formatNplPct(npl.nplRatio)])
  return rows
}

function nplPdfBody(npl: KolekNplSummary | null | undefined): string[][] {
  if (!npl) {
    return [['Tidak tersedia', '', '']]
  }
  const rows: string[][] = []
  for (let k = 1; k <= 5; k++) {
    rows.push([
      `KOL CIF ${k}`,
      String(mapNum(npl.countPerKol, k)),
      formatRp(mapNum(npl.bakiPerKol, k)),
    ])
  }
  rows.push(['Total portfolio (KOL CIF 1–5)', '', formatRp(npl.totalBaki)])
  rows.push(['Baki NPL (KOL CIF 3–5)', '', formatRp(npl.bakiNpl)])
  rows.push(['Rasio NPL', '', formatNplPct(npl.nplRatio)])
  return rows
}

function kolekFilename(meta: LaporanAngsuranExportMeta, ext: 'xlsx' | 'pdf'): string {
  return jtoFilename(meta, ext)
}

export async function exportLaporanAngsuranKolekExcel(
  rows: KolekListItem[],
  meta: LaporanAngsuranExportMeta,
  npl: KolekNplSummary | null | undefined,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const list = rows ?? []
  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Angsuran — Kolek'],
    ...angsuranFilterLines(meta).map((line) => [line]),
    [modeLabel(meta.mode, meta.asOf, meta.tanggalSistem)],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [`Jumlah kontrak (filter): ${list.length}`],
    [],
    kolekHeaders(meta),
    ...list.map((r, i) => kolekBodyRow(r, i, meta)),
    [],
    ...nplSummaryRows(npl),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Kolek')
  XLSX.writeFile(book, filename ?? kolekFilename(meta, 'xlsx'))
}

export async function exportLaporanAngsuranKolekPdf(
  rows: KolekListItem[],
  meta: LaporanAngsuranExportMeta,
  npl: KolekNplSummary | null | undefined,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const list = rows ?? []
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Laporan Angsuran — Kolek', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  for (const line of angsuranFilterLines(meta)) {
    doc.text(line, 40, y)
    y += 12
  }
  doc.text(modeLabel(meta.mode, meta.asOf, meta.tanggalSistem), 40, y)
  y += 14
  doc.text(
    `${list.length} kontrak · Diekspor: ${new Date().toLocaleString('id-ID')}`,
    40,
    y,
  )
  y += 12
  doc.setTextColor(0)

  const headers = kolekHeaders(meta)
  autoTable(doc, {
    startY: y + 6,
    head: [headers],
    body: list.map((r, i) => kolekPdfRow(r, i, meta)),
    styles: { fontSize: 7, cellPadding: 2.5, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      0: { halign: 'center', cellWidth: 28 },
      4: { halign: 'center' },
      5: { halign: 'center' },
      6: { halign: 'right' },
      7: { halign: 'right' },
      8: { halign: 'right' },
      9: { halign: 'right' },
      10: { halign: 'right' },
      11: { halign: 'right' },
    },
  })

  const afterListY =
    (doc as jsPDF & { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? y + 20

  doc.setFontSize(11)
  doc.setTextColor(0)
  doc.text('Ringkasan NPL (group by KOL CIF)', 40, afterListY + 24)

  autoTable(doc, {
    startY: afterListY + 32,
    head: [['KOL CIF', 'Jumlah kontrak (baki > 0)', 'Baki Debet']],
    body: nplPdfBody(npl),
    styles: { fontSize: 8, cellPadding: 3 },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    columnStyles: {
      1: { halign: 'right' },
      2: { halign: 'right' },
    },
  })

  doc.save(filename ?? kolekFilename(meta, 'pdf'))
}
