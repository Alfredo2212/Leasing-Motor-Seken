import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type {
  LaporanAgunanDetail,
  LaporanAgunanListItem,
} from '../api/laporanAgunan'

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
    })
  } catch {
    return iso
  }
}

function formatMerkTipe(merk: string | null | undefined, tipe: string | null | undefined): string {
  const parts = [merk, tipe].map((v) => (v ?? '').trim()).filter(Boolean)
  return parts.length ? parts.join(' / ') : '—'
}

function dash(v: string | number | null | undefined): string {
  if (v == null || v === '') return '—'
  return String(v)
}

function safeFilenamePart(value: string | null | undefined, fallback: string): string {
  const cleaned = (value ?? '').replace(/[^\w.-]+/g, '_').replace(/^_+|_+$/g, '')
  return cleaned.slice(0, 64) || fallback
}

function consoleFilename(tanggalSistem: string, ext: 'xlsx' | 'pdf'): string {
  const tgl = safeFilenamePart(tanggalSistem, 'export')
  return `laporan-agunan-${tgl}.${ext}`
}

function detailFilename(detail: LaporanAgunanDetail, ext: 'xlsx' | 'pdf'): string {
  const nopol = safeFilenamePart(detail.nomorPolisi, `id${detail.id}`)
  return `laporan-agunan-${nopol}.${ext}`
}

/* ─── Console (Layer 1) ─── */

const CONSOLE_HEADERS = [
  'No.',
  'No. Polisi',
  'Merk/Tipe',
  'No. Rekening Kredit',
  'No. Kontrak',
  'CIF',
  'Nama',
  'Nilai Taksasi',
  'Jml Foto',
] as const

function consoleBodyRow(r: LaporanAgunanListItem, index: number): (string | number)[] {
  const merkTipe = formatMerkTipe(r.merk, r.tipe)
  return [
    index + 1,
    r.nomorPolisi ?? '',
    merkTipe === '—' ? '' : merkTipe,
    r.nomorRekeningKredit ?? '',
    r.nomorKontrak ?? '',
    r.debtorCif ?? '',
    r.debtorNama ?? '',
    formatRpPlain(r.nilaiTaksasi),
    r.jumlahFoto ?? 0,
  ]
}

function consolePdfRow(r: LaporanAgunanListItem, index: number): string[] {
  return [
    String(index + 1),
    r.nomorPolisi ?? '—',
    formatMerkTipe(r.merk, r.tipe),
    r.nomorRekeningKredit ?? '—',
    r.nomorKontrak ?? '—',
    r.debtorCif ?? '—',
    r.debtorNama ?? '—',
    formatRp(r.nilaiTaksasi),
    String(r.jumlahFoto ?? 0),
  ]
}

