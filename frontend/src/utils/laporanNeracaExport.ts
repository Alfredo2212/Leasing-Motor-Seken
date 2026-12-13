import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import {
  SISA_RAK_KONSOLIDASI_LABEL,
  sisaRakTerlihat,
  type LaporanNeracaLayer1,
  type LaporanNeracaLayer2,
  type LaporanNeracaRow,
  type LaporanNeracaTreeNode,
} from '../api/laporanNeraca'
import type { LetterheadAssets } from './companyLetterhead'
import {
  drawPdfLetterhead,
  excelLetterheadPreamble,
  loadLetterheadAssets,
} from './companyLetterhead'

export type NeracaExportFilters = {
  cabang: string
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

function consoleFilename(
  tanggalSistem: string,
  periode: string,
  cabang: string,
  ext: 'xlsx' | 'pdf',
): string {
  const tgl = safeFilenamePart(tanggalSistem, 'export')
  const per = safeFilenamePart(periode, 'periode')
  const cab = safeFilenamePart(cabang, 'cabang')
  return `laporan-neraca-${per}-${cab}-${tgl}.${ext}`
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
    sisaSaldo: number | null = null,
    sisaPembanding: number | null = null,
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
    if (sisaRakTerlihat(sisaSaldo, sisaPembanding)) {
      out.push({
        kode: '',
        uraian: SISA_RAK_KONSOLIDASI_LABEL,
        saldo: sisaSaldo ?? 0,
        saldoPembanding: sisaPembanding ?? null,
        kind: 'synthetic',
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
    'ASET',
    data.asetRows,
    'TOTAL ASET',
    data.totalAset,
    data.totalAsetPembanding,
    data.sisaRakAktiva,
    data.sisaRakAktivaPembanding,
  )
  pushSection(
    'KEWAJIBAN',
    data.kewajibanRows,
    'TOTAL KEWAJIBAN',
    data.totalKewajiban,
    data.totalKewajibanPembanding,
    data.sisaRakPassiva,
    data.sisaRakPassivaPembanding,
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

export async function exportLaporanNeracaLayer1Excel(
  data: LaporanNeracaLayer1,
  filters: NeracaExportFilters,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const head = headers(filters)
  const flat = buildFlatRows(data)
  const body = flat.map((r) => {
    if (r.kind === 'section') {
      return [r.uraian, ...Array(head.length - 1).fill('')]
    }
    return [r.kode, r.uraian, ...amountCells(r.saldo, r.saldoPembanding, filters, true)]
  })

  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Neraca'],
    [`Cabang: ${filters.cabang}`],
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
  XLSX.writeFile(
    book,
    filename ?? consoleFilename(data.tanggalSistem, filters.periode, filters.cabang, 'xlsx'),
  )
}

export async function exportLaporanNeracaLayer1Pdf(
  data: LaporanNeracaLayer1,
  filters: NeracaExportFilters,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const head = headers(filters)
  const flat = buildFlatRows(data)
  const body = flat.map((r) => {
    if (r.kind === 'section') {
      return [r.uraian, ...Array(head.length - 1).fill('')]
    }
    return [r.kode, r.uraian, ...amountCells(r.saldo, r.saldoPembanding, filters, false).map(String)]
  })

  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Laporan Neraca', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  const meta = [
    `Cabang: ${filters.cabang}`,
    `Tanggal sistem ${formatDate(data.tanggalSistem)} · Periode ${filters.periodeLabel}` +
      (filters.pembandingLabel ? ` · Pembanding ${filters.pembandingLabel}` : ''),
    data.balanced
      ? 'Neraca seimbang (A = K + M + laba)'
      : `Neraca belum seimbang · Selisih ${formatRpParen(data.selisihNeraca)}`,
    `Diekspor: ${new Date().toLocaleString('id-ID')}`,
  ]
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

  doc.save(
    filename ?? consoleFilename(data.tanggalSistem, filters.periode, filters.cabang, 'pdf'),
  )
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
  if (sisaRakTerlihat(data.sisaRak, data.sisaRakPembanding)) {
    out.push({
      level: 0,
      kode: '',
      uraian: SISA_RAK_KONSOLIDASI_LABEL,
      saldo: data.sisaRak ?? 0,
      saldoPembanding: data.sisaRakPembanding,
      kind: 'synthetic',
    })
  }
  const sectionTitle = SECTION_TITLE[data.section] ?? data.section.toUpperCase()
  const labaSaldo = isModal && data.labaTahunBerjalan != null ? data.labaTahunBerjalan : 0
  const labaPembanding =
    isModal && data.labaTahunBerjalanPembanding != null ? data.labaTahunBerjalanPembanding : 0
  const totalSaldo = data.totalSaldo + labaSaldo + (data.sisaRak ?? 0)
  const totalSaldoPembanding =
    data.totalSaldoPembanding == null
      ? null
      : data.totalSaldoPembanding + labaPembanding + (data.sisaRakPembanding ?? 0)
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
  cabang: string,
  ext: 'xlsx' | 'pdf',
): string {
  const tgl = safeFilenamePart(data.tanggalSistem, 'export')
  const per = safeFilenamePart(periode, 'periode')
  const sec = safeFilenamePart(data.section, 'seksi')
  const cab = safeFilenamePart(cabang, 'cabang')
  return `laporan-neraca-${sec}-${per}-${cab}-${tgl}.${ext}`
}

function layer2Headers(filters: NeracaExportFilters): string[] {
  const base = ['Level', 'Kode', 'Uraian', filters.periodeLabel]
  if (!filters.pembanding || !filters.pembandingLabel) return base
  return [...base, filters.pembandingLabel, 'Selisih', '%']
}

export async function exportLaporanNeracaLayer2Excel(
  data: LaporanNeracaLayer2,
  filters: NeracaExportFilters,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const head = layer2Headers(filters)
  const flat = buildLayer2FlatRows(data)
  const sectionTitle = SECTION_TITLE[data.section] ?? data.section.toUpperCase()
  const body = flat.map((r) => {
    const levelCell = r.kind === 'node' ? r.level : ''
    return [levelCell, r.kode, r.uraian, ...amountCells(r.saldo, r.saldoPembanding, filters, true)]
  })

  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    [`Laporan Neraca — ${sectionTitle}`],
    [`Root: ${data.rootKode} ${data.rootNama}`],
    [`Cabang: ${filters.cabang}`],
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
    filename ?? layer2Filename(data, filters.periode, filters.cabang, 'xlsx'),
  )
}

export async function exportLaporanNeracaLayer2Pdf(
  data: LaporanNeracaLayer2,
  filters: NeracaExportFilters,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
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
  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text(`Laporan Neraca — ${sectionTitle}`, 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  const meta = [
  `Cabang: ${filters.cabang}`,
    `Root ${data.rootKode} ${data.rootNama} · Tanggal sistem ${formatDate(data.tanggalSistem)} · Periode ${filters.periodeLabel}` +
      (filters.pembandingLabel ? ` · Pembanding ${filters.pembandingLabel}` : ''),
    `Diekspor: ${new Date().toLocaleString('id-ID')}`,
  ]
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

  doc.save(filename ?? layer2Filename(data, filters.periode, filters.cabang, 'pdf'))
}

/* ─── Console (Layer1 totals + Layer2 full trees) ─── */

export type NeracaConsoleLayer2Payloads = {
  aset: LaporanNeracaLayer2
  kewajiban: LaporanNeracaLayer2
  modal: LaporanNeracaLayer2
}

type ConsoleFlatRow = {
  kode: string
  uraian: string
  saldo: number
  saldoPembanding: number | null
  kind: 'section' | 'node' | 'synthetic' | 'footer'
  level: number
}

function pushConsoleSection(
  out: ConsoleFlatRow[],
  title: string,
  tree: LaporanNeracaTreeNode[],
  footerLabel: string,
  footerSaldo: number,
  footerSaldoPembanding: number | null,
  sisaSaldo: number | null = null,
  sisaPembanding: number | null = null,
) {
  out.push({
    kode: '',
    uraian: title,
    saldo: 0,
    saldoPembanding: null,
    kind: 'section',
    level: 0,
  })
  for (const n of flattenLayer2Tree(tree)) {
    out.push({
      kode: n.kode,
      uraian: n.uraian,
      saldo: n.saldo,
      saldoPembanding: n.saldoPembanding,
      kind: 'node',
      level: n.level,
    })
  }
  if (sisaRakTerlihat(sisaSaldo, sisaPembanding)) {
    out.push({
      kode: '',
      uraian: SISA_RAK_KONSOLIDASI_LABEL,
      saldo: sisaSaldo ?? 0,
      saldoPembanding: sisaPembanding ?? null,
      kind: 'synthetic',
      level: 0,
    })
  }
  out.push({
    kode: '',
    uraian: footerLabel,
    saldo: footerSaldo,
    saldoPembanding: footerSaldoPembanding,
    kind: 'footer',
    level: 0,
  })
}

/** Kolom kiri (tanpa pembanding): ASET tree + TOTAL ASET. */
function buildConsoleLeftRows(
  layer1: LaporanNeracaLayer1,
  layer2: NeracaConsoleLayer2Payloads,
): ConsoleFlatRow[] {
  const out: ConsoleFlatRow[] = []
  pushConsoleSection(
    out,
    'ASET',
    layer2.aset.tree,
    'TOTAL ASET',
    layer1.totalAset,
    layer1.totalAsetPembanding,
    layer1.sisaRakAktiva,
    layer1.sisaRakAktivaPembanding,
  )
  return out
}

/** Kolom kanan (tanpa pembanding): KEWAJIBAN + EKUITAS + laba + totals. */
function buildConsoleRightRows(
  layer1: LaporanNeracaLayer1,
  layer2: NeracaConsoleLayer2Payloads,
): ConsoleFlatRow[] {
  const out: ConsoleFlatRow[] = []
  pushConsoleSection(
    out,
    'KEWAJIBAN',
    layer2.kewajiban.tree,
    'TOTAL KEWAJIBAN',
    layer1.totalKewajiban,
    layer1.totalKewajibanPembanding,
    layer1.sisaRakPassiva,
    layer1.sisaRakPassivaPembanding,
  )

  out.push({
    kode: '',
    uraian: 'EKUITAS',
    saldo: 0,
    saldoPembanding: null,
    kind: 'section',
    level: 0,
  })
  for (const n of flattenLayer2Tree(layer2.modal.tree)) {
    out.push({
      kode: n.kode,
      uraian: n.uraian,
      saldo: n.saldo,
      saldoPembanding: n.saldoPembanding,
      kind: 'node',
      level: n.level,
    })
  }
  out.push({
    kode: '',
    uraian: 'Laba Tahun Berjalan',
    saldo: layer1.labaTahunBerjalan,
    saldoPembanding: layer1.labaTahunBerjalanPembanding,
    kind: 'synthetic',
    level: 0,
  })
  out.push({
    kode: '',
    uraian: 'Total Ekuitas',
    saldo: layer1.totalModal,
    saldoPembanding: layer1.totalModalPembanding,
    kind: 'footer',
    level: 0,
  })
  out.push({
    kode: '',
    uraian: 'TOTAL KEWAJIBAN DAN EKUITAS',
    saldo: layer1.totalKewajibanDanModal,
    saldoPembanding: layer1.totalKewajibanDanModalPembanding,
    kind: 'footer',
    level: 0,
  })
  return out
}

/** Layout vertikal (dengan pembanding): semua seksi full tree + kolom pembanding. */
function buildConsoleVerticalRows(
  layer1: LaporanNeracaLayer1,
  layer2: NeracaConsoleLayer2Payloads,
): ConsoleFlatRow[] {
  const out: ConsoleFlatRow[] = []
  pushConsoleSection(
    out,
    'ASET',
    layer2.aset.tree,
    'TOTAL ASET',
    layer1.totalAset,
    layer1.totalAsetPembanding,
    layer1.sisaRakAktiva,
    layer1.sisaRakAktivaPembanding,
  )
  pushConsoleSection(
    out,
    'KEWAJIBAN',
    layer2.kewajiban.tree,
    'TOTAL KEWAJIBAN',
    layer1.totalKewajiban,
    layer1.totalKewajibanPembanding,
    layer1.sisaRakPassiva,
    layer1.sisaRakPassivaPembanding,
  )

  out.push({
    kode: '',
    uraian: 'EKUITAS',
    saldo: 0,
    saldoPembanding: null,
    kind: 'section',
    level: 0,
  })
  for (const n of flattenLayer2Tree(layer2.modal.tree)) {
    out.push({
      kode: n.kode,
      uraian: n.uraian,
      saldo: n.saldo,
      saldoPembanding: n.saldoPembanding,
      kind: 'node',
      level: n.level,
    })
  }
  out.push({
    kode: '',
    uraian: 'Laba Tahun Berjalan',
    saldo: layer1.labaTahunBerjalan,
    saldoPembanding: layer1.labaTahunBerjalanPembanding,
    kind: 'synthetic',
    level: 0,
  })
  out.push({
    kode: '',
    uraian: 'Total Ekuitas',
    saldo: layer1.totalModal,
    saldoPembanding: layer1.totalModalPembanding,
    kind: 'footer',
    level: 0,
  })
  out.push({
    kode: '',
    uraian: 'TOTAL KEWAJIBAN DAN EKUITAS',
    saldo: layer1.totalKewajibanDanModal,
    saldoPembanding: layer1.totalKewajibanDanModalPembanding,
    kind: 'footer',
    level: 0,
  })
  return out
}

function consoleRowCells(
  row: ConsoleFlatRow,
  filters: NeracaExportFilters,
  asPlain: boolean,
  colCount: number,
): (string | number)[] {
  if (row.kind === 'section') {
    return [row.uraian, ...Array(Math.max(0, colCount - 1)).fill('')]
  }
  return [row.kode, row.uraian, ...amountCells(row.saldo, row.saldoPembanding, filters, asPlain)]
}

function consoleMetaLines(
  layer1: LaporanNeracaLayer1,
  filters: NeracaExportFilters,
): string[] {
  return [
    `Cabang: ${filters.cabang}`,
    `Tanggal sistem: ${formatDate(layer1.tanggalSistem)}`,
    `Periode: ${filters.periodeLabel}`,
    ...(filters.pembandingLabel ? [`Pembanding: ${filters.pembandingLabel}`] : []),
    layer1.balanced
      ? 'Status: Neraca seimbang (A = K + M + laba)'
      : `Status: Neraca belum seimbang · Selisih ${formatRpParen(layer1.selisihNeraca)}`,
    `Diekspor: ${new Date().toLocaleString('id-ID')}`,
  ]
}

function applyConsoleCellStyles(
  kind: ConsoleFlatRow['kind'],
  level: number,
  cell: { styles: Record<string, unknown> },
) {
  if (kind === 'section') {
    cell.styles.fontStyle = 'bold'
    cell.styles.fillColor = [30, 64, 110]
    cell.styles.textColor = 255
  } else if (kind === 'footer') {
    cell.styles.fontStyle = 'bold'
    cell.styles.fillColor = [245, 248, 252]
  } else if (kind === 'synthetic') {
    cell.styles.fontStyle = 'italic'
  } else if (kind === 'node' && level === 2) {
    cell.styles.fontStyle = 'bold'
  }
}

function exportConsoleExcelSideBySide(
  layer1: LaporanNeracaLayer1,
  layer2: NeracaConsoleLayer2Payloads,
  filters: NeracaExportFilters,
  letterhead: LetterheadAssets,
  filename?: string,
) {
  const left = buildConsoleLeftRows(layer1, layer2)
  const right = buildConsoleRightRows(layer1, layer2)
  const head = headers(filters)
  const colCount = head.length
  const blank = Array(colCount).fill('')
  const maxLen = Math.max(left.length, right.length)
  const body: (string | number)[][] = []
  for (let i = 0; i < maxLen; i++) {
    const L = left[i] ? consoleRowCells(left[i], filters, true, colCount) : blank
    const R = right[i] ? consoleRowCells(right[i], filters, true, colCount) : blank
    body.push([...L, '', ...R])
  }

  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Neraca'],
    ...consoleMetaLines(layer1, filters).map((line) => [line]),
    [],
    [...head, '', ...head],
    ...body,
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Neraca')
  XLSX.writeFile(
    book,
    filename ?? consoleFilename(layer1.tanggalSistem, filters.periode, filters.cabang, 'xlsx'),
  )
}

function exportConsoleExcelVertical(
  layer1: LaporanNeracaLayer1,
  layer2: NeracaConsoleLayer2Payloads,
  filters: NeracaExportFilters,
  letterhead: LetterheadAssets,
  filename?: string,
) {
  const head = headers(filters)
  const flat = buildConsoleVerticalRows(layer1, layer2)
  const body = flat.map((r) => consoleRowCells(r, filters, true, head.length))

  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Neraca'],
    ...consoleMetaLines(layer1, filters).map((line) => [line]),
    [],
    head,
    ...body,
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Neraca')
  XLSX.writeFile(
    book,
    filename ?? consoleFilename(layer1.tanggalSistem, filters.periode, filters.cabang, 'xlsx'),
  )
}

export async function exportLaporanNeracaConsoleExcel(
  layer1: LaporanNeracaLayer1,
  layer2: NeracaConsoleLayer2Payloads,
  filters: NeracaExportFilters,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  if (filters.pembanding) {
    exportConsoleExcelVertical(layer1, layer2, filters, letterhead, filename)
  } else {
    exportConsoleExcelSideBySide(layer1, layer2, filters, letterhead, filename)
  }
}

function exportConsolePdfSideBySide(
  layer1: LaporanNeracaLayer1,
  layer2: NeracaConsoleLayer2Payloads,
  filters: NeracaExportFilters,
  letterhead: LetterheadAssets,
  filename?: string,
) {
  const left = buildConsoleLeftRows(layer1, layer2)
  const right = buildConsoleRightRows(layer1, layer2)
  const head = headers(filters)
  const colCount = head.length
  const gutterCol = colCount
  const blank = Array(colCount).fill('')
  const maxLen = Math.max(left.length, right.length)
  // Satu tabel digabung (seperti Excel) agar page-break kiri/kanan tetap sejajar.
  const body: string[][] = []
  for (let i = 0; i < maxLen; i++) {
    const L = left[i]
      ? consoleRowCells(left[i], filters, false, colCount).map(String)
      : blank.map(String)
    const R = right[i]
      ? consoleRowCells(right[i], filters, false, colCount).map(String)
      : blank.map(String)
    body.push([...L, '', ...R])
  }

  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  const sideMargin = 36

  let y = drawPdfLetterhead(doc, letterhead, { marginX: sideMargin })
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Laporan Neraca', sideMargin, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  const meta = [
    `Cabang: ${filters.cabang}`,
    `Tanggal sistem ${formatDate(layer1.tanggalSistem)} · Periode ${filters.periodeLabel}`,
    layer1.balanced
      ? 'Neraca seimbang (A = K + M + laba)'
      : `Neraca belum seimbang · Selisih ${formatRpParen(layer1.selisihNeraca)}`,
    `Diekspor: ${new Date().toLocaleString('id-ID')}`,
  ]
  for (const line of meta) {
    doc.text(line, sideMargin, y)
    y += 12
  }
  doc.setTextColor(0)

  const amountColLeft = 2
  const amountColRight = gutterCol + 1 + 2

  autoTable(doc, {
    startY: y + 6,
    head: [[...head, '', ...head]],
    body,
    margin: { left: sideMargin, right: sideMargin },
    styles: { fontSize: 7, cellPadding: 2.5, overflow: 'linebreak' },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      0: { cellWidth: 52 },
      [amountColLeft]: { halign: 'right' },
      [gutterCol]: { cellWidth: 12 },
      [gutterCol + 1]: { cellWidth: 52 },
      [amountColRight]: { halign: 'right' },
    },
    didParseCell: (hook) => {
      const col = hook.column.index
      if (col === gutterCol) {
        hook.cell.styles.fillColor = [255, 255, 255]
        hook.cell.styles.textColor = [255, 255, 255]
        return
      }
      const isLeft = col < gutterCol
      if (hook.section === 'head') {
        hook.cell.styles.fillColor = isLeft ? [25, 103, 210] : [46, 125, 50]
        hook.cell.styles.textColor = 255
        return
      }
      if (hook.section !== 'body') return
      const row = isLeft ? left[hook.row.index] : right[hook.row.index]
      if (!row) return
      applyConsoleCellStyles(row.kind, row.level, hook.cell)
    },
  })

  doc.save(
    filename ?? consoleFilename(layer1.tanggalSistem, filters.periode, filters.cabang, 'pdf'),
  )
}

function exportConsolePdfVertical(
  layer1: LaporanNeracaLayer1,
  layer2: NeracaConsoleLayer2Payloads,
  filters: NeracaExportFilters,
  letterhead: LetterheadAssets,
  filename?: string,
) {
  const head = headers(filters)
  const flat = buildConsoleVerticalRows(layer1, layer2)
  const body = flat.map((r) =>
    consoleRowCells(r, filters, false, head.length).map(String),
  )

  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Laporan Neraca', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  const meta = [
    `Cabang: ${filters.cabang}`,
    `Tanggal sistem ${formatDate(layer1.tanggalSistem)} · Periode ${filters.periodeLabel}` +
      (filters.pembandingLabel ? ` · Pembanding ${filters.pembandingLabel}` : ''),
    layer1.balanced
      ? 'Neraca seimbang (A = K + M + laba)'
      : `Neraca belum seimbang · Selisih ${formatRpParen(layer1.selisihNeraca)}`,
    `Diekspor: ${new Date().toLocaleString('id-ID')}`,
  ]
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
      applyConsoleCellStyles(row.kind, row.level, hook.cell)
    },
  })

  doc.save(
    filename ?? consoleFilename(layer1.tanggalSistem, filters.periode, filters.cabang, 'pdf'),
  )
}

export async function exportLaporanNeracaConsolePdf(
  layer1: LaporanNeracaLayer1,
  layer2: NeracaConsoleLayer2Payloads,
  filters: NeracaExportFilters,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  if (filters.pembanding) {
    exportConsolePdfVertical(layer1, layer2, filters, letterhead, filename)
  } else {
    exportConsolePdfSideBySide(layer1, layer2, filters, letterhead, filename)
  }
}
