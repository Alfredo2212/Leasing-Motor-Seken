import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type { BukuBesarItem, BukuBesarResponse } from '../api/pembukuan'
import {
  drawPdfLetterhead,
  excelLetterheadPreamble,
  loadLetterheadAssets,
} from './companyLetterhead'

const HEADERS = [
  'Tanggal',
  'Waktu',
  'No. Transaksi',
  'User',
  'Otor',
  'Keterangan Sistem',
  'Keterangan User',
  'Debet',
  'Kredit',
  'Saldo',
] as const

function formatDate(iso: string | null | undefined): string {
  if (!iso) return '—'
  const datePart = iso.includes('T') ? iso.slice(0, 10) : iso
  const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(datePart)
  if (m) return `${m[3]}/${m[2]}/${m[1]}`
  return iso
}

/** HH:MM:SS:cs (centisecond), Asia/Jakarta — selaras UI Jurnal/Mutasi. */
function formatWaktu(iso: string | null | undefined): string {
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

function safeFilenamePart(value: string | null | undefined, fallback: string): string {
  const cleaned = (value ?? '').replace(/[^\w.-]+/g, '_').replace(/^_+|_+$/g, '')
  return cleaned.slice(0, 64) || fallback
}

function filename(data: BukuBesarResponse, ext: 'xlsx' | 'pdf'): string {
  const kode = safeFilenamePart(data.kode, 'coa')
  const from = safeFilenamePart(data.from, 'from')
  const to = safeFilenamePart(data.to, 'to')
  return `laporan-buku-besar-${kode}-${from}_${to}.${ext}`
}

function natureHint(rootLabel: string): string {
  const root = (rootLabel ?? '').toUpperCase()
  if (root === 'ASET' || root === 'BEBAN') {
    return 'Saldo = Debet − Kredit'
  }
  if (root === 'KEWAJIBAN' || root === 'EKUITAS' || root === 'PENDAPATAN') {
    return 'Saldo = Kredit − Debet'
  }
  return 'Saldo mengikuti sifat akun'
}

type ExportRow = {
  kind: 'item' | 'saldo_akhir'
  tanggal: string
  waktu: string
  noBukti: string
  user: string
  otor: string
  keteranganSistem: string
  keteranganUser: string
  debet: number | null
  kredit: number | null
  saldo: number
}

function buildRows(data: BukuBesarResponse): ExportRow[] {
  const items = data.items ?? []
  const out: ExportRow[] = items.map((r: BukuBesarItem) => {
    const isAwal = r.jenisBaris === 'SALDO_AWAL'
    return {
      kind: 'item',
      tanggal: isAwal ? '—' : formatDate(r.tanggal),
      waktu: isAwal ? '—' : formatWaktu(r.createdAt),
      noBukti: isAwal ? '—' : (r.noBukti?.trim() || '—'),
      user: isAwal ? '—' : (r.createdByUsername?.trim() || 'SISTEM'),
      otor: isAwal ? '—' : (r.authorizedByUsername?.trim() || '-'),
      keteranganSistem: isAwal
        ? 'Saldo Awal'
        : (r.keteranganSistem?.trim() || '—'),
      keteranganUser: isAwal ? '—' : (r.keteranganUser?.trim() || '—'),
      debet: isAwal ? null : r.debet,
      kredit: isAwal ? null : r.kredit,
      saldo: r.saldoRunning,
    }
  })
  out.push({
    kind: 'saldo_akhir',
    tanggal: '—',
    waktu: '—',
    noBukti: '—',
    user: '—',
    otor: '—',
    keteranganSistem: 'Saldo Akhir',
    keteranganUser: '—',
    debet: data.totalDebet,
    kredit: data.totalKredit,
    saldo: data.saldoAkhir,
  })
  return out
}

function excelBodyRow(r: ExportRow): (string | number)[] {
  return [
    r.tanggal,
    r.waktu,
    r.noBukti,
    r.user,
    r.otor,
    r.keteranganSistem,
    r.keteranganUser,
    r.debet == null ? '' : formatRpPlain(r.debet),
    r.kredit == null ? '' : formatRpPlain(r.kredit),
    formatRpPlain(r.saldo),
  ]
}

function pdfBodyRow(r: ExportRow): string[] {
  return [
    r.tanggal,
    r.waktu,
    r.noBukti,
    r.user,
    r.otor,
    r.keteranganSistem,
    r.keteranganUser,
    r.debet == null ? '—' : formatRpParen(r.debet),
    r.kredit == null ? '—' : formatRpParen(r.kredit),
    formatRpParen(r.saldo),
  ]
}

export async function exportLaporanBukuBesarExcel(
  data: BukuBesarResponse,
  filenameOverride?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const rows = buildRows(data)
  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Buku Besar'],
    [`COA: ${data.kode} — ${data.nama}`],
    [`Root: ${data.rootLabel} · ${natureHint(data.rootLabel)}`],
    [`Periode: ${formatDate(data.from)} – ${formatDate(data.to)}`],
    [`Tanggal sistem: ${formatDate(data.tanggalSistem)}`],
    [`Saldo awal: ${formatRpParen(data.saldoAwal)} · Saldo akhir: ${formatRpParen(data.saldoAkhir)}`],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [],
    [...HEADERS],
    ...rows.map(excelBodyRow),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Buku Besar')
  XLSX.writeFile(book, filenameOverride ?? filename(data, 'xlsx'))
}

export async function exportLaporanBukuBesarPdf(
  data: BukuBesarResponse,
  filenameOverride?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const rows = buildRows(data)
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  let y = drawPdfLetterhead(doc, letterhead)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(14)
  doc.setTextColor(0)
  doc.text('Laporan Buku Besar', 40, y)
  y += 16
  doc.setFont('helvetica', 'normal')
  doc.setFontSize(9)
  doc.setTextColor(100)
  const meta = [
    `COA ${data.kode} — ${data.nama} · ${data.rootLabel} · ${natureHint(data.rootLabel)}`,
    `Periode ${formatDate(data.from)} – ${formatDate(data.to)} · Tanggal sistem ${formatDate(data.tanggalSistem)}`,
    `Saldo awal ${formatRpParen(data.saldoAwal)} · Saldo akhir ${formatRpParen(data.saldoAkhir)} · Diekspor: ${new Date().toLocaleString('id-ID')}`,
  ]
  for (const line of meta) {
    doc.text(line, 40, y)
    y += 12
  }
  doc.setTextColor(0)

  autoTable(doc, {
    startY: y + 6,
    head: [[...HEADERS]],
    body: rows.map(pdfBodyRow),
    styles: { fontSize: 7, cellPadding: 2.5, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      0: { cellWidth: 58 },
      1: { cellWidth: 72 },
      2: { cellWidth: 110 },
      5: { halign: 'right' },
      6: { halign: 'right' },
      7: { halign: 'right' },
    },
    didParseCell: (hook) => {
      if (hook.section !== 'body') return
      const row = rows[hook.row.index]
      if (!row) return
      if (row.kind === 'saldo_akhir' || row.keteranganSistem === 'Saldo Awal') {
        hook.cell.styles.fontStyle = 'bold'
        hook.cell.styles.fillColor = [245, 248, 252]
      }
    },
  })

  doc.save(filenameOverride ?? filename(data, 'pdf'))
}
