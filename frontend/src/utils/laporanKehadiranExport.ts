import * as XLSX from 'xlsx'
import type { LaporanKehadiranMode, LaporanKehadiranRow } from '../api/laporanKehadiran'

export async function exportLaporanKehadiranExcel(
  rows: LaporanKehadiranRow[],
  meta: { from: string; to: string; mode: LaporanKehadiranMode; cabang: string },
): Promise<void> {
  const sheetRows = rows.map((r) => ({
    Tanggal: r.tanggal,
    Username: r.username,
    'Nama Lengkap': r.fullName,
    Jam: r.jamDisplay,
    'Cabang Masuk': r.kodeCabangMasuk ?? '',
    'Cabang Pulang': r.kodeCabangPulang ?? '',
    Keterangan: r.keteranganText,
  }))
  const preamble = [[`Cabang: ${meta.cabang}`], [''], [`Periode: ${meta.from} s/d ${meta.to}`], ['']]
  const ws = XLSX.utils.aoa_to_sheet(preamble)
  XLSX.utils.sheet_add_json(ws, sheetRows, { origin: 'A5' })
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, 'Kehadiran')
  const modeLabel = meta.mode === 'kalender' ? 'kalender' : 'hari-kerja'
  XLSX.writeFile(
    wb,
    `laporan-kehadiran_${meta.from}_${meta.to}_${modeLabel}-${meta.cabang}.xlsx`,
  )
}