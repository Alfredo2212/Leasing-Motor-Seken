import * as XLSX from 'xlsx'
import { jsPDF } from 'jspdf'
import autoTable from 'jspdf-autotable'
import type { NominatifDetail, NominatifListItem } from '../api/nominatifKredit'

function formatRp(n: number | null | undefined): string {
  if (n == null || Number.isNaN(n)) return '—'
  return `Rp ${n.toLocaleString('id-ID')}`
}

function formatRpPlain(n: number | null | undefined): string | number {
  if (n == null || Number.isNaN(n)) return ''
  return n
}

function formatDate(iso: string | null | undefined): string {
  if (!iso) return '—'
  const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(iso)
  if (m) return `${m[3]}/${m[2]}/${m[1]}`
  return iso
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

const CONSOLE_HEADERS = [
  'No.',
  'No. Rekening',
  'No. Kontrak',
  'No. Ref',
  'CIF',
  'Nama Nasabah',
  'Produk',
  'Plafon',
  'Outstanding',
  'Sisa Pokok',
  'Sisa Bunga',
  'Denda',
  'Saldo Titipan',
  'KOL',
  'Max Hari Tunggak',
  'Tenor (bln)',
  'Tgl Mulai',
  'Status',
] as const

function consoleMatrix(rows: NominatifListItem[]): (string | number)[][] {
  return [
    [...CONSOLE_HEADERS],
    ...rows.map((r, i) => [
      i + 1,
      r.nomorRekeningKredit ?? '',
      r.nomorKontrak ?? '',
      r.noReferensiInternal,
      r.debtorCif ?? '',
      r.debtorNama ?? '',
      r.productNama ?? r.productKode ?? '',
      formatRpPlain(r.plafon),
      formatRpPlain(r.saldoBerjalan),
      formatRpPlain(r.sisaPokok),
      formatRpPlain(r.sisaBunga),
      formatRpPlain(r.denda),
      formatRpPlain(r.saldoTitipan),
      r.kolSaatIni ?? '',
      r.maxHariTunggak,
      r.tenorBulan ?? '',
      formatDate(r.tanggalMulai),
      labelStatus(r.status),
    ]),
  ]
}

export function exportNominatifConsoleExcel(
  rows: NominatifListItem[],
  tanggalSistem: string,
  filename?: string,
) {
  const sheet = XLSX.utils.aoa_to_sheet([
    ['Laporan Nominatif Kredit'],
    [`Posisi per: ${formatDate(tanggalSistem)}`],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [`Jumlah rekening: ${rows.length}`],
    [],
    ...consoleMatrix(rows),
  ])
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Nominatif')
  XLSX.writeFile(
    book,
    filename ?? `nominatif-kredit-${tanggalSistem || 'export'}.xlsx`,
  )
}

export function exportNominatifConsolePdf(
  rows: NominatifListItem[],
  tanggalSistem: string,
  filename?: string,
) {
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  doc.setFontSize(14)
  doc.text('Laporan Nominatif Kredit', 40, 36)
  doc.setFontSize(9)
  doc.setTextColor(100)
  doc.text(
    `Posisi per ${formatDate(tanggalSistem)} · ${rows.length} rekening · Diekspor: ${new Date().toLocaleString('id-ID')}`,
    40,
    52,
  )
  doc.setTextColor(0)

  autoTable(doc, {
    startY: 64,
    head: [[...CONSOLE_HEADERS]],
    body: rows.map((r, i) => [
      String(i + 1),
      r.nomorRekeningKredit ?? '—',
      r.nomorKontrak ?? '—',
      r.noReferensiInternal,
      r.debtorCif ?? '—',
      r.debtorNama ?? '—',
      r.productKode ?? '—',
      formatRp(r.plafon),
      formatRp(r.saldoBerjalan),
      formatRp(r.sisaPokok),
      formatRp(r.sisaBunga),
      formatRp(r.denda),
      formatRp(r.saldoTitipan),
      r.kolSaatIni == null ? '—' : String(r.kolSaatIni),
      String(r.maxHariTunggak),
      r.tenorBulan == null ? '—' : String(r.tenorBulan),
      formatDate(r.tanggalMulai),
      labelStatus(r.status),
    ]),
    styles: { fontSize: 6.5, cellPadding: 2.5 },
    headStyles: { fillColor: [25, 103, 210], textColor: 255 },
    alternateRowStyles: { fillColor: [245, 247, 250] },
  })

  doc.save(filename ?? `nominatif-kredit-${tanggalSistem || 'export'}.pdf`)
}

export function exportNominatifDetailExcel(detail: NominatifDetail, filename?: string) {
  const jr = detail.jadwalRingkas
  const meta: (string | number)[][] = [
    ['Laporan Nominatif Kredit — Detail Rekening'],
    [`Posisi per: ${formatDate(detail.tanggalSistem)}`],
    [`Diekspor: ${new Date().toLocaleString('id-ID')}`],
    [],
    ['Identitas'],
    ['No. Rekening', detail.nomorRekeningKredit ?? ''],
    ['No. Kontrak', detail.nomorKontrak ?? ''],
    ['No. Ref', detail.noReferensiInternal],
    ['CIF', detail.debtorCif ?? ''],
    ['NIK', detail.debtorNik ?? ''],
    ['Nama Nasabah', detail.debtorNama ?? ''],
    ['Status', labelStatus(detail.status)],
    ['KOL', detail.kolSaatIni ?? ''],
    ['Max Hari Tunggak', detail.maxHariTunggak],
    [],
    ['Info Kredit'],
    ['Produk', detail.productNama ?? detail.productKode ?? ''],
    ['Metode Bunga', detail.metodeBunga],
    ['Suku Bunga Flat (%)', detail.sukuBungaFlat ?? ''],
    ['Plafon', formatRpPlain(detail.plafon)],
    ['Uang Muka', formatRpPlain(detail.uangMuka)],
    ['Harga Kendaraan', formatRpPlain(detail.hargaKendaraan)],
    ['Tenor (bulan)', detail.tenorBulan ?? ''],
    ['Tgl Pengajuan', formatDate(detail.tanggalPengajuan)],
    ['Tgl Mulai', formatDate(detail.tanggalMulai)],
    ['Target Pencairan', formatDate(detail.targetPencairan)],
    ['Tujuan Penggunaan', detail.tujuanPenggunaan ?? ''],
    [],
    ['Ringkasan Saldo'],
    ['Outstanding', formatRpPlain(detail.saldoBerjalan)],
    ['Sisa Pokok', formatRpPlain(detail.sisaPokok)],
    ['Sisa Bunga', formatRpPlain(detail.sisaBunga)],
    ['Denda', formatRpPlain(detail.denda)],
    ['Saldo Titipan', formatRpPlain(detail.saldoTitipan)],
    ['PPKA Tercatat', formatRpPlain(detail.saldoPpkaTercatat)],
    ['LTV (%)', detail.ltvPercent ?? ''],
    [],
    ['Ringkasan Jadwal'],
    ['Total Angsuran (baris)', jr.totalAngsuran],
    ['Lunas', jr.lunas],
    ['Belum Jatuh Tempo', jr.belumJatuhTempo],
    ['Jatuh Tempo', jr.jatuhTempo],
    ['Tunggak', jr.tunggak],
    ['Sebagian', jr.sebagian],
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
    ...detail.agunan.map((a) => [
      a.jenisKendaraan ?? '',
      a.merk ?? '',
      a.tipe ?? '',
      a.tahunPembuatan ?? '',
      a.nomorPolisi ?? '',
      a.nomorMesin ?? '',
      a.nomorRangka ?? '',
      formatRpPlain(a.nilaiTaksasi),
    ]),
  ]

  const sheet = XLSX.utils.aoa_to_sheet(meta)
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, 'Detail')
  const safe =
    (detail.nomorRekeningKredit || detail.nomorKontrak || String(detail.loanContractId)).replace(
      /[^\w.-]+/g,
      '_',
    )
  XLSX.writeFile(book, filename ?? `nominatif-detail-${safe}.xlsx`)
}

