import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type {
  LaporanNeracaLayer1,
  LaporanNeracaLayer2,
  LaporanNeracaRow,
  LaporanNeracaTreeNode,
} from '../api/laporanNeraca'

export type NeracaExportFilters = {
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

function consoleFilename(tanggalSistem: string, periode: string, ext: 'xlsx' | 'pdf'): string {
  const tgl = safeFilenamePart(tanggalSistem, 'export')
  const per = safeFilenamePart(periode, 'periode')
  return `laporan-neraca-${per}-${tgl}.${ext}`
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
  kind: 'row' | 'synthetic' | 'footer' | 'section'
}

function buildFlatRows(data: LaporanNeracaLayer1): FlatRow[] {
  const out: FlatRow[] = []

  const pushSection = (
    title: string,
    rows: LaporanNeracaRow[],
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

  pushSection('ASET', data.asetRows, 'TOTAL ASET', data.totalAset, data.totalAsetPembanding)
  pushSection(
    'KEWAJIBAN',
    data.kewajibanRows,
    'TOTAL KEWAJIBAN',
    data.totalKewajiban,
    data.totalKewajibanPembanding,
  )

  out.push({ kode: '', uraian: 'EKUITAS', saldo: 0, saldoPembanding: null, kind: 'section' })
  for (const r of data.modalRows) {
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
    uraian: 'Laba Tahun Berjalan',
    saldo: data.labaTahunBerjalan,
    saldoPembanding: data.labaTahunBerjalanPembanding,
    kind: 'synthetic',
  })
  out.push({
    kode: '',
    uraian: 'Total Ekuitas',
    saldo: data.totalModal,
    saldoPembanding: data.totalModalPembanding,
    kind: 'footer',
  })
  out.push({
    kode: '',
    uraian: 'TOTAL KEWAJIBAN DAN EKUITAS',
    saldo: data.totalKewajibanDanModal,
    saldoPembanding: data.totalKewajibanDanModalPembanding,
    kind: 'footer',
  })

  return out
}

function amountCells(
  saldo: number,
  saldoPembanding: number | null,
  filters: NeracaExportFilters,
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

function headers(filters: NeracaExportFilters): string[] {
  const base = ['Kode', 'Uraian', filters.periodeLabel]
  if (!filters.pembanding || !filters.pembandingLabel) return base
  return [...base, filters.pembandingLabel, 'Selisih', '%']
}

export function exportLaporanNeracaLayer1Excel(
  data: LaporanNeracaLayer1,
  filters: NeracaExportFilters,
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
    ['Laporan Neraca'],
    [`Tanggal sistem: ${formatDate(data.tanggalSistem)}`],
    [`Periode: ${filters.periodeLabel}`],
    ...(filters.pembandingLabel
      ? [[`Pembanding: ${filters.pembandingLabel}`]]
      : []),
    [
      data.balanced
        ? 'Status: Neraca seimbang (A = K + M + laba)'
        : `Status: Neraca belum seimbang · Selisih ${formatRpParen(data.selisihNeraca)}`,
    ],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [],
    head,
    ...body,
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Neraca')
  XLSX.writeFile(book, filename ?? consoleFilename(data.tanggalSistem, filters.periode, 'xlsx'))
}

export function exportLaporanNeracaLayer1Pdf(
  data: LaporanNeracaLayer1,
  filters: NeracaExportFilters,
  filename?: string,
) {
  const head = headers(filters)
  const flat = buildFlatRows(data)
  const body = flat.map((r) => {
    if (r.kind === 'section') {
      return [r.uraian, ...Array(head.length - 1).fill('')]
    }
    return [r.kode, r.uraian, ...amountCells(r.saldo, r.saldoPembanding, filters, false).map(String)]
  })

  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  doc.setFontSize(14)
  doc.text('Laporan Neraca', 40, 36)
  doc.setFontSize(9)
  doc.setTextColor(100)
  const meta = [
    `Tanggal sistem ${formatDate(data.tanggalSistem)} · Periode ${filters.periodeLabel}` +
      (filters.pembandingLabel ? ` · Pembanding ${filters.pembandingLabel}` : ''),
    data.balanced
      ? 'Neraca seimbang (A = K + M + laba)'
      : `Neraca belum seimbang · Selisih ${formatRpParen(data.selisihNeraca)}`,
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
        hook.cell.styles.fillColor = [30, 64, 110]
        hook.cell.styles.textColor = 255
      } else if (row.kind === 'footer') {
        hook.cell.styles.fontStyle = 'bold'
        hook.cell.styles.fillColor = [245, 248, 252]
      } else if (row.kind === 'synthetic') {
        hook.cell.styles.fontStyle = 'italic'
      }
    },
  })

  doc.save(filename ?? consoleFilename(data.tanggalSistem, filters.periode, 'pdf'))
}

