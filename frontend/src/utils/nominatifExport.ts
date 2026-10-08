import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type {
  NominatifDetail,
  NominatifJadwalRingkas,
  NominatifListItem,
} from '../api/nominatifKredit'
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

function consoleFilename(tanggalSistem: string, ext: 'xlsx' | 'pdf'): string {
  const tgl = safeFilenamePart(tanggalSistem, 'export')
  return `nominatif-kredit-${tgl}.${ext}`
}

function detailFilename(detail: NominatifDetail, ext: 'xlsx' | 'pdf'): string {
  const idPart = safeFilenamePart(
    detail.nomorRekeningKredit || detail.nomorKontrak || String(detail.loanContractId),
    String(detail.loanContractId || 'detail'),
  )
  const tgl = safeFilenamePart(detail.tanggalSistem, '')
  return tgl ? `nominatif-detail-${idPart}-${tgl}.${ext}` : `nominatif-detail-${idPart}.${ext}`
}

const CONSOLE_HEADERS = [
  'No.',
  'No. Rekening',
  'No. Kontrak',
  'No. Ref',
  'CIF',
  'Nama Nasabah',
  'Produk',
  'Plafon',
  'Sisa Pokok Ef.',
  'Sisa Pokok',
  'Sisa Bunga',
  'Denda',
  'Saldo Titipan',
  'KOL',
  'KOL CIF',
  'Max Hari Tunggak',
  'Tenor (bln)',
  'Tgl Mulai',
  'Status',
] as const

function consoleBodyRow(r: NominatifListItem, index: number): (string | number)[] {
  const produk = labelProduk(r.productKode, r.productNama)
  const tglMulai = formatDate(r.tanggalMulai)
  return [
    index + 1,
    r.nomorRekeningKredit ?? '',
    r.nomorKontrak ?? '',
    r.noReferensiInternal ?? '',
    r.debtorCif ?? '',
    r.debtorNama ?? '',
    produk === '—' ? '' : produk,
    formatRpPlain(r.plafon),
    formatRpPlain(r.sisaPokokEff),
    formatRpPlain(r.sisaPokok),
    formatRpPlain(r.sisaBunga),
    formatRpPlain(r.denda),
    formatRpPlain(r.saldoTitipan),
    r.kolSaatIni ?? '',
    r.kolCif ?? '',
    r.maxHariTunggak ?? 0,
    r.tenorBulan ?? '',
    tglMulai === '—' ? '' : tglMulai,
    labelStatus(r.status),
  ]
}

function consolePdfRow(r: NominatifListItem, index: number): string[] {
  return [
    String(index + 1),
    r.nomorRekeningKredit ?? '—',
    r.nomorKontrak ?? '—',
    r.noReferensiInternal?.trim() ? r.noReferensiInternal : '—',
    r.debtorCif ?? '—',
    r.debtorNama ?? '—',
    labelProduk(r.productKode, r.productNama),
    formatRp(r.plafon),
    formatRp(r.sisaPokokEff),
    formatRp(r.sisaPokok),
    formatRp(r.sisaBunga),
    formatRp(r.denda),
    formatRp(r.saldoTitipan),
    r.kolSaatIni == null ? '—' : String(r.kolSaatIni),
    r.kolCif == null ? '—' : String(r.kolCif),
    String(r.maxHariTunggak ?? 0),
    r.tenorBulan == null ? '—' : String(r.tenorBulan),
    formatDate(r.tanggalMulai),
    labelStatus(r.status),
  ]
}

function consoleMatrix(rows: NominatifListItem[]): (string | number)[][] {
  return [[...CONSOLE_HEADERS], ...rows.map((r, i) => consoleBodyRow(r, i))]
}

export async function exportNominatifConsoleExcel(
  rows: NominatifListItem[],
  tanggalSistem: string,
  filename?: string,
) {
  const letterhead = await loadLetterheadAssets()
  const list = rows ?? []
  const sheet = XLSX.utils.aoa_to_sheet([
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Nominatif Kredit'],
    [`Posisi per: ${formatDate(tanggalSistem)}`],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [`Jumlah rekening: ${list.length}`],
    [],
    ...consoleMatrix(list),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Nominatif')
  XLSX.writeFile(book, filename ?? consoleFilename(tanggalSistem, 'xlsx'))
}

export async function exportNominatifConsolePdf(
  rows: NominatifListItem[],
  tanggalSistem: string,
  filename?: string,
) {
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
  doc.text(
    `Posisi per ${formatDate(tanggalSistem)} · ${list.length} rekening · Diekspor: ${new Date().toLocaleString('id-ID')}`,
    40,
    y,
  )
  doc.setTextColor(0)

  autoTable(doc, {
    startY: y + 12,
    head: [[...CONSOLE_HEADERS]],
    body: list.map((r, i) => consolePdfRow(r, i)),
    styles: { fontSize: 6.5, cellPadding: 2.5, overflow: 'linebreak' },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
    columnStyles: {
      0: { halign: 'center', cellWidth: 28 },
      7: { halign: 'right' },
      8: { halign: 'right' },
      9: { halign: 'right' },
      10: { halign: 'right' },
      11: { halign: 'right' },
      12: { halign: 'right' },
      13: { halign: 'center' },
      14: { halign: 'center' },
      15: { halign: 'right' },
      16: { halign: 'right' },
    },
  })

  if (list.length === 0) {
    const finalY =
      (doc as jsPDF & { lastAutoTable?: { finalY?: number } }).lastAutoTable?.finalY ?? 80
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Tidak ada data rekening sesuai filter.', 40, finalY + 16)
    doc.setTextColor(0)
  }

  doc.save(filename ?? consoleFilename(tanggalSistem, 'pdf'))
}

export async function exportNominatifDetailExcel(detail: NominatifDetail, filename?: string) {
  const letterhead = await loadLetterheadAssets()
  const jr = detail.jadwalRingkas ?? EMPTY_JADWAL
  const agunan = detail.agunan ?? []

  const meta: (string | number)[][] = [
    ...excelLetterheadPreamble(letterhead),
    ['Laporan Nominatif Kredit — Detail Rekening'],
    [`Posisi per: ${formatDate(detail.tanggalSistem)}`],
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
    ['Saldo Titipan', formatRpPlain(detail.saldoTitipan)],
    ['PPKA Tercatat', formatRpPlain(detail.saldoPpkaTercatat)],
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

  if (agunan.length === 0) {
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
    `Posisi per ${formatDate(detail.tanggalSistem)} · Diekspor: ${new Date().toLocaleString('id-ID')}`,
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

  if (agunan.length > 0) {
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