export function exportNominatifDetailPdf(detail: NominatifDetail, filename?: string) {
  const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })
  const jr = detail.jadwalRingkas

  doc.setFontSize(14)
  doc.text('Laporan Nominatif Kredit — Detail Rekening', 40, 36)
  doc.setFontSize(9)
  doc.setTextColor(100)
  doc.text(
    `Posisi per ${formatDate(detail.tanggalSistem)} · Diekspor: ${new Date().toLocaleString('id-ID')}`,
    40,
    52,
  )
  doc.setTextColor(0)

  const metaLines = [
    `No. Rekening: ${detail.nomorRekeningKredit ?? '—'} · No. Kontrak: ${detail.nomorKontrak ?? '—'} · No. Ref: ${detail.noReferensiInternal}`,
    `Nasabah: ${detail.debtorNama ?? '—'}${detail.debtorCif ? ` · CIF ${detail.debtorCif}` : ''}${detail.debtorNik ? ` · NIK ${detail.debtorNik}` : ''}`,
    `Produk: ${detail.productNama ?? detail.productKode ?? '—'} · Status: ${labelStatus(detail.status)} · KOL: ${detail.kolSaatIni ?? '—'} · Max tunggak: ${detail.maxHariTunggak} hari`,
    `Plafon: ${formatRp(detail.plafon)} · Outstanding: ${formatRp(detail.saldoBerjalan)} · Sisa P/B/D: ${formatRp(detail.sisaPokok)} / ${formatRp(detail.sisaBunga)} / ${formatRp(detail.denda)}`,
    `Titipan: ${formatRp(detail.saldoTitipan)} · PPKA: ${formatRp(detail.saldoPpkaTercatat)} · LTV: ${detail.ltvPercent != null ? `${detail.ltvPercent}%` : '—'}`,
    `Jadwal: ${jr.totalAngsuran} angsuran · Lunas ${jr.lunas} · Belum JT ${jr.belumJatuhTempo} · JT ${jr.jatuhTempo} · Tunggak ${jr.tunggak} · Sebagian ${jr.sebagian}`,
    `Angsuran/bln: Pokok ${formatRp(jr.angsuranPokokBulan)} · Bunga ${formatRp(jr.angsuranBungaBulan)} · Total ${formatRp(jr.totalAngsuranBulan)} · Total kewajiban ${formatRp(jr.totalKewajibanAngsuran)}`,
    `Tenor: ${detail.tenorBulan != null ? `${detail.tenorBulan} bln` : '—'} · Bunga: ${detail.sukuBungaFlat != null ? `${detail.sukuBungaFlat}% (${detail.metodeBunga})` : '—'} · Tgl mulai: ${formatDate(detail.tanggalMulai)}`,
  ]

  let y = 68
  doc.setFontSize(8)
  for (const line of metaLines) {
    doc.text(line, 40, y)
    y += 12
  }

  if (detail.agunan.length > 0) {
    autoTable(doc, {
      startY: y + 8,
      head: [['Jenis', 'Merk/Tipe', 'Tahun', 'No. Polisi', 'No. Mesin', 'No. Rangka', 'Nilai Taksasi']],
      body: detail.agunan.map((a) => [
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
    })
  } else {
    doc.setFontSize(8)
    doc.setTextColor(100)
    doc.text('Tidak ada agunan COMPLETE.', 40, y + 16)
    doc.setTextColor(0)
  }

  const safe =
    (detail.nomorRekeningKredit || detail.nomorKontrak || String(detail.loanContractId)).replace(
      /[^\w.-]+/g,
      '_',
    )
  doc.save(filename ?? `nominatif-detail-${safe}.pdf`)
}