/* ─── Layer 2 (detail seksi) ─── */

const SECTION_TITLE: Record<string, string> = {
  aset: 'ASET',
  kewajiban: 'KEWAJIBAN',
  modal: 'EKUITAS',
}

type Layer2FlatRow = {
  level: number
  kode: string
  uraian: string
  saldo: number
  saldoPembanding: number | null
  kind: 'node' | 'synthetic' | 'footer'
}

function indentUraian(name: string, depth: number): string {
  return `${'  '.repeat(Math.max(0, depth))}${name}`
}

function flattenLayer2Tree(nodes: LaporanNeracaTreeNode[], depth = 0): Layer2FlatRow[] {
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

function buildLayer2FlatRows(data: LaporanNeracaLayer2): Layer2FlatRow[] {
  const out = flattenLayer2Tree(data.tree)
  const isModal = data.section === 'modal'
  if (isModal && data.labaTahunBerjalan != null) {
    out.push({
      level: 0,
      kode: '',
      uraian: 'Laba Tahun Berjalan',
      saldo: data.labaTahunBerjalan,
      saldoPembanding: data.labaTahunBerjalanPembanding,
      kind: 'synthetic',
    })
  }
  const sectionTitle = SECTION_TITLE[data.section] ?? data.section.toUpperCase()
  const totalSaldo =
    isModal && data.labaTahunBerjalan != null
      ? data.totalSaldo + data.labaTahunBerjalan
      : data.totalSaldo
  const totalSaldoPembanding =
    data.totalSaldoPembanding == null
      ? null
      : isModal && data.labaTahunBerjalanPembanding != null
        ? data.totalSaldoPembanding + data.labaTahunBerjalanPembanding
        : data.totalSaldoPembanding
  out.push({
    level: 0,
    kode: '',
    uraian: `TOTAL ${sectionTitle}`,
    saldo: totalSaldo,
    saldoPembanding: totalSaldoPembanding,
    kind: 'footer',
  })
  return out
}

function layer2Filename(
  data: LaporanNeracaLayer2,
  periode: string,
  ext: 'xlsx' | 'pdf',
): string {
  const tgl = safeFilenamePart(data.tanggalSistem, 'export')
  const per = safeFilenamePart(periode, 'periode')
  const sec = safeFilenamePart(data.section, 'seksi')
  return `laporan-neraca-${sec}-${per}-${tgl}.${ext}`
}

function layer2Headers(filters: NeracaExportFilters): string[] {
  const base = ['Level', 'Kode', 'Uraian', filters.periodeLabel]
  if (!filters.pembanding || !filters.pembandingLabel) return base
  return [...base, filters.pembandingLabel, 'Selisih', '%']
}

export function exportLaporanNeracaLayer2Excel(
  data: LaporanNeracaLayer2,
  filters: NeracaExportFilters,
  filename?: string,
) {
  const head = layer2Headers(filters)
  const flat = buildLayer2FlatRows(data)
  const sectionTitle = SECTION_TITLE[data.section] ?? data.section.toUpperCase()
  const body = flat.map((r) => {
    const levelCell = r.kind === 'node' ? r.level : ''
    return [levelCell, r.kode, r.uraian, ...amountCells(r.saldo, r.saldoPembanding, filters, true)]
  })

  const sheet = XLSX.utils.aoa_to_sheet([
    [`Laporan Neraca — ${sectionTitle}`],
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

export function exportLaporanNeracaLayer2Pdf(
  data: LaporanNeracaLayer2,
  filters: NeracaExportFilters,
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
  doc.text(`Laporan Neraca — ${sectionTitle}`, 40, 36)
  doc.setFontSize(9)
  doc.setTextColor(100)
  const meta = [
    `Root ${data.rootKode} ${data.rootNama} · Tanggal sistem ${formatDate(data.tanggalSistem)} · Periode ${filters.periodeLabel}` +
      (filters.pembandingLabel ? ` · Pembanding ${filters.pembandingLabel}` : ''),
    `Diekspor: ${new Date().toLocaleString('id-ID')}`,
  ]
  let y = 52
  for (const line of meta) {
    doc.text(line, 40, y)
    y += 12
  }
  doc.setTextColor(0)

  const headFill: [number, number, number] =
    data.section === 'aset'
      ? [25, 103, 210]
      : data.section === 'kewajiban'
        ? [198, 40, 40]
        : [46, 125, 50]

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
      } else if (row.kind === 'synthetic') {
        hook.cell.styles.fontStyle = 'italic'
      } else if (row.kind === 'node' && row.level === 2) {
        hook.cell.styles.fontStyle = 'bold'
      }
    },
  })

  doc.save(filename ?? layer2Filename(data, filters.periode, 'pdf'))
}
