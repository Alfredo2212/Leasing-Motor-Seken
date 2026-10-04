import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type {
  LaporanLabaRugiLayer1,
  LaporanLabaRugiLayer2,
  LaporanLabaRugiRow,
  LaporanLabaRugiTreeNode,
} from '../api/laporanLabaRugi'

export type LabaRugiExportFilters = {
  periode: string
  pembanding: string | null
  periodeLabel: string
  pembandingLabel: string | null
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

function formatDate(iso: string | null | undefined): string {
  if (!iso) return '—'
  const datePart = iso.includes('T') ? iso.slice(0, 10) : iso
  const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(datePart)
  if (m) return `${m[3]}/${m[2]}/${m[1]}`
  return iso
}

function safeFilenamePart(value: string | null | undefined, fallback: string): string {
  const cleaned = (value ?? '').replace(/[^\w.-]+/g, '_').replace(/^_+|_+$/g, '')
  return cleaned.slice(0, 64) || fallback
}

function layer1Filename(tanggalSistem: string, periode: string, ext: 'xlsx' | 'pdf'): string {
  const tgl = safeFilenamePart(tanggalSistem, 'export')
  const per = safeFilenamePart(periode, 'periode')
  return `laporan-laba-rugi-${per}-${tgl}.${ext}`
}

function pctOf(selisih: number, pembanding: number): number | null {
  if (pembanding === 0) return selisih === 0 ? 0 : null
  return (selisih / pembanding) * 100
}

function formatPct(pct: number | null): string {
  if (pct == null || Number.isNaN(pct)) return '—'
  return `${pct.toLocaleString('id-ID', { maximumFractionDigits: 2 })}%`
}

type FlatRow = {
  kode: string
  uraian: string
  saldo: number
  saldoPembanding: number | null
  kind: 'row' | 'footer' | 'section' | 'summary'
}

function buildFlatRows(data: LaporanLabaRugiLayer1): FlatRow[] {
  const out: FlatRow[] = []

  const pushSection = (
    title: string,
    rows: LaporanLabaRugiRow[],
    footerLabel: string,
    footerSaldo: number,
    footerSaldoPembanding: number | null,
  ) => {
    out.push({ kode: '', uraian: title, saldo: 0, saldoPembanding: null, kind: 'section' })
    for (const r of rows) {
      out.push({
        kode: r.kode,
        uraian: r.nama,
        saldo: r.saldo,
        saldoPembanding: r.saldoPembanding,
        kind: 'row',
      })
    }
    out.push({
      kode: '',
      uraian: footerLabel,
      saldo: footerSaldo,
      saldoPembanding: footerSaldoPembanding,
      kind: 'footer',
    })
  }

  pushSection(
    'PENDAPATAN',
    data.pendapatanRows,
    'TOTAL PENDAPATAN',
    data.totalPendapatan,
    data.totalPendapatanPembanding,
  )
  pushSection(
    'BEBAN',
    data.bebanRows,
    'TOTAL BEBAN',
    data.totalBeban,
    data.totalBebanPembanding,
  )

  out.push({
    kode: '',
    uraian: 'LABA RUGI TAHUN BERJALAN',
    saldo: data.labaRugiTahunBerjalan,
    saldoPembanding: data.labaRugiTahunBerjalanPembanding,
    kind: 'summary',
  })

  return out
}

function amountCells(
  saldo: number,
  saldoPembanding: number | null,
  filters: LabaRugiExportFilters,
  asPlain: boolean,
): (string | number)[] {
  const showPembanding = Boolean(filters.pembanding)
  const periodeVal = asPlain ? formatRpPlain(saldo) : formatRpParen(saldo)
  if (!showPembanding) return [periodeVal]

  const pembandingVal = asPlain
    ? formatRpPlain(saldoPembanding)
    : formatRpParen(saldoPembanding)
  const selisih = saldoPembanding == null ? null : saldo - saldoPembanding
  const pct =
    selisih == null || saldoPembanding == null ? null : pctOf(selisih, saldoPembanding)
  return [
    periodeVal,
    pembandingVal,
    asPlain ? formatRpPlain(selisih) : formatRpParen(selisih),
    asPlain ? (pct == null ? '' : pct) : formatPct(pct),
  ]
}

function headers(filters: LabaRugiExportFilters): string[] {
  const base = ['Kode', 'Uraian', filters.periodeLabel]
  if (!filters.pembanding || !filters.pembandingLabel) return base
  return [...base, filters.pembandingLabel, 'Selisih', '%']
}

export function exportLaporanLabaRugiLayer1Excel(
  data: LaporanLabaRugiLayer1,
  filters: LabaRugiExportFilters,
  filename?: string,
) {
  const head = headers(filters)
  const flat = buildFlatRows(data)
  const body = flat.map((r) => {
    if (r.kind === 'section') {
      return [r.uraian, ...Array(head.length - 1).fill('')]
    }
    return [r.kode, r.uraian, ...amountCells(r.saldo, r.saldoPembanding, filters, true)]
  })

  const sheet = XLSX.utils.aoa_to_sheet([
    ['Laporan Laba Rugi'],
    [`Tanggal sistem: ${formatDate(data.tanggalSistem)}`],
    [`Periode: ${filters.periodeLabel}`],
    ...(filters.pembandingLabel
      ? [[`Pembanding: ${filters.pembandingLabel}`]]
      : []),
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [],
    head,
    ...body,
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Laba Rugi')
  XLSX.writeFile(book, filename ?? layer1Filename(data.tanggalSistem, filters.periode, 'xlsx'))
}

export function exportLaporanLabaRugiLayer1Pdf(
  data: LaporanLabaRugiLayer1,
  filters: LabaRugiExportFilters,
  filename?: string,
) {
  const head = headers(filters)
  const flat = buildFlatRows(data)
  const body = flat.map((r) => {
    if (r.kind === 'section') {
      return [r.uraian, ...Array(head.length - 1).fill('')]
    }
    return [
      r.kode,
      r.uraian,
      ...amountCells(r.saldo, r.saldoPembanding, filters, false).map(String),
    ]
  })

  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  doc.setFontSize(14)
  doc.text('Laporan Laba Rugi', 40, 36)
  doc.setFontSize(9)
  doc.setTextColor(100)
  const meta = [
    `Tanggal sistem ${formatDate(data.tanggalSistem)} · Periode ${filters.periodeLabel}` +
      (filters.pembandingLabel ? ` · Pembanding ${filters.pembandingLabel}` : ''),
    `Diekspor: ${new Date().toLocaleString('id-ID')}`,
  ]
  let y = 52
  for (const line of meta) {
    doc.text(line, 40, y)
    y += 12
  }
  doc.setTextColor(0)

  autoTable(doc, {
    startY: y + 6,
    head: [head],
    body,
    styles: { fontSize: 8, cellPadding: 3, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      0: { cellWidth: 70 },
      2: { halign: 'right' },
      3: { halign: 'right' },
      4: { halign: 'right' },
      5: { halign: 'right' },
    },
    didParseCell: (hook) => {
      if (hook.section !== 'body') return
      const row = flat[hook.row.index]
      if (!row) return
      if (row.kind === 'section') {
        hook.cell.styles.fontStyle = 'bold'
        const isBeban = row.uraian === 'BEBAN'
        hook.cell.styles.fillColor = isBeban ? [198, 40, 40] : [25, 103, 210]
        hook.cell.styles.textColor = 255
      } else if (row.kind === 'footer') {
        hook.cell.styles.fontStyle = 'bold'
        hook.cell.styles.fillColor = [245, 248, 252]
      } else if (row.kind === 'summary') {
        hook.cell.styles.fontStyle = 'bold'
        hook.cell.styles.fillColor = [232, 240, 254]
      }
    },
  })

  doc.save(filename ?? layer1Filename(data.tanggalSistem, filters.periode, 'pdf'))
}

/* ─── Layer 2 (detail seksi) ─── */

const SECTION_TITLE: Record<string, string> = {
  pendapatan: 'PENDAPATAN',
  beban: 'BEBAN',
}

type Layer2FlatRow = {
  level: number
  kode: string
  uraian: string
  saldo: number
  saldoPembanding: number | null
  kind: 'node' | 'footer'
}

function indentUraian(name: string, depth: number): string {
  return `${'  '.repeat(Math.max(0, depth))}${name}`
}

function flattenLayer2Tree(nodes: LaporanLabaRugiTreeNode[], depth = 0): Layer2FlatRow[] {
  const out: Layer2FlatRow[] = []
  for (const n of nodes) {
    out.push({
      level: n.level,
      kode: n.kode,
      uraian: indentUraian(n.nama, depth),
      saldo: n.saldo,
      saldoPembanding: n.saldoPembanding,
      kind: 'node',
    })
    if (n.children?.length) {
      out.push(...flattenLayer2Tree(n.children, depth + 1))
    }
  }
  return out
}

function buildLayer2FlatRows(data: LaporanLabaRugiLayer2): Layer2FlatRow[] {
  const out = flattenLayer2Tree(data.tree)
  const sectionTitle = SECTION_TITLE[data.section] ?? data.section.toUpperCase()
  out.push({
    level: 0,
    kode: '',
    uraian: `TOTAL ${sectionTitle}`,
    saldo: data.totalSaldo,
    saldoPembanding: data.totalSaldoPembanding,
    kind: 'footer',
  })
  return out
}

function layer2Filename(
  data: LaporanLabaRugiLayer2,
  periode: string,
  ext: 'xlsx' | 'pdf',
): string {
  const tgl = safeFilenamePart(data.tanggalSistem, 'export')
  const per = safeFilenamePart(periode, 'periode')
  const sec = safeFilenamePart(data.section, 'seksi')
  return `laporan-laba-rugi-${sec}-${per}-${tgl}.${ext}`
}

function layer2Headers(filters: LabaRugiExportFilters): string[] {
  const base = ['Level', 'Kode', 'Uraian', filters.periodeLabel]
  if (!filters.pembanding || !filters.pembandingLabel) return base
  return [...base, filters.pembandingLabel, 'Selisih', '%']
}

export function exportLaporanLabaRugiLayer2Excel(
  data: LaporanLabaRugiLayer2,
  filters: LabaRugiExportFilters,
  filename?: string,
) {
  const head = layer2Headers(filters)
  const flat = buildLayer2FlatRows(data)
  const sectionTitle = SECTION_TITLE[data.section] ?? data.section.toUpperCase()
  const body = flat.map((r) => {
    const levelCell = r.kind === 'node' ? r.level : ''
    return [
      levelCell,
      r.kode,
      r.uraian,
      ...amountCells(r.saldo, r.saldoPembanding, filters, true),
    ]
  })

  const sheet = XLSX.utils.aoa_to_sheet([
    [`Laporan Laba Rugi — ${sectionTitle}`],
    [`Root: ${data.rootKode} ${data.rootNama}`],
    [`Tanggal sistem: ${formatDate(data.tanggalSistem)}`],
    [`Periode: ${filters.periodeLabel}`],
    ...(filters.pembandingLabel ? [[`Pembanding: ${filters.pembandingLabel}`]] : []),
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [],
    head,
    ...body,
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, sectionTitle.slice(0, 31))
  XLSX.writeFile(
    book,
    filename ?? layer2Filename(data, filters.periode, 'xlsx'),
  )
}

export function exportLaporanLabaRugiLayer2Pdf(
  data: LaporanLabaRugiLayer2,
  filters: LabaRugiExportFilters,
  filename?: string,
) {
  const head = layer2Headers(filters)
  const flat = buildLayer2FlatRows(data)
  const sectionTitle = SECTION_TITLE[data.section] ?? data.section.toUpperCase()
  const body = flat.map((r) => {
    const levelCell = r.kind === 'node' ? String(r.level) : ''
    return [
      levelCell,
      r.kode,
      r.uraian,
      ...amountCells(r.saldo, r.saldoPembanding, filters, false).map(String),
    ]
  })

  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  doc.setFontSize(14)
  doc.text(`Laporan Laba Rugi — ${sectionTitle}`, 40, 36)
  doc.setFontSize(9)
  doc.setTextColor(100)
  const metaLines = [
    `Root ${data.rootKode} ${data.rootNama} · Tanggal sistem ${formatDate(data.tanggalSistem)} · Periode ${filters.periodeLabel}` +
      (filters.pembandingLabel ? ` · Pembanding ${filters.pembandingLabel}` : ''),
    `Diekspor: ${new Date().toLocaleString('id-ID')}`,
  ]
  let y = 52
  for (const line of metaLines) {
    doc.text(line, y)
    y += 12
  }
  doc.setTextColor(0)

  const headFill: [number, number, number] =
    data.section === 'beban' ? [198, 40, 40] : [25, 103, 210]

  autoTable(doc, {
    startY: y + 6,
    head: [head],
    body,
    styles: { fontSize: 8, cellPadding: 3, overflow: 'linebreak' },
    headStyles: { fillColor: headFill, textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      0: { cellWidth: 40, halign: 'center' },
      1: { cellWidth: 70 },
      3: { halign: 'right' },
      4: { halign: 'right' },
      5: { halign: 'right' },
      6: { halign: 'right' },
    },
    didParseCell: (hook) => {
      if (hook.section !== 'body') return
      const row = flat[hook.row.index]
      if (!row) return
      if (row.kind === 'footer') {
        hook.cell.styles.fontStyle = 'bold'
        hook.cell.styles.fillColor = [245, 248, 252]
      } else if (row.kind === 'node' && row.level === 2) {
        hook.cell.styles.fontStyle = 'bold'
      }
    },
  })

  doc.save(filename ?? layer2Filename(data, filters.periode, 'pdf'))
}