export function exportLaporanAgunanConsoleExcel(
  rows: LaporanAgunanListItem[],
  tanggalSistem: string,
  filename?: string,
) {
  const list = rows ?? []
  const sheet = XLSX.utils.aoa_to_sheet([
    ['Laporan Agunan'],
    [`Posisi per: ${formatDate(tanggalSistem)}`],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [`Jumlah agunan: ${list.length}`],
    [],
    [...CONSOLE_HEADERS],
    ...list.map((r, i) => consoleBodyRow(r, i)),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Agunan')
  XLSX.writeFile(book, filename ?? consoleFilename(tanggalSistem, 'xlsx'))
}

export function exportLaporanAgunanConsolePdf(
  rows: LaporanAgunanListItem[],
  tanggalSistem: string,
  filename?: string,
) {
  const list = rows ?? []
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  doc.setFontSize(14)
  doc.text('Laporan Agunan', 40, 36)
  doc.setFontSize(9)
  doc.setTextColor(100)
  doc.text(
    `Posisi per ${formatDate(tanggalSistem)} · ${list.length} agunan · Diekspor: ${new Date().toLocaleString('id-ID')}`,
    40,
    52,
  )
  doc.setTextColor(0)

  autoTable(doc, {
    startY: 64,
    head: [[...CONSOLE_HEADERS]],
    body: list.map((r, i) => consolePdfRow(r, i)),
    styles: { fontSize: 8, cellPadding: 3, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      0: { halign: 'center', cellWidth: 32 },
      7: { halign: 'right' },
      8: { halign: 'right', cellWidth: 56 },
    },
  })

  if (list.length === 0) {
    const finalY =
      (doc as jsPDF & { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? 80
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Tidak ada data agunan sesuai filter.', 40, finalY + 16)
    doc.setTextColor(0)
  }

  doc.save(filename ?? consoleFilename(tanggalSistem, 'pdf'))
}

/* ─── Detail (field agunan + daftar foto) ─── */

function fotoFilenames(detail: LaporanAgunanDetail): string[] {
  return (detail.foto ?? []).map(
    (f, i) => f.originalFilename?.trim() || `Foto ${f.urutan != null ? f.urutan + 1 : i + 1}`,
  )
}

export function exportLaporanAgunanDetailExcel(
  detail: LaporanAgunanDetail,
  filename?: string,
) {
  const fotoNames = fotoFilenames(detail)
  const meta: (string | number)[][] = [
    ['Laporan Agunan — Detail'],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [],
    ['Ringkasan'],
    ['ID Agunan', detail.id],
    ['Status', detail.status ?? ''],
    ['No. Rekening Kredit', detail.nomorRekeningKredit ?? ''],
    [],
    ['Data Kendaraan'],
    ['Jenis Kendaraan', detail.jenisKendaraan ?? ''],
    ['Merk', detail.merk ?? ''],
    ['Type', detail.tipe ?? ''],
    ['Tahun Pembuatan', detail.tahunPembuatan ?? ''],
    ['Nomor Polisi', detail.nomorPolisi ?? ''],
    ['Warna', detail.warna ?? ''],
    ['Nomor Mesin', detail.nomorMesin ?? ''],
    ['Nomor Rangka', detail.nomorRangka ?? ''],
    [],
    ['STNK'],
    ['Nomor STNK', detail.stnkNomor ?? ''],
    ['Tanggal Berlaku (mulai)', formatDate(detail.stnkBerlakuMulai) === '—' ? '' : formatDate(detail.stnkBerlakuMulai)],
    ['s/d (Tanggal berakhir)', formatDate(detail.stnkBerlakuSampai) === '—' ? '' : formatDate(detail.stnkBerlakuSampai)],
    [],
    ['BPKB'],
    ['Atas Nama', detail.bpkbAtasNama ?? ''],
    ['Nomor BPKB', detail.bpkbNomor ?? ''],
    [
      'Tanggal Dikeluarkan',
      formatDate(detail.bpkbTanggalDikeluarkan) === '—'
        ? ''
        : formatDate(detail.bpkbTanggalDikeluarkan),
    ],
    ['Pemilik', detail.bpkbPemilik ?? ''],
    [],
    ['Nilai Taksasi & Keterangan'],
    ['Nilai Taksasi', formatRpPlain(detail.nilaiTaksasi)],
    ['Keterangan', detail.keterangan ?? ''],
    [
      'Dibuat',
      formatDateTime(detail.createdAt) === '—' ? '' : formatDateTime(detail.createdAt),
    ],
    [
      'Diperbarui',
      formatDateTime(detail.updatedAt) === '—' ? '' : formatDateTime(detail.updatedAt),
    ],
    [],
    ['Foto Agunan'],
    ['Jumlah foto', fotoNames.length],
  ]

  if (fotoNames.length === 0) {
    meta.push(['Daftar file', 'Tidak ada foto'])
  } else {
    meta.push(['Daftar file', fotoNames.join('; ')])
    meta.push([])
    meta.push(['No.', 'Nama file'])
    fotoNames.forEach((name, i) => {
      meta.push([i + 1, name])
    })
  }

  const sheet = XLSX.utils.aoa_to_sheet(meta)
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Detail Agunan')
  XLSX.writeFile(book, filename ?? detailFilename(detail, 'xlsx'))
}

export function exportLaporanAgunanDetailPdf(
  detail: LaporanAgunanDetail,
  filename?: string,
) {
  const doc = new jsPDF({ orientation: 'portrait', unit: 'pt', format: 'a4' })
  const fotoNames = fotoFilenames(detail)

  doc.setFontSize(14)
  doc.text('Laporan Agunan — Detail', 40, 36)
  doc.setFontSize(9)
  doc.setTextColor(100)
  doc.text(`Diekspor: ${new Date().toLocaleString('id-ID')}`, 40, 52)
  doc.setTextColor(0)

  const ringkas = [
    `ID: ${detail.id} · Status: ${dash(detail.status)} · No. Polisi: ${dash(detail.nomorPolisi)}`,
    `No. Rekening Kredit: ${dash(detail.nomorRekeningKredit)}`,
    `Merk/Tipe: ${formatMerkTipe(detail.merk, detail.tipe)} · Tahun: ${dash(detail.tahunPembuatan)} · Warna: ${dash(detail.warna)}`,
    `No. Mesin: ${dash(detail.nomorMesin)} · No. Rangka: ${dash(detail.nomorRangka)}`,
    `Jenis: ${dash(detail.jenisKendaraan)} · Nilai Taksasi: ${formatRp(detail.nilaiTaksasi)}`,
  ]

  let y = 68
  doc.setFontSize(8)
  const maxWidth = 515
  for (const line of ringkas) {
    const wrapped = doc.splitTextToSize(line, maxWidth)
    doc.text(wrapped, 40, y)
    y += 12 * (Array.isArray(wrapped) ? wrapped.length : 1)
  }

  autoTable(doc, {
    startY: y + 10,
    head: [['Field', 'Nilai']],
    body: [
      ['Jenis Kendaraan', dash(detail.jenisKendaraan)],
      ['Merk', dash(detail.merk)],
      ['Type', dash(detail.tipe)],
      ['Tahun Pembuatan', dash(detail.tahunPembuatan)],
      ['Nomor Polisi', dash(detail.nomorPolisi)],
      ['Warna', dash(detail.warna)],
      ['Nomor Mesin', dash(detail.nomorMesin)],
      ['Nomor Rangka', dash(detail.nomorRangka)],
      ['Nomor STNK', dash(detail.stnkNomor)],
      ['STNK berlaku mulai', formatDate(detail.stnkBerlakuMulai)],
      ['STNK berlaku sampai', formatDate(detail.stnkBerlakuSampai)],
      ['BPKB atas nama', dash(detail.bpkbAtasNama)],
      ['Nomor BPKB', dash(detail.bpkbNomor)],
      ['BPKB tanggal dikeluarkan', formatDate(detail.bpkbTanggalDikeluarkan)],
      ['BPKB pemilik', dash(detail.bpkbPemilik)],
      ['Nilai Taksasi', formatRp(detail.nilaiTaksasi)],
      ['Keterangan', dash(detail.keterangan)],
      ['Dibuat', formatDateTime(detail.createdAt)],
      ['Diperbarui', formatDateTime(detail.updatedAt)],
      ['Jumlah foto', String(fotoNames.length)],
    ],
    styles: { fontSize: 8, cellPadding: 3, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      0: { cellWidth: 160 },
    },
  })

  const afterFieldsY =
    (doc as jsPDF & { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? y + 40

  if (fotoNames.length > 0) {
    autoTable(doc, {
      startY: afterFieldsY + 14,
      head: [['No.', 'Nama file foto']],
      body: fotoNames.map((name, i) => [String(i + 1), name]),
      styles: { fontSize: 8, cellPadding: 3, overflow: 'linebreak' },
      headStyles: { fillColor: [25, 103, 210], textColor: 255 },
      alternateRowStyles: { fillColor: [245, 247, 250] },
      columnStyles: {
        0: { halign: 'center', cellWidth: 40 },
      },
    })
  } else {
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Tidak ada foto terlampir.', 40, afterFieldsY + 18)
    doc.setTextColor(0)
  }

  doc.save(filename ?? detailFilename(detail, 'pdf'))
}
