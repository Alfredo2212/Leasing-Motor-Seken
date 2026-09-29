import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type { CoaNode } from '../api/coa'

export type CoaExportRow = {
  kode: string
  nama: string
  tipe: string
  level: number
  status: string
  amortisasi: string
  terpakai: string
  keterangan: string
  parentKode: string
}

export function buildCoaExportRows(nodes: CoaNode[]): CoaExportRow[] {
  const byId = new Map(nodes.map((n) => [n.id, n]))
  const sorted = [...nodes].sort((a, b) => a.kode.localeCompare(b.kode))
  return sorted.map((n) => {
    const parent = n.parentId != null ? byId.get(n.parentId) : undefined
    return {
      kode: n.kode,
      nama: n.nama,
      tipe: n.level >= 5 ? 'Akun Detail' : 'Akun Header',
      level: n.level,
      status: n.aktif ? 'Aktif' : 'Nonaktif',
      amortisasi: n.amortisasi ? 'Ya' : 'Tidak',
      terpakai: n.usedFlag ? 'Ya' : 'Tidak',
      keterangan: n.keterangan ?? '',
      parentKode: parent?.kode ?? '',
    }
  })
}

const HEADERS = [
  'Kode Akun',
  'Nama Akun',
  'Tipe',
  'Level',
  'Status',
  'Amortisasi',
  'Terpakai',
  'Keterangan',
  'Parent Kode',
] as const

function toMatrix(rows: CoaExportRow[]): (string | number)[][] {
  return [
    [...HEADERS],
    ...rows.map((r) => [
      r.kode,
      r.nama,
      r.tipe,
      r.level,
      r.status,
      r.amortisasi,
      r.terpakai,
      r.keterangan,
      r.parentKode,
    ]),
  ]
}

export function exportCoaExcel(nodes: CoaNode[], filename = 'coa-motokredit.xlsx') {
  const rows = buildCoaExportRows(nodes)
  const sheet = XLSX.utils.aoa_to_sheet(toMatrix(rows))
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'COA')
  XLSX.writeFile(book, filename)
}

export function exportCoaPdf(nodes: CoaNode[], filename = 'coa-motokredit.pdf') {
  const rows = buildCoaExportRows(nodes)
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  doc.setFontSize(14)
  doc.text('Chart of Accounts (COA) — MotoKredit', 40, 36)
  doc.setFontSize(9)
  doc.setTextColor(100)
  doc.text(`Diekspor: ${new Date().toLocaleString('id-ID')} · ${rows.length} akun`, 40, 52)
  doc.setTextColor(0)

  autoTable(doc, {
    startY: 64,
    head: [[...HEADERS]],
    body: rows.map((r) => [
      r.kode,
      r.nama,
      r.tipe,
      String(r.level),
      r.status,
      r.amortisasi,
      r.terpakai,
      r.keterangan,
      r.parentKode,
    ]),
    styles: { fontSize: 7, cellPadding: 3 },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
  })

  doc.save(filename)
}
