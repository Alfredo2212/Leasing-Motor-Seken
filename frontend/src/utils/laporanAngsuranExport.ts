import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type {
  JtoAsOfMode,
  JtoListItem,
  KolekListItem,
  KolekNplSummary,
} from '../api/collection'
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
}

/* ─── JTO ─── */

const JTO_HEADERS = [
  'No.',
  'No. Rekening',
  'No. Kontrak',
  'Nama Debitur',
  'No. Angs.',
  'Tgl JTO',
  'Hari Tunggak',
  'Tgk Pokok',
  'Tgk Bunga',
  'Denda',
  'Total Tgk',
  'KOL',
  'KOL CIF',
] as const

function jtoBodyRow(r: JtoListItem, index: number): (string | number)[] {
  return [
    index + 1,
    r.nomorRekeningKredit ?? '',
    r.nomorKontrak ?? '',
    r.debtorNama ?? '',
    r.noAngsuran ?? '',
    excelDate(r.tglJatuhTempo),
    r.hariTunggak ?? 0,
    formatRpPlain(r.sisaPokok),
    formatRpPlain(r.sisaBunga),
    formatRpPlain(r.denda),
    formatRpPlain(r.sisaPokok + r.sisaBunga + r.denda),
    r.kolSaatIni ?? '',
    r.kolCif ?? '',
  ]
}

function jtoPdfRow(r: JtoListItem, index: number): string[] {
  return [
    String(index + 1),
    r.nomorRekeningKredit ?? '—',
    r.nomorKontrak ?? '—',
    r.debtorNama ?? '—',
    String(r.noAngsuran ?? '—'),
    formatDate(r.tglJatuhTempo),
    String(r.hariTunggak ?? 0),
    formatRp(r.sisaPokok),
    formatRp(r.sisaBunga),
    formatRp(r.denda),
    formatRp(r.sisaPokok + r.sisaBunga + r.denda),
    r.kolSaatIni == null ? '—' : String(r.kolSaatIni),
    r.kolCif == null ? '—' : String(r.kolCif),
  ]
}

function jtoFilename(meta: LaporanAngsuranExportMeta, ext: 'xlsx' | 'pdf'): string {
  return `laporan-angsuran-jto-${safeFilenamePart(meta.asOf, 'export')}.${ext}`
}

export async function exportLaporanAngsuranJtoExcel(
  rows: JtoListItem[],
  meta: LaporanAngsuranExportMeta,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const list = rows ?? []
  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Angsuran — JTO'],
    [modeLabel(meta.mode, meta.asOf, meta.tanggalSistem)],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [`Jumlah baris: ${list.length}`],
    [],
    [...JTO_HEADERS],
    ...list.map((r, i) => jtoBodyRow(r, i)),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'JTO')
  XLSX.writeFile(book, filename ?? jtoFilename(meta, 'xlsx'))
}

export async function exportLaporanAngsuranJtoPdf(
  rows: JtoListItem[],
  meta: LaporanAngsuranExportMeta,
  filename?: string,
) {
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
    head: [[...JTO_HEADERS]],
    body: list.map((r, i) => jtoPdfRow(r, i)),
    styles: { fontSize: 7, cellPadding: 2.5, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      0: { halign: 'center', cellWidth: 28 },
      4: { halign: 'right' },
      6: { halign: 'right' },
      7: { halign: 'right' },
      8: { halign: 'right' },
      9: { halign: 'right' },
      10: { halign: 'right' },
      11: { halign: 'center' },
      12: { halign: 'center' },
    },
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

const KOLEK_HEADERS = [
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
] as const

function kolekBodyRow(r: KolekListItem, index: number): (string | number)[] {
  return [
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
}

function kolekPdfRow(r: KolekListItem, index: number): string[] {
  return [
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
  return `laporan-angsuran-kolek-${safeFilenamePart(meta.asOf, 'export')}.${ext}`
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
    [modeLabel(meta.mode, meta.asOf, meta.tanggalSistem)],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [`Jumlah kontrak (filter): ${list.length}`],
    [],
    [...KOLEK_HEADERS],
    ...list.map((r, i) => kolekBodyRow(r, i)),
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
  doc.text(modeLabel(meta.mode, meta.asOf, meta.tanggalSistem), 40, y)
  y += 14
  doc.text(
    `${list.length} kontrak · Diekspor: ${new Date().toLocaleString('id-ID')}`,
    40,
    y,
  )
  y += 12
  doc.setTextColor(0)

  autoTable(doc, {
    startY: y + 6,
    head: [[...KOLEK_HEADERS]],
    body: list.map((r, i) => kolekPdfRow(r, i)),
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
