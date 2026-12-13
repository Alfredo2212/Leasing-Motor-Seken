import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type {
  LaporanTransaksiDetail,
  LaporanTransaksiJournalLine,
  LaporanTransaksiListItem,
} from '../api/laporanTransaksi'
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
      second: '2-digit',
    })
  } catch {
    return iso
  }
}

function dash(v: string | number | null | undefined): string {
  if (v == null || v === '') return '—'
  return String(v)
}

/** Prefer trx.keterangan; fallback journal user note. */
function keteranganUserOf(detail: LaporanTransaksiDetail): string | null {
  const fromTrx = detail.keterangan?.trim()
  if (fromTrx) return fromTrx
  const fromJournal = detail.keteranganUser?.trim()
  if (fromJournal) return fromJournal
  return null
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

/** Username pengolah jurnal; null/kosong → SISTEM. */
function journalUserLabel(detail: LaporanTransaksiDetail): string {
  return (detail.journalCreatedByUsername ?? '').trim() || 'SISTEM'
}

/** Username otor jurnal; null/kosong → `-`. SISTEM selalu tanpa otor. */
function journalOtorLabel(detail: LaporanTransaksiDetail): string {
  if (journalUserLabel(detail) === 'SISTEM') return '-'
  return (detail.journalAuthorizedByUsername ?? '').trim() || '-'
}

function jenisLabel(txnCode: string | null | undefined, label: string | null | undefined): string {
  const code = (txnCode ?? '').trim()
  const name = (label ?? '').trim()
  if (code && name) return `${code} — ${name}`
  return code || name || '—'
}

function coaLabel(kode: string | null | undefined, nama: string | null | undefined): string {
  const k = kode?.trim()
  const n = nama?.trim()
  if (k && n) return `${k} — ${n}`
  return k || n || '—'
}

function safeFilenamePart(value: string | null | undefined, fallback: string): string {
  const cleaned = (value ?? '').replace(/[^\w.-]+/g, '_').replace(/^_+|_+$/g, '')
  return cleaned.slice(0, 64) || fallback
}

function consoleFilename(
  from: string,
  to: string,
  cabang: string,
  ext: 'xlsx' | 'pdf',
): string {
  const f = safeFilenamePart(from, 'from')
  const t = safeFilenamePart(to, 'to')
  const c = safeFilenamePart(cabang, '001')
  return `laporan-transaksi-${f}_${t}-${c}.${ext}`
}

function detailFilename(detail: LaporanTransaksiDetail, ext: 'xlsx' | 'pdf'): string {
  const kode = safeFilenamePart(detail.kodeTransaksi, 'detail')
  const tgl = safeFilenamePart(detail.tanggalSistem || detail.tanggal, '')
  return tgl
    ? `laporan-transaksi-${kode}-${tgl}.${ext}`
    : `laporan-transaksi-${kode}.${ext}`
}

/* ─── Console (Layer 1) ─── */

export type TransaksiConsoleExportMeta = {
  tanggalSistem: string
  from: string
  to: string
  userLabel?: string | null
  jenisLabel?: string | null
  q?: string | null
  /** Kode cabang filter: 001 | 000. */
  cabang: string
}

function withCabangColumn(
  cols: ResolvedReportColumn[],
  meta: TransaksiConsoleExportMeta,
): ResolvedReportColumn[] {
  if (meta.cabang !== '000') return cols
  if (cols.some((c) => c.key === 'cabang')) return cols
  return [{ key: 'cabang', label: 'Cabang' }, ...cols]
}

function otorDisplay(row: LaporanTransaksiListItem): string {
  return row.otorUsername?.trim() || '-'
}

function filterLines(meta: TransaksiConsoleExportMeta): string[] {
  const lines = [
    `Cabang: ${meta.cabang}`,
    `Tanggal sistem: ${formatDate(meta.tanggalSistem)}`,
    `Periode: ${formatDate(meta.from)} – ${formatDate(meta.to)}`,
  ]
  const user = meta.userLabel?.trim()
  lines.push(`Filter user: ${user || 'Semua user'}`)
  const jenis = meta.jenisLabel?.trim()
  lines.push(`Filter jenis: ${jenis || 'Semua jenis'}`)
  const q = meta.q?.trim()
  if (q) lines.push(`Pencarian: ${q}`)
  return lines
}

function effectiveExportColumns(
  exportColumns: ResolvedReportColumn[],
): ResolvedReportColumn[] {
  return exportColumns.length > 0
    ? exportColumns
    : resolveExportColumns('TRANSAKSI', null)
}

function consoleCellValue(
  r: LaporanTransaksiListItem,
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
    case 'waktu': {
      const waktu = formatDateTime(r.waktu)
      if (mode === 'excel') return waktu === '—' ? '' : waktu
      return waktu
    }
    case 'noTransaksi':
      return r.kodeTransaksi ?? empty
    case 'user': {
      const user = userDisplay(r)
      if (mode === 'excel') return user === '—' ? '' : user
      return user
    }
    case 'otor':
      return otorDisplay(r)
    case 'menuJenis': {
      const jenis = jenisLabel(r.txnCode, r.jenisLabel)
      if (mode === 'excel') return jenis === '—' ? '' : jenis
      return jenis
    }
    case 'keterangan':
      return mode === 'excel' ? (r.keterangan ?? '') : r.keterangan?.trim() || '—'
    case 'nominal':
      return mode === 'excel' ? formatRpPlain(r.nominal) : formatRp(r.nominal)
    case 'status':
      return r.status ?? empty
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
    else if (c.key === 'nominal') styles[i] = { halign: 'right' }
    else if (c.key === 'status') styles[i] = { halign: 'center', cellWidth: 70 }
  })
  return styles
}

