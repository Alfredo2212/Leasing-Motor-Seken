import * as XLSX from 'xlsx'
import type { PersediaanJenis } from '../api/persediaan'
import type { LaporanPersediaanListItem } from '../api/laporanPersediaan'
import { resolveExportColumns, type ResolvedReportColumn } from '../reportColumns'

function formatRp(n: number | null | undefined): string | number {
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

function userDisplay(row: LaporanPersediaanListItem): string {
  const nama = row.userNama?.trim()
  const username = row.userUsername?.trim()
  if (nama && username) return `${nama} (${username})`
  return nama || username || (row.userTransaksiId != null ? `#${row.userTransaksiId}` : '—')
}

function jenisLabel(jenis: PersediaanJenis | string): string {
  if (jenis === 'KENDARAAN') return 'Kendaraan'
  if (jenis === 'LAINNYA') return 'Lainnya'
  return jenis
}

function cellValue(colKey: string, row: LaporanPersediaanListItem, index: number): string | number {
  switch (colKey) {
    case 'no':
      return index + 1
    case 'id':
      return row.id
    case 'tanggalSet':
      return formatDate(row.tanggalSet)
    case 'ringkasan':
      return row.ringkasan || '—'
    case 'harga':
      return formatRp(row.harga)
    case 'status':
      return row.status
    case 'coaDebet':
      return row.coaDebetLabel || (row.coaDebetId != null ? `COA #${row.coaDebetId}` : '—')
    case 'coaKredit':
      return row.coaKreditLabel || (row.coaKreditId != null ? `COA #${row.coaKreditId}` : '—')
    case 'kodeCabang':
      return row.kodeCabang || '—'
    case 'user':
      return userDisplay(row)
    case 'jumlahFoto':
      return row.jumlahFoto
    default:
      return '—'
  }
}

export function exportLaporanPersediaanExcel(opts: {
  items: LaporanPersediaanListItem[]
  jenis: PersediaanJenis
  statusLabel: string
  tanggalSistem: string
  columns?: ResolvedReportColumn[] | null
}) {
  const cols =
    opts.columns && opts.columns.length > 0
      ? opts.columns
      : resolveExportColumns('PERSEDIAAN', null)

  const headers = cols.map((c) => c.label)
  const rows = opts.items.map((item, i) => cols.map((c) => cellValue(c.key, item, i)))

  const meta = [
    ['Laporan Persediaan'],
    ['Jenis', jenisLabel(opts.jenis)],
    ['Status', opts.statusLabel],
    ['Tanggal sistem', formatDate(opts.tanggalSistem)],
    [],
  ]

  const aoa = [...meta, headers, ...rows]
  const ws = XLSX.utils.aoa_to_sheet(aoa)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, 'Persediaan')
  const slug = opts.jenis === 'KENDARAAN' ? 'kendaraan' : 'lainnya'
  const statusSlug = opts.statusLabel.replace(/[^\w.-]+/g, '_').slice(0, 24) || 'status'
  XLSX.writeFile(wb, `laporan-persediaan-${slug}-${statusSlug}.xlsx`)
}