export async function exportLaporanTransaksiConsoleExcel(
  rows: LaporanTransaksiListItem[],
  meta: TransaksiConsoleExportMeta,
  exportColumns: ResolvedReportColumn[],
  filename?: string,
) {
  const cols = withCabangColumn(effectiveExportColumns(exportColumns), meta)
  const letterhead = await loadLetterheadAssets()
  const list = rows ?? []
  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Transaksi'],
    ...filterLines(meta).map((line) => [line]),
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [`Jumlah transaksi: ${list.length}`],
    [],
    headersFrom(cols),
    ...list.map((r, i) => cols.map((c) => consoleCellValue(r, c.key, 'excel', i))),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Transaksi')
  XLSX.writeFile(book, filename ?? consoleFilename(meta.from, meta.to, meta.cabang, 'xlsx'))
}

export async function exportLaporanTransaksiConsolePdf(
  rows: LaporanTransaksiListItem[],
  meta: TransaksiConsoleExportMeta,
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
  doc.text('Laporan Transaksi', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)

  const metaLines = [
    ...filterLines(meta),
    `${list.length} transaksi · Diekspor: ${new Date().toLocaleString('id-ID')}`,
  ]
  const maxWidth = 760
  for (const line of metaLines) {
    const wrapped = doc.splitTextToSize(line, maxWidth)
    doc.text(wrapped, 40, y)
    y += 12 * (Array.isArray(wrapped) ? wrapped.length : 1)
  }
  doc.setTextColor(0)

  autoTable(doc, {
    startY: y + 8,
    head: [headersFrom(cols)],
    body: list.map((r, i) =>
      cols.map((c) => String(consoleCellValue(r, c.key, 'pdf', i))),
    ),
    styles: { fontSize: 7.5, cellPadding: 3, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: consolePdfColumnStyles(cols),
  })

  if (list.length === 0) {
    const finalY =
      (doc as jsPDF & { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? y + 20
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Tidak ada transaksi sesuai filter.', 40, finalY + 16)
    doc.setTextColor(0)
  }

  doc.save(filename ?? consoleFilename(meta.from, meta.to, meta.cabang, 'pdf'))
}

/* ─── Detail (Layer 2) ─── */

const LINE_HEADERS = [
  'No',
  'Kode COA',
  'Nama COA',
  'Cabang',
  'Debit',
  'Kredit',
  'Keterangan sistem',
  'Keterangan User',
] as const

function lineTotals(lines: LaporanTransaksiJournalLine[]) {
  let debit = 0
  let kredit = 0
  for (const line of lines) {
    const n = Number(line.nominal) || 0
    if (line.side === 'D') debit += n
    else if (line.side === 'C') kredit += n
  }
  return { debit, kredit }
}

function lineBodyRow(
  line: LaporanTransaksiJournalLine,
  index: number,
): (string | number)[] {
  return [
    index + 1,
    line.coaKode ?? '',
    line.coaNama ?? '',
    line.kodeCabang?.trim() || '',
    line.side === 'D' ? formatRpPlain(line.nominal) : '',
    line.side === 'C' ? formatRpPlain(line.nominal) : '',
    line.keteranganSistem ?? '',
    line.keteranganUser ?? '',
  ]
}

function linePdfRow(line: LaporanTransaksiJournalLine, index: number): string[] {
  return [
    String(index + 1),
    line.coaKode ?? '—',
    line.coaNama ?? '—',
    line.kodeCabang?.trim() || '—',
    line.side === 'D' ? formatRp(line.nominal) : '—',
    line.side === 'C' ? formatRp(line.nominal) : '—',
    line.keteranganSistem ?? '—',
    line.keteranganUser ?? '—',
  ]
}

function detailFieldRows(detail: LaporanTransaksiDetail): (string | number)[][] {
  const rows: (string | number)[][] = [
    ['No. Transaksi', detail.kodeTransaksi ?? ''],
    ['Status', detail.status ?? ''],
    ['Menu / Jenis', jenisLabel(detail.txnCode, detail.jenisLabel) === '—' ? '' : jenisLabel(detail.txnCode, detail.jenisLabel)],
    ['User', userDisplay(detail) === '—' ? '' : userDisplay(detail)],
    ['Tanggal Bisnis', formatDate(detail.tanggal) === '—' ? '' : formatDate(detail.tanggal)],
    ['Waktu', formatDateTime(detail.waktu) === '—' ? '' : formatDateTime(detail.waktu)],
    ['Nominal', formatRpPlain(detail.nominal)],
  ]

  if (detail.metode?.trim()) rows.push(['Metode', detail.metode])
  if (detail.channel?.trim()) rows.push(['Channel', detail.channel])
  if (detail.jenis?.trim()) rows.push(['Varian Jenis', detail.jenis])
  if (detail.keteranganSistem?.trim()) rows.push(['Keterangan Sistem', detail.keteranganSistem])
  const ketUser = keteranganUserOf(detail)
  if (ketUser) rows.push(['Keterangan User', ketUser])
  if (detail.coaDebitKode || detail.coaDebitNama) {
    rows.push(['COA Debit (header)', coaLabel(detail.coaDebitKode, detail.coaDebitNama)])
  }
  if (detail.coaCreditKode || detail.coaCreditNama) {
    rows.push(['COA Kredit (header)', coaLabel(detail.coaCreditKode, detail.coaCreditNama)])
  }
  if (detail.journalEntryId != null) rows.push(['ID Jurnal', detail.journalEntryId])
  if (detail.journalBusinessDate) {
    rows.push([
      'Tgl. Jurnal',
      formatDate(detail.journalBusinessDate) === '—' ? '' : formatDate(detail.journalBusinessDate),
    ])
  }
  if (detail.journalEventType?.trim()) rows.push(['Event Jurnal', detail.journalEventType])

  if (
    detail.cif?.trim() ||
    detail.namaNasabah?.trim() ||
    detail.debiturId != null ||
    detail.norek?.trim() ||
    detail.norekTujuan?.trim() ||
    detail.noKontrak?.trim() ||
    detail.noKontrakTujuan?.trim() ||
    detail.loanContractId != null ||
    detail.loanContractIdTujuan != null
  ) {
    rows.push([])
    rows.push(['Nasabah / Rekening'])
    if (detail.cif?.trim()) rows.push(['CIF', detail.cif])
    if (detail.namaNasabah?.trim()) rows.push(['Nama Nasabah', detail.namaNasabah])
    if (detail.debiturId != null) rows.push(['ID Debitur', detail.debiturId])
    if (detail.norek?.trim()) rows.push(['No. Rekening', detail.norek])
    if (detail.norekTujuan?.trim()) rows.push(['No. Rekening Tujuan', detail.norekTujuan])
    if (detail.noKontrak?.trim()) rows.push(['No. Kontrak', detail.noKontrak])
    if (detail.loanContractId != null) rows.push(['ID Kontrak', detail.loanContractId])
    if (detail.noKontrakTujuan?.trim()) rows.push(['No. Kontrak Tujuan', detail.noKontrakTujuan])
    if (detail.loanContractIdTujuan != null) {
      rows.push(['ID Kontrak Tujuan', detail.loanContractIdTujuan])
    }
  }

  if (
    detail.kodeTransaksiAsal?.trim() ||
    detail.kodeTransaksiReversal?.trim() ||
    detail.sourceTxnCode?.trim() ||
    detail.sourceTable?.trim() ||
    detail.sourceId != null
  ) {
    rows.push([])
    rows.push(['Reversal'])
    if (detail.kodeTransaksiAsal?.trim()) {
      rows.push(['No. Transaksi Asal (di-reversal)', detail.kodeTransaksiAsal])
    }
    if (detail.kodeTransaksiReversal?.trim()) {
      rows.push(['No. Transaksi Reversal', detail.kodeTransaksiReversal])
    }
    if (detail.sourceTxnCode?.trim()) rows.push(['XX Sumber', detail.sourceTxnCode])
    if (detail.sourceTable?.trim()) rows.push(['Tabel Sumber', detail.sourceTable])
    if (detail.sourceId != null) rows.push(['ID Sumber', detail.sourceId])
  }

  return rows
}

function detailPdfMetaLines(detail: LaporanTransaksiDetail): string[] {
  const ketUser = keteranganUserOf(detail)
  const lines = [
    `No. Transaksi: ${dash(detail.kodeTransaksi)} · Status: ${dash(detail.status)} · ${jenisLabel(detail.txnCode, detail.jenisLabel)}`,
    `User: ${userDisplay(detail)} · Tanggal: ${formatDate(detail.tanggal)} · Waktu: ${formatDateTime(detail.waktu)}`,
    `Nominal: ${formatRp(detail.nominal)}`,
  ]
  if (detail.keteranganSistem?.trim()) {
    lines.push(`Keterangan Sistem: ${detail.keteranganSistem.trim()}`)
  }
  if (ketUser) {
    lines.push(`Keterangan User: ${ketUser}`)
  }
  if (detail.metode?.trim() || detail.channel?.trim()) {
    lines.push(
      `Metode: ${dash(detail.metode)} · Channel: ${dash(detail.channel)}${detail.jenis?.trim() ? ` · Varian: ${detail.jenis}` : ''}`,
    )
  }
  if (detail.cif?.trim() || detail.namaNasabah?.trim() || detail.norek?.trim()) {
    lines.push(
      `Nasabah: ${dash(detail.namaNasabah)}${detail.cif ? ` · CIF ${detail.cif}` : ''}${detail.norek ? ` · Norek ${detail.norek}` : ''}`,
    )
  }
  if (detail.kodeTransaksiAsal?.trim() || detail.kodeTransaksiReversal?.trim()) {
    lines.push(
      `Reversal: asal ${dash(detail.kodeTransaksiAsal)} · no. transaksi reversal ${dash(detail.kodeTransaksiReversal)}`,
    )
  }
  if (detail.journalEntryId != null || detail.journalMissing) {
    lines.push(
      detail.journalMissing
        ? 'Jurnal: tidak ditemukan'
        : `Jurnal ID: ${detail.journalEntryId}${detail.journalEventType ? ` · ${detail.journalEventType}` : ''} · User: ${journalUserLabel(detail)} · Otor: ${journalOtorLabel(detail)}`,
    )
  }
  if (detail.peringatan?.trim()) {
    lines.push(`Peringatan: ${detail.peringatan}`)
  }
  return lines
}

export async function exportLaporanTransaksiDetailExcel(
  detail: LaporanTransaksiDetail,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const lines = detail.lines ?? []
  const { debit, kredit } = lineTotals(lines)

  const meta: (string | number)[][] = [
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Transaksi — Detail'],
    [`Tanggal sistem: ${formatDate(detail.tanggalSistem)}`],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [],
    ['Ringkasan Transaksi'],
    ...detailFieldRows(detail),
    [],
    ['Posting COA'],
    ...(detail.journalMissing
      ? []
      : [
          ['User', journalUserLabel(detail)],
          ['Otor', journalOtorLabel(detail)],
        ]),
    [...LINE_HEADERS],
  ]

  if (lines.length === 0) {
    meta.push(['Tidak ada baris posting', '', '', '', '', '', '', ''])
  } else {
    for (let i = 0; i < lines.length; i++) {
      meta.push(lineBodyRow(lines[i], i))
    }
    meta.push(['', '', 'Total', '', formatRpPlain(debit), formatRpPlain(kredit), '', ''])
  }

  const sheet = XLSX.utils.aoa_to_sheet(meta)
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Detail Transaksi')
  XLSX.writeFile(book, filename ?? detailFilename(detail, 'xlsx'))
}

export async function exportLaporanTransaksiDetailPdf(
  detail: LaporanTransaksiDetail,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const lines = detail.lines ?? []
  const { debit, kredit } = lineTotals(lines)
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })

  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Laporan Transaksi — Detail', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  doc.text(
    `Tanggal sistem ${formatDate(detail.tanggalSistem)} · Diekspor: ${new Date().toLocaleString('id-ID')}`,
    40,
    y,
  )
  doc.setTextColor(0)
  y += 16

  doc.setFontSize(8)
  const maxWidth = 760
  for (const line of detailPdfMetaLines(detail)) {
    const wrapped = doc.splitTextToSize(line, maxWidth)
    doc.text(wrapped, 40, y)
    y += 12 * (Array.isArray(wrapped) ? wrapped.length : 1)
  }

  if (lines.length > 0) {
    autoTable(doc, {
      startY: y + 10,
      head: [[...LINE_HEADERS]],
      body: [
        ...lines.map((r, i) => linePdfRow(r, i)),
        ['', '', 'Total', '', formatRp(debit), formatRp(kredit), '', ''],
      ],
      styles: { fontSize: 8, cellPadding: 3, overflow: 'linebreak' },
      headStyles: { fillColor: [25, 103, 210], textColor: 255 },
      alternateRowStyles: { fillColor: [245, 247, 250] },
      columnStyles: {
        0: { halign: 'center', cellWidth: 36 },
        3: { halign: 'center', cellWidth: 48 },
        4: { halign: 'right' },
        5: { halign: 'right' },
      },
    })
  } else {
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text(
      detail.journalMissing
        ? 'Jurnal terkait tidak ditemukan; tabel Debit/Kredit kosong.'
        : 'Tidak ada baris posting COA.',
      40,
      y + 16,
    )
    doc.setTextColor(0)
  }

  doc.save(filename ?? detailFilename(detail, 'pdf'))
}
